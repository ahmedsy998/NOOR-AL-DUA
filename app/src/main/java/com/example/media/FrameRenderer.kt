package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.text.style.ForegroundColorSpan
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.local.SeedData
import com.example.domain.model.AmbientEffectType
import com.example.domain.model.BackgroundType
import com.example.domain.model.DuaDisplayMode
import com.example.domain.model.DuaFontOption
import com.example.domain.model.ProjectConfig
import com.example.domain.model.SegmentationUtils
import com.example.domain.model.TextAlignmentOption
import com.example.domain.model.TextAnimationType
import com.example.domain.model.TextElementStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

class FrameRenderer(private val context: Context) {

    private val typefaceCache = mutableMapOf<DuaFontOption, Typeface>()

    fun getTypeface(font: DuaFontOption, bold: Boolean): Typeface {
        val base = typefaceCache.getOrPut(font) {
            val resId = when (font) {
                DuaFontOption.AMIRI -> R.font.amiri
                DuaFontOption.CAIRO -> R.font.cairo
                DuaFontOption.TAJAWAL -> R.font.tajawal
            }
            ResourcesCompat.getFont(context, resId) ?: Typeface.DEFAULT
        }
        return if (bold) Typeface.create(base, Typeface.BOLD) else base
    }

    fun loadStaticBackgroundBitmap(project: ProjectConfig, targetW: Int, targetH: Int): Bitmap? {
        val bg = project.background
        return when (bg.type) {
            BackgroundType.BUILTIN -> {
                val builtIn = SeedData.builtInBackgrounds.firstOrNull { it.id == bg.builtInId }
                    ?: SeedData.builtInBackgrounds.first()
                val resId = drawableResForKey(builtIn.drawableKey) ?: return null
                decodeSampledResource(resId, targetW, targetH)
            }
            BackgroundType.IMAGE_URI -> {
                val uriStr = bg.mediaUri ?: return null
                decodeSampledUri(Uri.parse(uriStr), targetW, targetH)
            }
            BackgroundType.SOLID_GRADIENT, BackgroundType.VIDEO_URI -> null
        }
    }

    fun renderFrame(
        canvas: Canvas,
        width: Int,
        height: Int,
        project: ProjectConfig,
        timeMs: Long,
        backgroundBitmap: Bitmap?,
    ) {
        canvas.drawColor(Color.BLACK)

        // 1. Background layer (bitmap or gradient) with color adjustments & blur
        drawBackgroundLayer(canvas, width, height, project, backgroundBitmap)

        // 2. Dark overlay
        val overlayAlpha = (project.background.overlayOpacity * 255).toInt().coerceIn(0, 255)
        if (overlayAlpha > 0) {
            val baseColor = project.background.overlayColorArgb.toInt()
            val overlayColor = Color.argb(
                overlayAlpha,
                Color.red(baseColor),
                Color.green(baseColor),
                Color.blue(baseColor)
            )
            canvas.drawColor(overlayColor)
        }

        // 3. Ambient particle effect
        drawAmbientEffect(canvas, width, height, project.background.ambientEffect, timeMs)

        // 4. Text layers (Title, Body/Synced Segment, Source, Signature)
        val scaleFactor = min(width, height) / 390f

        if (project.titleStyle.visible && project.duaTitle.isNotBlank()) {
            drawStyledText(
                canvas = canvas,
                text = project.duaTitle,
                style = project.titleStyle,
                width = width,
                height = height,
                scaleFactor = scaleFactor,
                animAlpha = 1f,
                animOffsetYPx = 0f,
                animScale = 1f,
                glowExtra = 0f,
            )
        }

        val (bodyText, animState, activeWordIdx) = resolveActiveBodyTextAndAnimation(project, timeMs)
        if (project.bodyStyle.visible && bodyText.isNotBlank()) {
            drawStyledText(
                canvas = canvas,
                text = bodyText,
                style = project.bodyStyle,
                width = width,
                height = height,
                scaleFactor = scaleFactor,
                animAlpha = animState.alpha,
                animOffsetYPx = animState.slideOffsetFraction * height * 0.04f,
                animScale = animState.scale,
                glowExtra = animState.glowBoost,
                activeWordIndex = if (project.displayMode == DuaDisplayMode.WORD_SYNC) activeWordIdx else -1,
            )
        }

        if (project.sourceStyle.visible && project.duaSource.isNotBlank()) {
            drawStyledText(
                canvas = canvas,
                text = project.duaSource,
                style = project.sourceStyle,
                width = width,
                height = height,
                scaleFactor = scaleFactor,
                animAlpha = 1f,
                animOffsetYPx = 0f,
                animScale = 1f,
                glowExtra = 0f,
            )
        }

        if (project.signatureStyle.visible && project.signatureText.isNotBlank()) {
            drawStyledText(
                canvas = canvas,
                text = project.signatureText,
                style = project.signatureStyle,
                width = width,
                height = height,
                scaleFactor = scaleFactor,
                animAlpha = 1f,
                animOffsetYPx = 0f,
                animScale = 1f,
                glowExtra = 0f,
            )
        }
    }

    private fun drawBackgroundLayer(
        canvas: Canvas,
        width: Int,
        height: Int,
        project: ProjectConfig,
        rawBitmap: Bitmap?,
    ) {
        val bg = project.background
        if (rawBitmap == null) {
            val builtIn = SeedData.builtInBackgrounds.firstOrNull { it.id == bg.builtInId }
            val startColor = (builtIn?.gradientStartHex ?: bg.gradientStartArgb).toInt()
            val endColor = (builtIn?.gradientEndHex ?: bg.gradientEndArgb).toInt()
            val paint = Paint().apply {
                shader = LinearGradient(
                    0f, 0f, width.toFloat(), height.toFloat(),
                    startColor, endColor, Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
            return
        }

        val processedBitmap = if (bg.blurRadius > 0.5f) {
            fastBlur(rawBitmap, bg.blurRadius.toInt().coerceIn(1, 20))
        } else {
            rawBitmap
        }

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val matrix = createColorAdjustmentMatrix(bg.brightness, bg.contrast, bg.saturation)
        paint.colorFilter = ColorMatrixColorFilter(matrix)

        val bmpW = processedBitmap.width.toFloat().coerceAtLeast(1f)
        val bmpH = processedBitmap.height.toFloat().coerceAtLeast(1f)
        val baseScale = max(width / bmpW, height / bmpH) * bg.zoom.coerceIn(0.8f, 3.0f)
        val drawW = bmpW * baseScale
        val drawH = bmpH * baseScale
        val dx = (width - drawW) / 2f + (bg.panX * width * 0.25f)
        val dy = (height - drawH) / 2f + (bg.panY * height * 0.25f)

        val dstRect = RectF(dx, dy, dx + drawW, dy + drawH)
        canvas.drawBitmap(processedBitmap, null, dstRect, paint)
        if (processedBitmap !== rawBitmap) {
            processedBitmap.recycle()
        }
    }

    private fun drawAmbientEffect(
        canvas: Canvas,
        width: Int,
        height: Int,
        effect: AmbientEffectType,
        timeMs: Long,
    ) {
        if (effect == AmbientEffectType.NONE) return
        val t = timeMs / 1000f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        when (effect) {
            AmbientEffectType.GOLD_DUST -> {
                for (i in 0 until 26) {
                    val seed = i * 1.37f
                    val x = ((sin(seed * 7.1 + t * 0.25) * 0.5 + 0.5) * width).toFloat()
                    val y = (((((i * 0.13f) + t * (0.04f + (i % 5) * 0.01f)) % 1.0f)) * height)
                    val radius = (1.5f + (i % 4) * 1.1f) * (min(width, height) / 720f).coerceAtLeast(1f)
                    val alpha = (40 + (sin(t * 2f + seed) * 0.5f + 0.5f) * 110).toInt()
                    paint.color = Color.argb(alpha, 246, 217, 139)
                    canvas.drawCircle(x, height - y, radius, paint)
                }
            }
            AmbientEffectType.GENTLE_RAIN -> {
                paint.strokeWidth = (1.6f * (min(width, height) / 720f).coerceAtLeast(1f))
                for (i in 0 until 45) {
                    val x = ((i * 0.073f + 0.02f) % 1.0f) * width
                    val speed = 0.55f + (i % 4) * 0.15f
                    val yStart = (((i * 0.19f + t * speed) % 1.1f) - 0.05f) * height
                    val len = height * (0.03f + (i % 3) * 0.015f)
                    paint.color = Color.argb(55 + (i % 4) * 18, 190, 215, 255)
                    canvas.drawLine(x, yStart, x - len * 0.12f, yStart + len, paint)
                }
            }
            AmbientEffectType.STARS_SHIMMER -> {
                for (i in 0 until 32) {
                    val x = (((i * 0.293f) % 0.94f) + 0.03f) * width
                    val y = (((i * 0.177f) % 0.55f) + 0.04f) * height
                    val pulse = (sin(t * 2.4f + i) * 0.5f + 0.5f)
                    val alpha = (35 + pulse * 170).toInt()
                    val r = (1.2f + pulse * 2.0f) * (min(width, height) / 720f).coerceAtLeast(1f)
                    paint.color = Color.argb(alpha, 255, 244, 214)
                    canvas.drawCircle(x, y, r, paint)
                }
            }
            AmbientEffectType.NONE -> Unit
        }
    }

    private fun drawStyledText(
        canvas: Canvas,
        text: String,
        style: TextElementStyle,
        width: Int,
        height: Int,
        scaleFactor: Float,
        animAlpha: Float,
        animOffsetYPx: Float,
        animScale: Float,
        glowExtra: Float,
        activeWordIndex: Int = -1,
    ) {
        val totalAlpha = (style.opacity * animAlpha).coerceIn(0f, 1f)
        if (totalAlpha <= 0.01f) return

        val typeface = getTypeface(style.font, style.isBold)
        val textSizePx = style.fontSizeSp * scaleFactor
        val maxTextWidth = (width * 0.86f).toInt().coerceAtLeast(100)

        val baseColor = style.colorArgb.toInt()
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            this.textSize = textSizePx
            this.letterSpacing = (style.letterSpacingSp / 16f).coerceIn(-0.1f, 0.5f)
            this.color = Color.argb(
                (Color.alpha(baseColor) * totalAlpha).toInt().coerceIn(0, 255),
                Color.red(baseColor),
                Color.green(baseColor),
                Color.blue(baseColor),
            )
            if (style.shadowRadius > 0f || glowExtra > 0f) {
                val sColor = style.shadowColorArgb.toInt()
                setShadowLayer(
                    (style.shadowRadius + glowExtra) * scaleFactor,
                    0f,
                    2f * scaleFactor,
                    Color.argb(
                        (Color.alpha(sColor) * totalAlpha).toInt().coerceIn(0, 255),
                        Color.red(sColor),
                        Color.green(sColor),
                        Color.blue(sColor),
                    ),
                )
            }
        }

        val styledSequence: CharSequence = if (activeWordIndex >= 0) {
            val ssb = SpannableStringBuilder(text)
            val matches = Regex("\\S+").findAll(text).toList()
            val clampedActive = activeWordIndex.coerceAtMost(matches.lastIndex)
            val highlightColor = Color.argb(
                (255 * totalAlpha).toInt().coerceIn(0, 255),
                0xF6, 0xD9, 0x8B
            )
            val upcomingColor = Color.argb(
                (Color.alpha(baseColor) * totalAlpha * 0.58f).toInt().coerceIn(0, 255),
                Color.red(baseColor),
                Color.green(baseColor),
                Color.blue(baseColor),
            )
            matches.forEachIndexed { idx, m ->
                val spanColor = if (idx <= clampedActive) highlightColor else upcomingColor
                ssb.setSpan(
                    ForegroundColorSpan(spanColor),
                    m.range.first,
                    m.range.last + 1,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                )
            }
            ssb
        } else {
            text
        }

        val alignment = when (style.alignment) {
            TextAlignmentOption.CENTER -> Layout.Alignment.ALIGN_CENTER
            TextAlignmentOption.RIGHT -> Layout.Alignment.ALIGN_NORMAL
            TextAlignmentOption.LEFT -> Layout.Alignment.ALIGN_OPPOSITE
        }

        val layout = StaticLayout.Builder
            .obtain(styledSequence, 0, styledSequence.length, textPaint, maxTextWidth)
            .setAlignment(alignment)
            .setLineSpacing(0f, style.lineSpacingMultiplier.coerceIn(0.9f, 2.2f))
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setIncludePad(true)
            .build()

        val boxLeft = (width - maxTextWidth) * style.positionX.coerceIn(0f, 1f)
        val centerX = boxLeft + maxTextWidth / 2f
        val centerY = height * style.positionY.coerceIn(0.05f, 0.95f) + animOffsetYPx
        val topY = centerY - layout.height / 2f

        canvas.save()
        canvas.scale(animScale, animScale, centerX, centerY)

        // Optional background box behind text
        if (style.backgroundBoxOpacity > 0.01f) {
            val padX = 16f * scaleFactor
            val padY = 10f * scaleFactor
            var maxLineW = 0f
            for (i in 0 until layout.lineCount) {
                maxLineW = max(maxLineW, layout.getLineWidth(i))
            }
            val boxW = (maxLineW + padX * 2f).coerceAtMost(maxTextWidth + padX)
            val rectLeft = when (style.alignment) {
                TextAlignmentOption.CENTER -> centerX - boxW / 2f
                TextAlignmentOption.RIGHT -> boxLeft + maxTextWidth - boxW
                TextAlignmentOption.LEFT -> boxLeft
            }
            val boxColor = style.backgroundBoxColorArgb.toInt()
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(
                    (255 * style.backgroundBoxOpacity * totalAlpha).toInt().coerceIn(0, 255),
                    Color.red(boxColor),
                    Color.green(boxColor),
                    Color.blue(boxColor),
                )
            }
            canvas.drawRoundRect(
                RectF(rectLeft, topY - padY, rectLeft + boxW, topY + layout.height + padY),
                14f * scaleFactor,
                14f * scaleFactor,
                bgPaint,
            )
        }

        canvas.translate(boxLeft, topY)

        // Optional outline stroke
        if (style.outlineWidth > 0.2f) {
            val strokePaint = TextPaint(textPaint).apply {
                this.style = Paint.Style.STROKE
                strokeWidth = style.outlineWidth * scaleFactor
                strokeJoin = Paint.Join.ROUND
                val outCol = style.outlineColorArgb.toInt()
                color = Color.argb(
                    (255 * totalAlpha).toInt().coerceIn(0, 255),
                    Color.red(outCol),
                    Color.green(outCol),
                    Color.blue(outCol),
                )
                clearShadowLayer()
            }
            val strokeLayout = StaticLayout.Builder
                .obtain(text, 0, text.length, strokePaint, maxTextWidth)
                .setAlignment(alignment)
                .setLineSpacing(0f, style.lineSpacingMultiplier.coerceIn(0.9f, 2.2f))
                .setTextDirection(TextDirectionHeuristics.RTL)
                .setIncludePad(true)
                .build()
            strokeLayout.draw(canvas)
        }

        layout.draw(canvas)
        canvas.restore()
    }

    data class TextAnimState(
        val alpha: Float = 1f,
        val slideOffsetFraction: Float = 0f,
        val scale: Float = 1f,
        val glowBoost: Float = 0f,
    )

    data class BodyRenderResolution(
        val text: String,
        val anim: TextAnimState,
        val activeWordIndex: Int = -1,
    )

    fun resolveActiveBodyTextAndAnimation(
        project: ProjectConfig,
        timeMs: Long,
    ): BodyRenderResolution {
        if (project.displayMode == DuaDisplayMode.FULL_CONTINUOUS || project.segments.isEmpty()) {
            val progress = ((timeMs - project.audio.trimStartMs).coerceAtLeast(0L) / 700f).coerceIn(0f, 1f)
            return BodyRenderResolution(
                text = project.duaFullText,
                anim = computeAnim(project.textAnimation, progress, 1f, timeMs),
                activeWordIndex = -1,
            )
        }

        val active = project.segments.firstOrNull { timeMs in it.startMs..it.endMs }
            ?: project.segments.lastOrNull { timeMs >= it.startMs }
            ?: project.segments.first()

        val segDur = (active.endMs - active.startMs).coerceAtLeast(500L)
        val inProgress = ((timeMs - active.startMs).toFloat() / min(450L, segDur / 2)).coerceIn(0f, 1f)
        val outProgress = ((active.endMs - timeMs).toFloat() / min(350L, segDur / 2)).coerceIn(0f, 1f)
        val wordIdx = if (project.displayMode == DuaDisplayMode.WORD_SYNC) {
            SegmentationUtils.activeWordIndex(active, timeMs)
        } else -1
        return BodyRenderResolution(
            text = active.text,
            anim = computeAnim(project.textAnimation, inProgress, outProgress, timeMs),
            activeWordIndex = wordIdx,
        )
    }

    private fun computeAnim(
        type: TextAnimationType,
        inProgress: Float,
        outProgress: Float,
        timeMs: Long,
    ): TextAnimState {
        val fade = min(inProgress, outProgress)
        return when (type) {
            TextAnimationType.NONE -> TextAnimState()
            TextAnimationType.FADE -> TextAnimState(alpha = fade)
            TextAnimationType.SLIDE_UP -> TextAnimState(
                alpha = fade,
                slideOffsetFraction = (1f - inProgress) * 0.75f,
            )
            TextAnimationType.ZOOM_IN -> TextAnimState(
                alpha = fade,
                scale = 0.92f + inProgress * 0.08f,
            )
            TextAnimationType.GLOW -> {
                val pulse = (sin(timeMs / 400.0 * PI) * 0.5 + 0.5).toFloat()
                TextAnimState(
                    alpha = fade,
                    glowBoost = 6f + pulse * 10f,
                )
            }
        }
    }

    private fun createColorAdjustmentMatrix(
        brightness: Float,
        contrast: Float,
        saturation: Float,
    ): ColorMatrix {
        val result = ColorMatrix()
        val satMatrix = ColorMatrix().apply { setSaturation(saturation.coerceIn(0f, 2f)) }
        result.postConcat(satMatrix)

        val c = contrast.coerceIn(0.4f, 2f)
        val b = brightness * 255f
        val translate = (-0.5f * c + 0.5f) * 255f + b
        val contrastBrightness = ColorMatrix(
            floatArrayOf(
                c, 0f, 0f, 0f, translate,
                0f, c, 0f, 0f, translate,
                0f, 0f, c, 0f, translate,
                0f, 0f, 0f, 1f, 0f,
            )
        )
        result.postConcat(contrastBrightness)
        return result
    }

    private fun fastBlur(source: Bitmap, radius: Int): Bitmap {
        val scale = 0.25f
        val w = (source.width * scale).toInt().coerceAtLeast(16)
        val h = (source.height * scale).toInt().coerceAtLeast(16)
        val small = Bitmap.createScaledBitmap(source, w, h, true)
        val blurred = stackBlurInPlace(small, radius.coerceIn(1, 20))
        val restored = Bitmap.createScaledBitmap(blurred, source.width, source.height, true)
        if (blurred !== restored) blurred.recycle()
        return restored
    }

    private fun stackBlurInPlace(bitmap: Bitmap, radius: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val pix = IntArray(w * h)
        bitmap.getPixels(pix, 0, w, 0, 0, w, h)
        val wm = w - 1
        val hm = h - 1
        val wh = w * h
        val div = radius + radius + 1
        val r = IntArray(wh)
        val g = IntArray(wh)
        val b = IntArray(wh)
        val vmin = IntArray(max(w, h))
        val dv = IntArray(256 * div) { it / div }

        var yw = 0
        var yi = 0
        for (y in 0 until h) {
            var rsum = 0
            var gsum = 0
            var bsum = 0
            for (i in -radius..radius) {
                val p = pix[yi + min(wm, max(i, 0))]
                rsum += (p and 0xff0000) shr 16
                gsum += (p and 0x00ff00) shr 8
                bsum += p and 0x0000ff
            }
            for (x in 0 until w) {
                r[yi] = dv[rsum]
                g[yi] = dv[gsum]
                b[yi] = dv[bsum]
                if (y == 0) vmin[x] = min(x + radius + 1, wm)
                val p1 = pix[yw + vmin[x]]
                val p2 = pix[yw + max(x - radius, 0)]
                rsum += ((p1 and 0xff0000) - (p2 and 0xff0000)) shr 16
                gsum += ((p1 and 0x00ff00) - (p2 and 0x00ff00)) shr 8
                bsum += (p1 and 0x0000ff) - (p2 and 0x0000ff)
                yi++
            }
            yw += w
        }
        for (x in 0 until w) {
            var rsum = 0
            var gsum = 0
            var bsum = 0
            var yp = -radius * w
            for (i in -radius..radius) {
                yi = max(0, yp) + x
                rsum += r[yi]
                gsum += g[yi]
                bsum += b[yi]
                yp += w
            }
            yi = x
            for (y in 0 until h) {
                pix[yi] = (0xff000000.toInt()) or (dv[rsum] shl 16) or (dv[gsum] shl 8) or dv[bsum]
                if (x == 0) vmin[y] = min(y + radius + 1, hm) * w
                val p1 = x + vmin[y]
                val p2 = x + max(y - radius, 0) * w
                rsum += r[p1] - r[p2]
                gsum += g[p1] - g[p2]
                bsum += b[p1] - b[p2]
                yi += w
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pix, 0, w, 0, 0, w, h)
        if (bitmap.isMutable) bitmap.recycle()
        return out
    }

    private fun decodeSampledResource(resId: Int, reqW: Int, reqH: Int): Bitmap? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, resId, opts)
        opts.inSampleSize = calculateInSampleSize(opts.outWidth, opts.outHeight, reqW, reqH)
        opts.inJustDecodeBounds = false
        return BitmapFactory.decodeResource(context.resources, resId, opts)
    }

    private fun decodeSampledUri(uri: Uri, reqW: Int, reqH: Int): Bitmap? {
        return try {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
            opts.inSampleSize = calculateInSampleSize(opts.outWidth, opts.outHeight, reqW, reqH)
            opts.inJustDecodeBounds = false
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun calculateInSampleSize(rawW: Int, rawH: Int, reqW: Int, reqH: Int): Int {
        var inSampleSize = 1
        if (rawH > reqH || rawW > reqW) {
            val halfH = rawH / 2
            val halfW = rawW / 2
            while (halfH / inSampleSize >= reqH && halfW / inSampleSize >= reqW) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    companion object {
        fun drawableResForKey(key: String): Int? = when (key) {
            "img_bg_sunset_mosque", "sunset" -> R.drawable.img_bg_sunset_mosque
            "img_bg_islamic_arch", "arch" -> R.drawable.img_bg_islamic_arch
            "img_bg_sunrise_nature", "sunrise" -> R.drawable.img_bg_sunrise_nature
            "img_splash_lantern", "splash" -> R.drawable.img_splash_lantern
            else -> null
        }
    }
}
