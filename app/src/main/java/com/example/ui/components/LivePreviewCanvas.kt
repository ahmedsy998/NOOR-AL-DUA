package com.example.ui.components

import android.net.Uri
import android.view.TextureView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import coil.compose.AsyncImage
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
import com.example.media.FrameRenderer
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.NoorColors
import com.example.ui.theme.TajawalFontFamily
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun LivePreviewCanvas(
    project: ProjectConfig,
    currentTimeMs: Long,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    cornerRadiusDp: Int = 16,
) {
    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        val maxW = maxWidth
        val maxH = maxHeight
        val targetRatio = project.aspectRatio.ratio

        val sizeMod = if (maxH.value > 0f && maxW.value / maxH.value > targetRatio) {
            Modifier
                .fillMaxHeight()
                .aspectRatio(targetRatio)
        } else {
            Modifier
                .fillMaxWidth()
                .aspectRatio(targetRatio)
        }

        Box(
            modifier = sizeMod
                .clip(RoundedCornerShape(cornerRadiusDp.dp))
                .background(Color.Black)
                .border(1.dp, NoorColors.CardBorder, RoundedCornerShape(cornerRadiusDp.dp)),
        ) {
            val previewWidthRef = 360f
            val scaleFactor = (min(maxW.value, maxH.value) / previewWidthRef).coerceIn(0.45f, 2.2f)

            // 1. Background layer (Built-in / User Image / User Video / Gradient)
            PreviewBackgroundLayer(
                project = project,
                currentTimeMs = currentTimeMs,
                isPlaying = isPlaying,
            )

            // 2. Dark overlay
            val overlayColor = Color(project.background.overlayColorArgb)
                .copy(alpha = project.background.overlayOpacity.coerceIn(0f, 0.95f))
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(overlayColor)
            )

            // 3. Ambient particles
            AmbientParticlesOverlay(
                effect = project.background.ambientEffect,
                timeMs = currentTimeMs,
                modifier = Modifier.fillMaxSize(),
            )

            // 4. Text layers (Title, Main Dua, Source, Signature)
            if (project.titleStyle.visible && project.duaTitle.isNotBlank()) {
                PreviewTextElement(
                    text = project.duaTitle,
                    style = project.titleStyle,
                    scaleFactor = scaleFactor,
                    animAlpha = 1f,
                    animOffsetDp = 0f,
                    animScale = 1f,
                    glowBoost = 0f,
                )
            }

            val bodyState = computePreviewBodyState(project, currentTimeMs)

            if (project.bodyStyle.visible && bodyState.text.isNotBlank()) {
                PreviewTextElement(
                    text = bodyState.text,
                    style = project.bodyStyle,
                    scaleFactor = scaleFactor,
                    animAlpha = bodyState.alpha,
                    animOffsetDp = bodyState.offsetDp,
                    animScale = bodyState.scale,
                    glowBoost = bodyState.glow,
                    activeWordIndex = bodyState.activeWordIndex,
                )
            }

            if (project.sourceStyle.visible && project.duaSource.isNotBlank()) {
                PreviewTextElement(
                    text = project.duaSource,
                    style = project.sourceStyle,
                    scaleFactor = scaleFactor,
                    animAlpha = 1f,
                    animOffsetDp = 0f,
                    animScale = 1f,
                    glowBoost = 0f,
                )
            }

            if (project.signatureStyle.visible && project.signatureText.isNotBlank()) {
                PreviewTextElement(
                    text = project.signatureText,
                    style = project.signatureStyle,
                    scaleFactor = scaleFactor,
                    animAlpha = 1f,
                    animOffsetDp = 0f,
                    animScale = 1f,
                    glowBoost = 0f,
                )
            }
        }
    }
}

@Composable
private fun PreviewBackgroundLayer(
    project: ProjectConfig,
    currentTimeMs: Long,
    isPlaying: Boolean,
) {
    val bg = project.background
    val colorMatrix = remember(bg.brightness, bg.contrast, bg.saturation) {
        buildColorMatrix(bg.brightness, bg.contrast, bg.saturation)
    }
    val filter = remember(colorMatrix) { ColorFilter.colorMatrix(colorMatrix) }
    val blurModifier = if (bg.blurRadius > 0.5f) {
        Modifier.blur((bg.blurRadius * 0.7f).dp)
    } else {
        Modifier
    }

    val transformModifier = Modifier
        .fillMaxSize()
        .graphicsLayer {
            val z = bg.zoom.coerceIn(0.8f, 3.0f)
            scaleX = z
            scaleY = z
            translationX = bg.panX * size.width * 0.25f
            translationY = bg.panY * size.height * 0.25f
        }
        .then(blurModifier)

    when (bg.type) {
        BackgroundType.VIDEO_URI -> {
            val uriStr = bg.mediaUri
            if (!uriStr.isNullOrBlank()) {
                VideoTexturePreview(
                    uriString = uriStr,
                    isPlaying = isPlaying,
                    positionMs = currentTimeMs,
                    modifier = transformModifier,
                )
            } else {
                GradientFallback(bg.gradientStartArgb, bg.gradientEndArgb)
            }
        }
        BackgroundType.IMAGE_URI -> {
            AsyncImage(
                model = bg.mediaUri,
                contentDescription = "خلفية الفيديو",
                contentScale = ContentScale.Crop,
                colorFilter = filter,
                modifier = transformModifier,
            )
        }
        BackgroundType.BUILTIN -> {
            val builtIn = SeedData.builtInBackgrounds.firstOrNull { it.id == bg.builtInId }
            val drawableId = builtIn?.let { FrameRenderer.drawableResForKey(it.drawableKey) }
            if (drawableId != null) {
                Image(
                    painter = painterResource(id = drawableId),
                    contentDescription = builtIn.title,
                    contentScale = ContentScale.Crop,
                    colorFilter = filter,
                    modifier = transformModifier,
                )
            } else {
                GradientFallback(
                    builtIn?.gradientStartHex ?: bg.gradientStartArgb,
                    builtIn?.gradientEndHex ?: bg.gradientEndArgb,
                )
            }
        }
        BackgroundType.SOLID_GRADIENT -> {
            GradientFallback(bg.gradientStartArgb, bg.gradientEndArgb)
        }
    }
}

@Composable
private fun GradientFallback(startArgb: Long, endArgb: Long) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(startArgb), Color(endArgb))
                )
            )
    )
}

@Composable
private fun VideoTexturePreview(
    uriString: String,
    isPlaying: Boolean,
    positionMs: Long,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var textureViewRef by remember { mutableStateOf<TextureView?>(null) }

    val exoPlayer = remember(uriString) {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ALL
            volume = 0f // Audio comes from main AudioPlaybackEngine
            setMediaItem(MediaItem.fromUri(Uri.parse(uriString)))
            prepare()
        }
    }

    DisposableEffect(exoPlayer) {
        onDispose {
            exoPlayer.release()
        }
    }

    LaunchedEffect(textureViewRef, exoPlayer) {
        textureViewRef?.let { tv ->
            exoPlayer.setVideoTextureView(tv)
        }
    }

    LaunchedEffect(isPlaying) {
        exoPlayer.playWhenReady = isPlaying
    }

    LaunchedEffect(positionMs, isPlaying) {
        if (!isPlaying) {
            val dur = exoPlayer.duration.takeIf { it > 0 } ?: Long.MAX_VALUE
            val target = if (dur < Long.MAX_VALUE) positionMs % dur else positionMs
            if (kotlin.math.abs(exoPlayer.currentPosition - target) > 120L) {
                exoPlayer.seekTo(target)
            }
        }
    }

    AndroidView(
        factory = { ctx ->
            TextureView(ctx).also { tv ->
                textureViewRef = tv
                exoPlayer.setVideoTextureView(tv)
            }
        },
        modifier = modifier,
    )
}

@Composable
private fun AmbientParticlesOverlay(
    effect: AmbientEffectType,
    timeMs: Long,
    modifier: Modifier = Modifier,
) {
    if (effect == AmbientEffectType.NONE) return
    val t = timeMs / 1000f
    Canvas(modifier = modifier) {
        when (effect) {
            AmbientEffectType.GOLD_DUST -> {
                for (i in 0 until 22) {
                    val seed = i * 1.37f
                    val x = ((sin(seed * 7.1 + t * 0.25) * 0.5 + 0.5) * size.width).toFloat()
                    val y = (((i * 0.13f + t * (0.04f + (i % 5) * 0.01f)) % 1.0f) * size.height)
                    val radius = (1.5f + (i % 4) * 1.0f).dp.toPx()
                    val alpha = (0.20f + (sin(t * 2f + seed) * 0.5f + 0.5f) * 0.45f)
                    drawCircle(
                        color = Color(0xFFF6D98B).copy(alpha = alpha),
                        radius = radius,
                        center = Offset(x, size.height - y),
                    )
                }
            }
            AmbientEffectType.GENTLE_RAIN -> {
                for (i in 0 until 36) {
                    val x = ((i * 0.073f + 0.02f) % 1.0f) * size.width
                    val speed = 0.55f + (i % 4) * 0.15f
                    val yStart = (((i * 0.19f + t * speed) % 1.1f) - 0.05f) * size.height
                    val len = size.height * (0.03f + (i % 3) * 0.015f)
                    drawLine(
                        color = Color(0xFFBED7FF).copy(alpha = 0.25f + (i % 4) * 0.07f),
                        start = Offset(x, yStart),
                        end = Offset(x - len * 0.12f, yStart + len),
                        strokeWidth = 1.4.dp.toPx(),
                    )
                }
            }
            AmbientEffectType.STARS_SHIMMER -> {
                for (i in 0 until 28) {
                    val x = (((i * 0.293f) % 0.94f) + 0.03f) * size.width
                    val y = (((i * 0.177f) % 0.55f) + 0.04f) * size.height
                    val pulse = (sin(t * 2.4f + i) * 0.5f + 0.5f)
                    drawCircle(
                        color = Color(0xFFFFF4D6).copy(alpha = 0.20f + pulse * 0.65f),
                        radius = (1.2f + pulse * 1.8f).dp.toPx(),
                        center = Offset(x, y),
                    )
                }
            }
            AmbientEffectType.NONE -> Unit
        }
    }
}

@Composable
private fun PreviewTextElement(
    text: String,
    style: TextElementStyle,
    scaleFactor: Float,
    animAlpha: Float,
    animOffsetDp: Float,
    animScale: Float,
    glowBoost: Float,
    activeWordIndex: Int = -1,
) {
    val totalAlpha = (style.opacity * animAlpha).coerceIn(0f, 1f)
    if (totalAlpha <= 0.01f) return

    val fontFamily = when (style.font) {
        DuaFontOption.AMIRI -> AmiriFontFamily
        DuaFontOption.CAIRO -> CairoFontFamily
        DuaFontOption.TAJAWAL -> TajawalFontFamily
    }
    val textAlign = when (style.alignment) {
        TextAlignmentOption.CENTER -> TextAlign.Center
        TextAlignmentOption.RIGHT -> TextAlign.Right
        TextAlignmentOption.LEFT -> TextAlign.Left
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val availW = maxWidth
        val availH = maxHeight
        val yPosDp = availH * style.positionY.coerceIn(0.05f, 0.95f) + animOffsetDp.dp
        val xShiftDp = (style.positionX - 0.5f) * availW.value * 0.4f

        val baseColor = Color(style.colorArgb)
        val baseStyle = TextStyle(
            fontFamily = fontFamily,
            fontSize = (style.fontSizeSp * scaleFactor).sp,
            fontWeight = if (style.isBold) FontWeight.Bold else FontWeight.Normal,
            lineHeight = (style.fontSizeSp * scaleFactor * style.lineSpacingMultiplier).sp,
            letterSpacing = style.letterSpacingSp.sp,
            textAlign = textAlign,
            color = baseColor,
            shadow = if (style.shadowRadius > 0f || glowBoost > 0f) {
                Shadow(
                    color = Color(style.shadowColorArgb),
                    offset = Offset(0f, 2f),
                    blurRadius = (style.shadowRadius + glowBoost) * scaleFactor,
                )
            } else null,
        )

        val annotatedText: AnnotatedString = remember(text, activeWordIndex, style.colorArgb) {
            buildAnnotatedString {
                append(text)
                if (activeWordIndex >= 0) {
                    val matches = Regex("\\S+").findAll(text).toList()
                    val clamped = activeWordIndex.coerceAtMost(matches.lastIndex)
                    matches.forEachIndexed { idx, m ->
                        addStyle(
                            style = if (idx <= clamped) {
                                SpanStyle(
                                    color = Color(0xFFF6D98B),
                                    fontWeight = FontWeight.Bold,
                                )
                            } else {
                                SpanStyle(
                                    color = baseColor.copy(alpha = 0.58f),
                                )
                            },
                            start = m.range.first,
                            end = m.range.last + 1,
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .align(Alignment.TopCenter)
                .offset {
                    IntOffset(
                        x = xShiftDp.dp.roundToPx(),
                        y = yPosDp.roundToPx(),
                    )
                }
                .graphicsLayer {
                    translationY = -size.height / 2f
                    scaleX = animScale
                    scaleY = animScale
                }
                .alpha(totalAlpha)
                .then(
                    if (style.backgroundBoxOpacity > 0.01f) {
                        Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(style.backgroundBoxColorArgb).copy(alpha = style.backgroundBoxOpacity))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (style.outlineWidth > 0.2f) {
                Text(
                    text = text,
                    style = baseStyle.copy(
                        color = Color(style.outlineColorArgb),
                        shadow = null,
                        drawStyle = Stroke(
                            width = style.outlineWidth * scaleFactor * 2f,
                            join = StrokeJoin.Round,
                        ),
                    ),
                    modifier = Modifier.widthIn(max = availW * 0.88f),
                )
            }
            Text(
                text = annotatedText,
                style = baseStyle,
                modifier = Modifier.widthIn(max = availW * 0.88f),
            )
        }
    }
}

private data class PreviewBodyAnim(
    val text: String,
    val alpha: Float,
    val offsetDp: Float,
    val scale: Float,
    val glow: Float,
    val activeWordIndex: Int = -1,
)

private fun computePreviewBodyState(project: ProjectConfig, timeMs: Long): PreviewBodyAnim {
    val activeText: String
    val inProgress: Float
    val outProgress: Float
    val activeWordIdx: Int

    if (project.displayMode == DuaDisplayMode.FULL_CONTINUOUS || project.segments.isEmpty()) {
        activeText = project.duaFullText
        inProgress = ((timeMs - project.audio.trimStartMs).coerceAtLeast(0L) / 600f).coerceIn(0f, 1f)
        outProgress = 1f
        activeWordIdx = -1
    } else {
        val seg = project.segments.firstOrNull { timeMs in it.startMs..it.endMs }
            ?: project.segments.lastOrNull { timeMs >= it.startMs }
            ?: project.segments.first()
        activeText = seg.text
        val dur = (seg.endMs - seg.startMs).coerceAtLeast(500L)
        inProgress = ((timeMs - seg.startMs).toFloat() / min(450L, dur / 2)).coerceIn(0f, 1f)
        outProgress = ((seg.endMs - timeMs).toFloat() / min(350L, dur / 2)).coerceIn(0f, 1f)
        activeWordIdx = if (project.displayMode == DuaDisplayMode.WORD_SYNC) {
            SegmentationUtils.activeWordIndex(seg, timeMs)
        } else {
            -1
        }
    }

    val fade = min(inProgress, outProgress)
    return when (project.textAnimation) {
        TextAnimationType.NONE -> PreviewBodyAnim(activeText, 1f, 0f, 1f, 0f, activeWordIdx)
        TextAnimationType.FADE -> PreviewBodyAnim(activeText, fade, 0f, 1f, 0f, activeWordIdx)
        TextAnimationType.SLIDE_UP -> PreviewBodyAnim(activeText, fade, (1f - inProgress) * 16f, 1f, 0f, activeWordIdx)
        TextAnimationType.ZOOM_IN -> PreviewBodyAnim(activeText, fade, 0f, 0.92f + inProgress * 0.08f, 0f, activeWordIdx)
        TextAnimationType.GLOW -> {
            val pulse = (sin(timeMs / 400.0 * PI) * 0.5 + 0.5).toFloat()
            PreviewBodyAnim(activeText, fade, 0f, 1f, 6f + pulse * 10f, activeWordIdx)
        }
    }
}

private fun buildColorMatrix(brightness: Float, contrast: Float, saturation: Float): ColorMatrix {
    val result = ColorMatrix()
    val sat = ColorMatrix().apply { setToSaturation(saturation.coerceIn(0f, 2f)) }
    result.timesAssign(sat)

    val c = contrast.coerceIn(0.4f, 2f)
    val b = brightness * 255f
    val translate = (-0.5f * c + 0.5f) * 255f + b
    val cb = ColorMatrix(
        floatArrayOf(
            c, 0f, 0f, 0f, translate,
            0f, c, 0f, 0f, translate,
            0f, 0f, c, 0f, translate,
            0f, 0f, 0f, 1f, 0f,
        )
    )
    result.timesAssign(cb)
    return result
}
