package com.example.domain.model

import java.util.UUID

object SegmentationUtils {

    /**
     * Splits Arabic Dua text cleanly into natural sentence or clause segments
     * while preserving full Arabic diacritics (tashkeel) and populating per-word timestamps.
     */
    fun segmentDuaText(fullText: String, totalDurationMs: Long): List<SyncSegment> {
        val cleaned = fullText.trim()
        if (cleaned.isEmpty()) return emptyList()

        // Split by newlines or Arabic/standard punctuation marks while keeping delimiters
        val rawParts = cleaned
            .split(Regex("(?<=[،؛.؟!\n])"))
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val parts = if (rawParts.size <= 1 && cleaned.length > 65) {
            val words = cleaned.split(Regex("\\s+")).filter { it.isNotBlank() }
            val chunkCount = (words.size / 6).coerceIn(2, 6)
            val chunkSize = (words.size + chunkCount - 1) / chunkCount
            words.chunked(chunkSize).map { it.joinToString(" ") }
        } else {
            rawParts
        }

        val safeDuration = totalDurationMs.coerceAtLeast(4_000L)
        val totalChars = parts.sumOf { it.length.coerceAtLeast(1) }.toFloat()

        var cursorMs = 0L
        return parts.mapIndexed { index, text ->
            val weight = text.length.coerceAtLeast(1) / totalChars
            val segDuration = if (index == parts.lastIndex) {
                (safeDuration - cursorMs).coerceAtLeast(800L)
            } else {
                (safeDuration * weight).toLong().coerceAtLeast(1_000L)
            }
            val start = cursorMs
            val end = (start + segDuration).coerceAtMost(safeDuration).coerceAtLeast(start + 500L)
            cursorMs = end
            SyncSegment(
                id = UUID.randomUUID().toString(),
                text = text,
                startMs = start,
                endMs = end,
                words = buildWordTimestampsForSegment(text, start, end),
            )
        }
    }

    fun redistributeEvenly(segments: List<SyncSegment>, totalDurationMs: Long): List<SyncSegment> {
        if (segments.isEmpty()) return emptyList()
        val safeDuration = totalDurationMs.coerceAtLeast(segments.size * 1_000L)
        val totalChars = segments.sumOf { it.text.length.coerceAtLeast(1) }.toFloat()
        var cursor = 0L
        return segments.mapIndexed { idx, seg ->
            val weight = seg.text.length.coerceAtLeast(1) / totalChars
            val dur = if (idx == segments.lastIndex) {
                (safeDuration - cursor).coerceAtLeast(800L)
            } else {
                (safeDuration * weight).toLong().coerceAtLeast(1_000L)
            }
            val start = cursor
            val end = (start + dur).coerceAtMost(safeDuration).coerceAtLeast(start + 500L)
            cursor = end
            seg.copy(
                startMs = start,
                endMs = end,
                words = buildWordTimestampsForSegment(seg.text, start, end),
            )
        }
    }

    /**
     * Generates proportional word timestamps for a single segment based on Arabic letter weight
     * (ignoring diacritics for timing length so words with dense tashkeel aren't over-weighted).
     */
    fun buildWordTimestampsForSegment(
        segmentText: String,
        startMs: Long,
        endMs: Long,
    ): List<WordTimestamp> {
        val rawWords = segmentText.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (rawWords.isEmpty()) return emptyList()
        val safeEnd = endMs.coerceAtLeast(startMs + rawWords.size * 80L)
        val totalSpan = (safeEnd - startMs).coerceAtLeast(100L)

        val weights = rawWords.map { w ->
            val baseLetters = w.count { ch -> !isArabicDiacritic(ch) }.coerceAtLeast(1)
            baseLetters.toFloat() + 1.2f // slight inter-word pause weight
        }
        val totalWeight = weights.sum().coerceAtLeast(1f)

        var cursor = startMs
        return rawWords.mapIndexed { idx, word ->
            val wEnd = if (idx == rawWords.lastIndex) {
                safeEnd
            } else {
                (cursor + (totalSpan * (weights[idx] / totalWeight)).toLong())
                    .coerceAtLeast(cursor + 60L)
                    .coerceAtMost(safeEnd)
            }
            val ts = WordTimestamp(word = word, startMs = cursor, endMs = wEnd)
            cursor = wEnd
            ts
        }
    }

    /**
     * Maps Quran.com v4 word segments ([wordIndex1Based, startMsAbs, endMsAbs]) onto a single Dua's text.
     * Normalizes all timestamps so verseStartMs maps to 0L.
     */
    fun buildSegmentsFromQuranWordTimings(
        duaText: String,
        wordSpansZeroBased: List<Pair<Long, Long>>,
        fallbackDurationMs: Long,
    ): List<SyncSegment> {
        val cleaned = duaText.trim()
        if (cleaned.isEmpty() || wordSpansZeroBased.isEmpty()) {
            return segmentDuaText(duaText, fallbackDurationMs)
        }

        val rawParts = cleaned
            .split(Regex("(?<=[،؛.؟!\n])"))
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .ifEmpty { listOf(cleaned) }

        val minStart = wordSpansZeroBased.minOf { it.first }
        val normalizedSpans = wordSpansZeroBased.map { (s, e) ->
            val ns = (s - minStart).coerceAtLeast(0L)
            val ne = (e - minStart).coerceAtLeast(ns + 80L)
            ns to ne
        }
        val totalSpanMs = normalizedSpans.maxOf { it.second }.coerceAtLeast(1_000L)

        val allWords = rawParts.flatMap { part ->
            part.split(Regex("\\s+")).filter { it.isNotBlank() }
        }
        if (allWords.isEmpty()) return segmentDuaText(duaText, totalSpanMs)

        // Map each Arabic word to a normalized time span (either 1:1 with Quran.com or proportionally interpolated)
        val mappedWords: List<WordTimestamp> = allWords.mapIndexed { idx, word ->
            val mappedIdx = if (allWords.size == normalizedSpans.size) {
                idx
            } else {
                ((idx.toFloat() / allWords.size.coerceAtLeast(1)) * normalizedSpans.size)
                    .toInt()
                    .coerceIn(0, normalizedSpans.lastIndex)
            }
            val span = normalizedSpans[mappedIdx]
            WordTimestamp(word = word, startMs = span.first, endMs = span.second)
        }

        var wordCursor = 0
        return rawParts.mapIndexed { segIdx, partText ->
            val partWords = partText.split(Regex("\\s+")).filter { it.isNotBlank() }
            val count = partWords.size.coerceAtLeast(1)
            val slice = mappedWords.subList(
                wordCursor.coerceAtMost(mappedWords.size),
                (wordCursor + count).coerceAtMost(mappedWords.size),
            )
            wordCursor += count
            val segStart = slice.firstOrNull()?.startMs ?: if (segIdx == 0) 0L else totalSpanMs
            val segEnd = slice.lastOrNull()?.endMs?.coerceAtLeast(segStart + 250L) ?: totalSpanMs
            SyncSegment(
                id = UUID.randomUUID().toString(),
                text = partText,
                startMs = segStart,
                endMs = segEnd,
                words = slice,
            )
        }
    }

    /**
     * Returns index of currently spoken word in [segment] at [timeMs], or -1 if before start.
     */
    fun activeWordIndex(segment: SyncSegment, timeMs: Long): Int {
        val words = segment.words.ifEmpty {
            buildWordTimestampsForSegment(segment.text, segment.startMs, segment.endMs)
        }
        if (words.isEmpty()) return -1
        if (timeMs < words.first().startMs) return -1
        val exact = words.indexOfLast { timeMs >= it.startMs }
        return exact.coerceIn(0, words.lastIndex)
    }

    private fun isArabicDiacritic(ch: Char): Boolean {
        val code = ch.code
        return code in 0x064B..0x065F || code == 0x0670 || code in 0x06D6..0x06ED
    }
}
