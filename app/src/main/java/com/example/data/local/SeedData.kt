package com.example.data.local

import com.example.domain.model.AmbientEffectType
import com.example.domain.model.AspectRatioOption
import com.example.domain.model.AudioSourceType
import com.example.domain.model.AvailabilityStatus
import com.example.domain.model.BackgroundConfig
import com.example.domain.model.BackgroundType
import com.example.domain.model.BuiltInBackground
import com.example.domain.model.DownloadStatus
import com.example.domain.model.DuaFontOption
import com.example.domain.model.SegmentationUtils
import com.example.domain.model.SyncSegment
import com.example.domain.model.TemplateCategory
import com.example.domain.model.TemplateModel
import com.example.domain.model.TextAnimationType
import com.example.domain.model.TextElementStyle
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

object SeedData {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    val builtInBackgrounds: List<BuiltInBackground> = listOf(
        BuiltInBackground("sunset_mosque", "غروب المسجد الذهبي", "مسجد", "img_bg_sunset_mosque"),
        BuiltInBackground("islamic_arch", "الأقواس الأندلسية", "عمارة إسلامية", "img_bg_islamic_arch"),
        BuiltInBackground("sunrise_nature", "شروق السكينة", "طبيعة", "img_bg_sunrise_nature"),
        BuiltInBackground("splash_lantern", "فانوس الليل المبارك", "رمضان", "img_splash_lantern"),
        BuiltInBackground("royal_obsidian", "ظلام ملكي متدرج", "بسيط", "gradient_obsidian", 0xFF05070D, 0xFF141D33),
        BuiltInBackground("gold_midnight", "ذهب الليل الهادي", "ذهب فاخر", "gradient_gold_night", 0xFF0A0D16, 0xFF2B2110),
        BuiltInBackground("emerald_serenity", "سكينة زمردية", "طبيعة", "gradient_emerald", 0xFF061311, 0xFF0F2D27),
        BuiltInBackground("rainy_indigo", "ليلة مطر هادئة", "مطر", "gradient_rain", 0xFF080E1A, 0xFF1A2842),
    )

    fun initialDuas(): List<DuaEntity> = SeedDuasPart1.duas() + SeedDuasPart2.duas()

    fun initialReciters(): List<ReciterEntity> = listOf(
        ReciterEntity(
            id = "reciter_alafasy",
            name = "مشاري راشد العفاسي",
            bioOrStyle = "نبرة ندية وترتيل متقن — المكتبة السحابية الإسلامية",
            providerName = "Islamic Network / Quran.com",
            quranComReciterId = 7,
            islamicNetworkEdition = "ar.alafasy",
            everyAyahFolder = "Alafasy_128kbps",
            isBuiltIn = true,
            isFavorite = true,
            audioUri = null,
            audioFileName = "تلاوات قرآنية",
            audioSourceTypeId = AudioSourceType.CLOUD_CATALOG.id,
            durationMs = 0L,
            waveformJson = "[]",
        ),
        ReciterEntity(
            id = "reciter_husary",
            name = "محمود خليل الحصري",
            bioOrStyle = "مرتل بوضوح التجويد والأحكام — المكتبة السحابية الإسلامية",
            providerName = "Islamic Network / Quran.com",
            quranComReciterId = 6,
            islamicNetworkEdition = "ar.husary",
            everyAyahFolder = "Husary_128kbps",
            isBuiltIn = true,
            isFavorite = true,
            audioUri = null,
            audioFileName = "تلاوات قرآنية",
            audioSourceTypeId = AudioSourceType.CLOUD_CATALOG.id,
            durationMs = 0L,
            waveformJson = "[]",
        ),
        ReciterEntity(
            id = "reciter_abdulbasit",
            name = "عبد الباسط عبد الصمد",
            bioOrStyle = "تلاوة مرتلة خاشعة — المكتبة السحابية الإسلامية",
            providerName = "Islamic Network / Quran.com",
            quranComReciterId = 2,
            islamicNetworkEdition = "ar.abdulbasitmurattal",
            everyAyahFolder = "Abdul_Basit_Murattal_192kbps",
            isBuiltIn = true,
            isFavorite = true,
            audioUri = null,
            audioFileName = "تلاوات قرآنية",
            audioSourceTypeId = AudioSourceType.CLOUD_CATALOG.id,
            durationMs = 0L,
            waveformJson = "[]",
        ),
        ReciterEntity(
            id = "reciter_almuaiqly",
            name = "ماهر المعيقلي",
            bioOrStyle = "تلاوة الحرم المكي العذبة — المكتبة السحابية الإسلامية",
            providerName = "Islamic Network / EveryAyah",
            quranComReciterId = null,
            islamicNetworkEdition = "ar.mahermuaiqly",
            everyAyahFolder = "MaherAlMuaiqly128kbps",
            isBuiltIn = true,
            isFavorite = false,
            audioUri = null,
            audioFileName = "تلاوات قرآنية",
            audioSourceTypeId = AudioSourceType.CLOUD_CATALOG.id,
            durationMs = 0L,
            waveformJson = "[]",
        ),
        ReciterEntity(
            id = "reciter_aldosari",
            name = "ياسر الدوسري",
            bioOrStyle = "تلاوة مؤثرة خاشعة — EveryAyah",
            providerName = "EveryAyah",
            quranComReciterId = null,
            islamicNetworkEdition = null,
            everyAyahFolder = "Yasser_Ad-Dussary_128kbps",
            isBuiltIn = true,
            isFavorite = false,
            audioUri = null,
            audioFileName = "تلاوات قرآنية",
            audioSourceTypeId = AudioSourceType.CLOUD_CATALOG.id,
            durationMs = 0L,
            waveformJson = "[]",
        ),
        ReciterEntity(
            id = "reciter_fares",
            name = "فارس عباد",
            bioOrStyle = "أداء خاشع ومتزن — EveryAyah",
            providerName = "EveryAyah",
            quranComReciterId = null,
            islamicNetworkEdition = null,
            everyAyahFolder = "Fares_Abbad_64kbps",
            isBuiltIn = true,
            isFavorite = false,
            audioUri = null,
            audioFileName = "تلاوات قرآنية",
            audioSourceTypeId = AudioSourceType.CLOUD_CATALOG.id,
            durationMs = 0L,
            waveformJson = "[]",
        ),
        ReciterEntity(
            id = "reciter_alghamdi",
            name = "سعد الغامدي",
            bioOrStyle = "سكينة ووضوح مخارج — EveryAyah",
            providerName = "EveryAyah",
            quranComReciterId = null,
            islamicNetworkEdition = null,
            everyAyahFolder = "Ghamadi_40kbps",
            isBuiltIn = true,
            isFavorite = false,
            audioUri = null,
            audioFileName = "تلاوات قرآنية",
            audioSourceTypeId = AudioSourceType.CLOUD_CATALOG.id,
            durationMs = 0L,
            waveformJson = "[]",
        ),
        ReciterEntity(
            id = "reciter_alqattami",
            name = "ناصر القطامي",
            bioOrStyle = "أداء روحاني خاشع — EveryAyah",
            providerName = "EveryAyah",
            quranComReciterId = null,
            islamicNetworkEdition = null,
            everyAyahFolder = "Nasser_Alqatami_128kbps",
            isBuiltIn = true,
            isFavorite = false,
            audioUri = null,
            audioFileName = "تلاوات قرآنية",
            audioSourceTypeId = AudioSourceType.CLOUD_CATALOG.id,
            durationMs = 0L,
            waveformJson = "[]",
        ),
        ReciterEntity(
            id = "reciter_sudais",
            name = "عبد الرحمن السديس",
            bioOrStyle = "تلاوة إمام الحرم المكي — Islamic Network / Quran.com",
            providerName = "Islamic Network / Quran.com",
            quranComReciterId = 3,
            islamicNetworkEdition = "ar.abdurrahmaansudais",
            everyAyahFolder = "Abdurrahmaan_As-Sudais_192kbps",
            isBuiltIn = true,
            isFavorite = false,
            audioUri = null,
            audioFileName = "تلاوات قرآنية",
            audioSourceTypeId = AudioSourceType.CLOUD_CATALOG.id,
            durationMs = 0L,
            waveformJson = "[]",
        ),
        ReciterEntity(
            id = "reciter_shuraim",
            name = "سعود الشريم",
            bioOrStyle = "تلاوة متزنة رصينة — Islamic Network / Quran.com",
            providerName = "Islamic Network / Quran.com",
            quranComReciterId = 10,
            islamicNetworkEdition = "ar.saoodshuraym",
            everyAyahFolder = "Saood_ash-Shuraym_128kbps",
            isBuiltIn = true,
            isFavorite = false,
            audioUri = null,
            audioFileName = "تلاوات قرآنية",
            audioSourceTypeId = AudioSourceType.CLOUD_CATALOG.id,
            durationMs = 0L,
            waveformJson = "[]",
        ),
        ReciterEntity(
            id = "reciter_shatri",
            name = "أبو بكر الشاطري",
            bioOrStyle = "ترتيل عذب خاشع — Islamic Network / Quran.com",
            providerName = "Islamic Network / Quran.com",
            quranComReciterId = 4,
            islamicNetworkEdition = "ar.shaatree",
            everyAyahFolder = "Abu_Bakr_Ash-Shaatree_128kbps",
            isBuiltIn = true,
            isFavorite = false,
            audioUri = null,
            audioFileName = "تلاوات قرآنية",
            audioSourceTypeId = AudioSourceType.CLOUD_CATALOG.id,
            durationMs = 0L,
            waveformJson = "[]",
        ),
        ReciterEntity(
            id = "reciter_durayhim",
            name = "حمد الدريهم",
            bioOrStyle = "قارئ أذكار وأدعية حصن المسلم المعتمدة",
            providerName = "HisnAlMuslim.com",
            quranComReciterId = null,
            islamicNetworkEdition = null,
            everyAyahFolder = null,
            isBuiltIn = true,
            isFavorite = true,
            audioUri = null,
            audioFileName = "أذكار وأدعية حصن المسلم",
            audioSourceTypeId = AudioSourceType.CLOUD_CATALOG.id,
            durationMs = 0L,
            waveformJson = "[]",
        ),
    )

    fun initialCatalogRecordings(
        duas: List<DuaEntity> = initialDuas(),
        reciters: List<ReciterEntity> = initialReciters(),
    ): List<CatalogRecordingEntity> {
        val out = mutableListOf<CatalogRecordingEntity>()
        val quranReciters = reciters.filter { !it.islamicNetworkEdition.isNullOrBlank() || !it.everyAyahFolder.isNullOrBlank() }

        for (dua in duas) {
            val surah = dua.surahNumber
            val ayah = dua.ayahNumber
            val globalNum = dua.globalAyahNumber
            if (surah != null && ayah != null && globalNum != null) {
                val eaCode = QuranAyahIndex.everyAyahCode(surah, ayah)
                for (rec in quranReciters) {
                    val url = when {
                        !rec.islamicNetworkEdition.isNullOrBlank() ->
                            "https://cdn.islamic.network/quran/audio/128/${rec.islamicNetworkEdition}/$globalNum.mp3"
                        !rec.everyAyahFolder.isNullOrBlank() && eaCode != null ->
                            "https://everyayah.com/data/${rec.everyAyahFolder}/$eaCode.mp3"
                        else -> null
                    } ?: continue

                    val estimatedDuration = estimateDurationMs(dua.text)
                    val initialSegments = SegmentationUtils.segmentDuaText(dua.text, estimatedDuration)
                    out += CatalogRecordingEntity(
                        id = "${dua.id}__${rec.id}",
                        duaId = dua.id,
                        reciterId = rec.id,
                        reciterName = rec.name,
                        reciterImageUrl = rec.imageUrl,
                        duaTitle = dua.title,
                        duaCategoryId = dua.categoryId,
                        streamUrl = url,
                        downloadUrl = url,
                        durationMs = estimatedDuration,
                        audioFormat = "mp3",
                        fileSizeBytes = 0L,
                        language = "ar",
                        licenseInfo = "محتوى صوتي إسلامي معتمد (${rec.providerName})",
                        providerName = rec.providerName,
                        availabilityStatusId = AvailabilityStatus.AVAILABLE.id,
                        downloadStatusId = DownloadStatus.NOT_DOWNLOADED.id,
                        syncMetadataJson = json.encodeToString(ListSerializer(SyncSegment.serializer()), initialSegments),
                        hasVerifiedWordTimestamps = false,
                        lastCheckedAt = 0L,
                    )
                }
            }
        }
        return out
    }

    fun estimateDurationMs(text: String): Long {
        val wordCount = text.trim().split(Regex("\\s+")).count { it.isNotBlank() }.coerceAtLeast(3)
        return (wordCount * 850L).coerceIn(5_000L, 45_000L)
    }

    fun initialTemplates(): List<TemplateEntity> {
        val baseTitle = TextElementStyle(
            visible = true,
            font = DuaFontOption.CAIRO,
            fontSizeSp = 20f,
            isBold = true,
            colorArgb = 0xFFE2B75B,
            positionY = 0.25f,
        )
        val baseBody = TextElementStyle(
            visible = true,
            font = DuaFontOption.AMIRI,
            fontSizeSp = 28f,
            colorArgb = 0xFFF7F8FA,
            positionY = 0.50f,
        )
        val baseSource = TextElementStyle(
            visible = true,
            font = DuaFontOption.TAJAWAL,
            fontSizeSp = 13f,
            colorArgb = 0xFFB8C1D1,
            positionY = 0.74f,
        )
        val baseSignature = TextElementStyle(
            visible = true,
            font = DuaFontOption.CAIRO,
            fontSizeSp = 12f,
            colorArgb = 0xFFE2B75B,
            positionY = 0.90f,
            opacity = 0.85f,
        )

        val models = listOf(
            TemplateModel(
                id = "tpl_sunset_mosque",
                name = "غروب المسجد الذهبي",
                categoryId = TemplateCategory.SUNSET.id,
                description = "قالب عمودي فاخر بخلفية الغروب والمسجد مع خط أميري واضح",
                aspectRatio = AspectRatioOption.RATIO_9_16,
                textAnimation = TextAnimationType.FADE,
                background = BackgroundConfig(
                    type = BackgroundType.BUILTIN,
                    builtInId = "sunset_mosque",
                    overlayOpacity = 0.42f,
                    ambientEffect = AmbientEffectType.GOLD_DUST,
                ),
                titleStyle = baseTitle,
                bodyStyle = baseBody,
                sourceStyle = baseSource,
                signatureStyle = baseSignature,
            ),
            TemplateModel(
                id = "tpl_elegant_gold",
                name = "الذهب الملكي الفاخر",
                categoryId = TemplateCategory.ELEGANT_GOLD.id,
                description = "إضاءة ذهبية دافئة مع ذرات نور وحركة صعود ناعمة",
                aspectRatio = AspectRatioOption.RATIO_9_16,
                textAnimation = TextAnimationType.SLIDE_UP,
                background = BackgroundConfig(
                    type = BackgroundType.BUILTIN,
                    builtInId = "gold_midnight",
                    overlayOpacity = 0.25f,
                    ambientEffect = AmbientEffectType.GOLD_DUST,
                ),
                titleStyle = baseTitle.copy(colorArgb = 0xFFF6D98B),
                bodyStyle = baseBody.copy(colorArgb = 0xFFFAF6EE, shadowRadius = 12f),
                sourceStyle = baseSource.copy(colorArgb = 0xFFD9C38F),
                signatureStyle = baseSignature,
            ),
            TemplateModel(
                id = "tpl_islamic_arch",
                name = "الأقواس الأندلسية",
                categoryId = TemplateCategory.ISLAMIC_ARCHITECTURE.id,
                description = "عمارة إسلامية مضاءة بالفوانيس الذهبية",
                aspectRatio = AspectRatioOption.RATIO_9_16,
                textAnimation = TextAnimationType.GLOW,
                background = BackgroundConfig(
                    type = BackgroundType.BUILTIN,
                    builtInId = "islamic_arch",
                    overlayOpacity = 0.48f,
                    ambientEffect = AmbientEffectType.GOLD_DUST,
                ),
                titleStyle = baseTitle,
                bodyStyle = baseBody,
                sourceStyle = baseSource,
                signatureStyle = baseSignature,
            ),
            TemplateModel(
                id = "tpl_nature_dawn",
                name = "شروق السكينة",
                categoryId = TemplateCategory.NATURE.id,
                description = "طبيعة هادئة عند الفجر مثالية لأدعية الصباح والرزق",
                aspectRatio = AspectRatioOption.RATIO_16_9,
                textAnimation = TextAnimationType.FADE,
                background = BackgroundConfig(
                    type = BackgroundType.BUILTIN,
                    builtInId = "sunrise_nature",
                    overlayOpacity = 0.35f,
                    ambientEffect = AmbientEffectType.NONE,
                ),
                titleStyle = baseTitle.copy(positionY = 0.20f),
                bodyStyle = baseBody.copy(fontSizeSp = 24f, positionY = 0.48f),
                sourceStyle = baseSource.copy(positionY = 0.75f),
                signatureStyle = baseSignature.copy(positionY = 0.89f),
            ),
            TemplateModel(
                id = "tpl_rain_night",
                name = "سكينة المطر",
                categoryId = TemplateCategory.RAIN.id,
                description = "أجواء ليلية ممطرة هادئة تبعث الطمأنينة والخشوع",
                aspectRatio = AspectRatioOption.RATIO_9_16,
                textAnimation = TextAnimationType.FADE,
                background = BackgroundConfig(
                    type = BackgroundType.BUILTIN,
                    builtInId = "rainy_indigo",
                    overlayOpacity = 0.30f,
                    ambientEffect = AmbientEffectType.GENTLE_RAIN,
                ),
                titleStyle = baseTitle.copy(colorArgb = 0xFF9EC5FF),
                bodyStyle = baseBody.copy(font = DuaFontOption.TAJAWAL),
                sourceStyle = baseSource,
                signatureStyle = baseSignature.copy(colorArgb = 0xFF9EC5FF),
            ),
            TemplateModel(
                id = "tpl_mosque_serenity",
                name = "رحاب المسجد",
                categoryId = TemplateCategory.MOSQUE.id,
                description = "تصميم متوازن بنسبة 1:1 للمنشورات الروحانية",
                aspectRatio = AspectRatioOption.RATIO_1_1,
                textAnimation = TextAnimationType.ZOOM_IN,
                background = BackgroundConfig(
                    type = BackgroundType.BUILTIN,
                    builtInId = "sunset_mosque",
                    overlayOpacity = 0.45f,
                    ambientEffect = AmbientEffectType.GOLD_DUST,
                ),
                titleStyle = baseTitle.copy(positionY = 0.22f),
                bodyStyle = baseBody.copy(fontSizeSp = 24f, positionY = 0.50f),
                sourceStyle = baseSource.copy(positionY = 0.76f),
                signatureStyle = baseSignature.copy(positionY = 0.90f),
            ),
            TemplateModel(
                id = "tpl_ramadan_lantern",
                name = "ليالي رمضان",
                categoryId = TemplateCategory.RAMADAN.id,
                description = "فانوس رمضاني متوهج وهلال الليل للأدعية الرمضانية",
                aspectRatio = AspectRatioOption.RATIO_9_16,
                textAnimation = TextAnimationType.GLOW,
                background = BackgroundConfig(
                    type = BackgroundType.BUILTIN,
                    builtInId = "splash_lantern",
                    overlayOpacity = 0.40f,
                    ambientEffect = AmbientEffectType.STARS_SHIMMER,
                ),
                titleStyle = baseTitle,
                bodyStyle = baseBody,
                sourceStyle = baseSource,
                signatureStyle = baseSignature,
            ),
            TemplateModel(
                id = "tpl_minimalist_dark",
                name = "تصميم بسيط داكن",
                categoryId = TemplateCategory.MINIMALIST.id,
                description = "تركيز كامل على نص الدعاء بخلفية داكنة أنيقة",
                aspectRatio = AspectRatioOption.RATIO_9_16,
                textAnimation = TextAnimationType.FADE,
                background = BackgroundConfig(
                    type = BackgroundType.BUILTIN,
                    builtInId = "royal_obsidian",
                    overlayOpacity = 0.15f,
                    ambientEffect = AmbientEffectType.NONE,
                ),
                titleStyle = baseTitle.copy(font = DuaFontOption.CAIRO),
                bodyStyle = baseBody.copy(font = DuaFontOption.CAIRO, fontSizeSp = 24f),
                sourceStyle = baseSource,
                signatureStyle = baseSignature,
            ),
        )

        return models.mapIndexed { index, m ->
            TemplateEntity(
                id = m.id,
                name = m.name,
                categoryId = m.categoryId,
                description = m.description,
                isBuiltIn = true,
                configJson = json.encodeToString(TemplateModel.serializer(), m),
                createdAt = 1_700_000_000_000L - index * 1000L,
            )
        }
    }
}
