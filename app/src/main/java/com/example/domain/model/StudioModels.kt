package com.example.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class AspectRatioOption(
    val id: String,
    val label: String,
    val ratio: Float,
) {
    RATIO_9_16("9:16", "9:16", 9f / 16f),
    RATIO_16_9("16:9", "16:9", 16f / 9f),
    RATIO_1_1("1:1", "1:1", 1f);

    fun resolution(quality: VideoQualityOption): Pair<Int, Int> {
        val shortSide = quality.shortSidePx
        return when (this) {
            RATIO_9_16 -> shortSide to ((shortSide * 16f / 9f).toInt() and -2)
            RATIO_16_9 -> ((shortSide * 16f / 9f).toInt() and -2) to shortSide
            RATIO_1_1 -> shortSide to shortSide
        }
    }
}

@Serializable
enum class VideoQualityOption(
    val id: String,
    val label: String,
    val shortSidePx: Int,
) {
    P720("720p", "720p", 720),
    P1080("1080p", "1080p", 1080),
    P2K("2K", "2K", 1440),
    P4K("4K", "4K", 2160),
}

@Serializable
enum class FrameRateOption(val fps: Int, val label: String) {
    FPS_24(24, "24"),
    FPS_30(30, "30"),
    FPS_60(60, "60"),
}

@Serializable
enum class BitrateOption(val id: String, val arabicLabel: String, val bpsMultiplier: Float) {
    LOW("low", "خفيف", 0.65f),
    MEDIUM("medium", "متوازن", 1.0f),
    HIGH("high", "عالي", 1.5f),
    ULTRA("ultra", "فائق", 2.1f);

    fun computeVideoBitrate(quality: VideoQualityOption, fps: Int): Int {
        val base = when (quality) {
            VideoQualityOption.P720 -> 4_500_000
            VideoQualityOption.P1080 -> 8_500_000
            VideoQualityOption.P2K -> 15_000_000
            VideoQualityOption.P4K -> 28_000_000
        }
        val fpsFactor = if (fps >= 60) 1.35f else 1.0f
        return (base * bpsMultiplier * fpsFactor).toInt()
    }
}

@Serializable
enum class AudioQualityOption(val id: String, val label: String, val bitrateBps: Int) {
    AAC_128("128k", "128 kbps", 128_000),
    AAC_192("192k", "192 kbps", 192_000),
    AAC_320("320k", "320 kbps", 320_000),
}

@Serializable
enum class DuaFontOption(val id: String, val arabicName: String) {
    AMIRI("amiri", "أميري (نسخ إسلامي)"),
    CAIRO("cairo", "القاهرة (عصري)"),
    TAJAWAL("tajawal", "تجوّل (ناعم)"),
}

@Serializable
enum class TextAnimationType(val id: String, val arabicName: String) {
    NONE("none", "بدون حركة"),
    FADE("fade", "تلاشي ناعم"),
    SLIDE_UP("slide_up", "صعود متدرج"),
    ZOOM_IN("zoom_in", "تكبير هادئ"),
    GLOW("glow", "توهج نوراني"),
}

@Serializable
enum class TextAlignmentOption(val id: String, val arabicName: String) {
    CENTER("center", "وسط"),
    RIGHT("right", "يمين"),
    LEFT("left", "يسار"),
}

@Serializable
enum class DuaDisplayMode(val id: String, val arabicName: String) {
    WORD_SYNC("word", "كلمة بكلمة (متزامن)"),
    SYNCED_SEGMENTS("synced", "جملة بجملة (متزامن)"),
    FULL_CONTINUOUS("full", "النص الكامل مستمراً"),
}

@Serializable
enum class BackgroundType(val id: String) {
    BUILTIN("builtin"),
    IMAGE_URI("image_uri"),
    VIDEO_URI("video_uri"),
    SOLID_GRADIENT("solid_gradient"),
}

@Serializable
enum class AmbientEffectType(val id: String, val arabicName: String) {
    NONE("none", "بدون تأثير"),
    GOLD_DUST("gold_dust", "ذرات نور ذهبية"),
    GENTLE_RAIN("gentle_rain", "قطرات مطر هادئة"),
    STARS_SHIMMER("stars_shimmer", "وميض نجوم الليل"),
}

@Serializable
data class BuiltInBackground(
    val id: String,
    val title: String,
    val category: String,
    val drawableKey: String,
    val gradientStartHex: Long = 0xFF070A12,
    val gradientEndHex: Long = 0xFF141C30,
)

@Serializable
data class TextElementStyle(
    val visible: Boolean = true,
    val font: DuaFontOption = DuaFontOption.AMIRI,
    val fontSizeSp: Float = 26f,
    val isBold: Boolean = false,
    val colorArgb: Long = 0xFFF7F8FA,
    val shadowRadius: Float = 8f,
    val shadowColorArgb: Long = 0xCC000000,
    val outlineWidth: Float = 0f,
    val outlineColorArgb: Long = 0xFF000000,
    val backgroundBoxColorArgb: Long = 0x00000000,
    val backgroundBoxOpacity: Float = 0f,
    val lineSpacingMultiplier: Float = 1.45f,
    val letterSpacingSp: Float = 0f,
    val alignment: TextAlignmentOption = TextAlignmentOption.CENTER,
    val positionX: Float = 0.5f, // 0..1 normalized
    val positionY: Float = 0.52f, // 0..1 normalized
    val opacity: Float = 1f,
)

@Serializable
data class BackgroundConfig(
    val type: BackgroundType = BackgroundType.BUILTIN,
    val builtInId: String = "sunset_mosque",
    val mediaUri: String? = null,
    val gradientStartArgb: Long = 0xFF070A12,
    val gradientEndArgb: Long = 0xFF17223B,
    val zoom: Float = 1f,
    val panX: Float = 0f, // -1..1
    val panY: Float = 0f, // -1..1
    val brightness: Float = 0f, // -0.5..0.5
    val contrast: Float = 1f, // 0.5..1.8
    val saturation: Float = 1f, // 0..1.8
    val blurRadius: Float = 0f, // 0..25
    val overlayColorArgb: Long = 0xFF050811,
    val overlayOpacity: Float = 0.35f,
    val ambientEffect: AmbientEffectType = AmbientEffectType.GOLD_DUST,
)

@Serializable
data class AudioConfig(
    val recordingId: String? = null,
    val reciterId: String? = null,
    val reciterName: String = "",
    val audioUri: String? = null,
    val localCachePath: String? = null,
    val isOfflineCached: Boolean = false,
    val audioDisplayName: String = "",
    val mainVolume: Float = 1f,
    val bgMusicUri: String? = null,
    val bgMusicName: String = "",
    val bgMusicVolume: Float = 0.25f,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 28_000L,
    val fadeInMs: Long = 500L,
    val fadeOutMs: Long = 800L,
    val totalDurationMs: Long = 28_000L,
    val waveformPeaks: List<Float> = emptyList(),
)

@Serializable
data class WordTimestamp(
    val word: String,
    val startMs: Long,
    val endMs: Long,
)

@Serializable
data class SyncSegment(
    val id: String,
    val text: String,
    val startMs: Long,
    val endMs: Long,
    val words: List<WordTimestamp> = emptyList(),
)

@Serializable
data class ProjectConfig(
    val id: String,
    val name: String,
    val duaId: String,
    val duaTitle: String,
    val duaFullText: String,
    val duaSource: String,
    val duaCategoryId: String,
    val aspectRatio: AspectRatioOption = AspectRatioOption.RATIO_9_16,
    val displayMode: DuaDisplayMode = DuaDisplayMode.SYNCED_SEGMENTS,
    val textAnimation: TextAnimationType = TextAnimationType.FADE,
    val background: BackgroundConfig = BackgroundConfig(),
    val audio: AudioConfig = AudioConfig(),
    val titleStyle: TextElementStyle = TextElementStyle(
        visible = true,
        font = DuaFontOption.CAIRO,
        fontSizeSp = 20f,
        isBold = true,
        colorArgb = 0xFFE2B75B,
        positionY = 0.28f,
    ),
    val bodyStyle: TextElementStyle = TextElementStyle(
        visible = true,
        font = DuaFontOption.AMIRI,
        fontSizeSp = 28f,
        isBold = false,
        colorArgb = 0xFFF7F8FA,
        positionY = 0.52f,
    ),
    val sourceStyle: TextElementStyle = TextElementStyle(
        visible = true,
        font = DuaFontOption.TAJAWAL,
        fontSizeSp = 13f,
        isBold = false,
        colorArgb = 0xFFB8C1D1,
        positionY = 0.75f,
    ),
    val signatureText: String = "noor.aldua.official",
    val signatureStyle: TextElementStyle = TextElementStyle(
        visible = true,
        font = DuaFontOption.CAIRO,
        fontSizeSp = 12f,
        isBold = false,
        colorArgb = 0xFFE2B75B,
        positionY = 0.90f,
        opacity = 0.85f,
    ),
    val segments: List<SyncSegment> = emptyList(),
    val updatedAt: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis(),
)

enum class TemplateCategory(val id: String, val arabicName: String) {
    ELEGANT_GOLD("elegant_gold", "ذهب فاخر"),
    ISLAMIC_ARCHITECTURE("islamic_architecture", "عمارة إسلامية"),
    NATURE("nature", "طبيعة"),
    RAIN("rain", "مطر"),
    SUNSET("sunset", "غروب"),
    MOSQUE("mosque", "مسجد"),
    RAMADAN("ramadan", "رمضان"),
    MINIMALIST("minimalist", "بسيط");

    companion object {
        fun fromId(id: String): TemplateCategory =
            entries.firstOrNull { it.id == id } ?: ELEGANT_GOLD
    }
}

@Serializable
data class TemplateModel(
    val id: String,
    val name: String,
    val categoryId: String,
    val description: String,
    val isBuiltIn: Boolean = true,
    val aspectRatio: AspectRatioOption = AspectRatioOption.RATIO_9_16,
    val textAnimation: TextAnimationType = TextAnimationType.FADE,
    val background: BackgroundConfig,
    val titleStyle: TextElementStyle,
    val bodyStyle: TextElementStyle,
    val sourceStyle: TextElementStyle,
    val signatureStyle: TextElementStyle,
) {
    val category: TemplateCategory get() = TemplateCategory.fromId(categoryId)
}

@Serializable
data class ExportHistoryItem(
    val id: String,
    val projectId: String,
    val projectName: String,
    val outputUri: String,
    val filePath: String,
    val qualityLabel: String,
    val aspectRatioLabel: String,
    val fps: Int,
    val fileSizeBytes: Long,
    val exportedAt: Long = System.currentTimeMillis(),
)

@Serializable
data class AppSettings(
    val languageCode: String = "ar",
    val themeModeId: String = "luxury_navy",
    val defaultReciterId: String? = null,
    val defaultFontId: String = DuaFontOption.AMIRI.id,
    val defaultSignature: String = "noor.aldua.official",
    val defaultAspectRatioId: String = AspectRatioOption.RATIO_9_16.id,
    val defaultQualityId: String = VideoQualityOption.P1080.id,
    val defaultFps: Int = 30,
    val defaultMainVolume: Float = 1.0f,
    val defaultFadeInMs: Long = 500L,
    val defaultFadeOutMs: Long = 800L,
)
