package com.example

import com.example.data.local.QuranAyahIndex
import com.example.data.local.SeedData
import com.example.data.remote.CatalogApiClient
import com.example.domain.model.AspectRatioOption
import com.example.domain.model.DuaCategory
import com.example.domain.model.SegmentationUtils
import com.example.domain.model.TemplateCategory
import com.example.domain.model.VideoQualityOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun all21DuaCategoriesAnd300PlusDuasAreSeeded() {
        val duas = SeedData.initialDuas()
        assertEquals(21, DuaCategory.entries.size)
        assertTrue("Expected at least 300 seeded duas, got ${duas.size}", duas.size >= 300)
        val seededCategories = duas.map { it.categoryId }.toSet()
        DuaCategory.entries.forEach { cat ->
            assertTrue("Missing seeded duas for category ${cat.arabicTitle}", cat.id in seededCategories)
        }
    }

    @Test
    fun recitersAndOnlineCatalogRecordingsAreSeededWithHttpsUrls() {
        val duas = SeedData.initialDuas()
        val reciters = SeedData.initialReciters()
        val recordings = SeedData.initialCatalogRecordings(duas, reciters)
        assertTrue("Expected multiple real reciters", reciters.size >= 10)
        assertTrue("Expected rich online catalog recordings", recordings.size > duas.size)
        recordings.forEach { rec ->
            assertTrue("Stream URL must be HTTPS: ${rec.streamUrl}", rec.streamUrl.startsWith("https://"))
            assertTrue("Download URL must be HTTPS: ${rec.downloadUrl}", rec.downloadUrl.startsWith("https://"))
            assertTrue("Duration must be positive", rec.durationMs > 0L)
        }
    }

    @Test
    fun quranAyahIndexComputesExactGlobalNumbersAndEveryAyahCodes() {
        assertEquals(1, QuranAyahIndex.globalNumber(1, 1))
        assertEquals(262, QuranAyahIndex.globalNumber(2, 255))
        assertEquals(293, QuranAyahIndex.globalNumber(2, 286))
        assertEquals("002255", QuranAyahIndex.everyAyahCode(2, 255))
        assertEquals("001001", QuranAyahIndex.everyAyahCode(1, 1))
    }

    @Test
    fun parseQuranComTimestampsExtractsWordSpans() {
        val sampleJson = """
            {
              "audio_file": {
                "timestamps": [
                  {
                    "verse_key": "2:201",
                    "segments": [
                      [1, 12000, 12600],
                      [2, 12600, 13400],
                      [3, 13400, 14100]
                    ]
                  }
                ]
              }
            }
        """.trimIndent()
        val spans = CatalogApiClient().parseQuranComTimestamps(sampleJson, 2, 201)
        assertEquals(3, spans.size)
        assertEquals(12000L to 12600L, spans[0])
        assertEquals(13400L to 14100L, spans[2])
    }

    @Test
    fun buildSegmentsFromQuranWordTimingsNormalizesAndTracksActiveWord() {
        val text = "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً"
        val spans = listOf(
            10000L to 10800L,
            10800L to 11600L,
            11600L to 12100L,
            12100L to 12900L,
            12900L to 13800L,
        )
        val segments = SegmentationUtils.buildSegmentsFromQuranWordTimings(text, spans, 4000L)
        assertEquals(1, segments.size)
        val seg = segments.first()
        assertEquals(0L, seg.startMs)
        assertEquals(3800L, seg.endMs)
        assertEquals(5, seg.words.size)
        assertEquals(0, SegmentationUtils.activeWordIndex(seg, 100L))
        assertEquals(2, SegmentationUtils.activeWordIndex(seg, 1700L))
        assertEquals(4, SegmentationUtils.activeWordIndex(seg, 3500L))
    }

    @Test
    fun all8TemplateCategoriesAreSeeded() {
        val templates = SeedData.initialTemplates()
        val seededTemplateCategories = templates.map { it.categoryId }.toSet()
        TemplateCategory.entries.forEach { cat ->
            assertTrue("Missing seeded template for ${cat.arabicName}", cat.id in seededTemplateCategories)
        }
    }

    @Test
    fun segmentationSplitsArabicDuaWithMonotonicTimestamps() {
        val duaText = "اللَّهُمَّ ارْزُقْنَا رِزْقًا حَلَالًا طَيِّبًا، وَسَعَةً فِي الْمَعَاشِ، وَبَارِكْ لَنَا فِي رِزْقِنَا، وَأَغْنِنَا بِفَضْلِكَ عَمَّنْ سِوَاكَ."
        val segments = SegmentationUtils.segmentDuaText(duaText, 28_000L)
        assertTrue(segments.size >= 3)
        var prevEnd = 0L
        segments.forEach { seg ->
            assertTrue(seg.text.isNotBlank())
            assertTrue(seg.startMs >= prevEnd)
            assertTrue(seg.endMs > seg.startMs)
            assertTrue(seg.words.isNotEmpty())
            prevEnd = seg.endMs
        }
        assertEquals(28_000L, segments.last().endMs)
    }

    @Test
    fun aspectRatiosProduceEvenDimensions() {
        AspectRatioOption.entries.forEach { ratio ->
            VideoQualityOption.entries.forEach { quality ->
                val (w, h) = ratio.resolution(quality)
                assertTrue("Width must be even for H.264", w % 2 == 0)
                assertTrue("Height must be even for H.264", h % 2 == 0)
            }
        }
    }
}
