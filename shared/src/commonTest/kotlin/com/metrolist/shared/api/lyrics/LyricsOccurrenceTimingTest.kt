/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.shared.api.lyrics

import com.metrolist.shared.model.LyricsEntry
import com.metrolist.shared.model.MlxDocument
import com.metrolist.shared.model.WordTimestamp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class LyricsOccurrenceTimingTest {
    @Test
    fun repeatsShiftWordsEndsAndMatchingRomanizationExactlyOnce() {
        val words = listOf(WordTimestamp("Verse", 1.25, 2.0))
        val first = LyricsEntry(1_000, "Verse", words, endTime = 2_000, romanizedWords = words)
        val repeated = first.copy(time = 61_000)
        val document = MlxDocument(lines = listOf(first, repeated))
        val repaired = document.withRepeatedWordTimingAnchors()
        assertEquals(first, repaired.lines[0])
        assertEquals(
            61.25,
            repaired.lines[1]
                .words!!
                .single()
                .startTime,
        )
        assertEquals(62_000L, repaired.lines[1].endTime)
        assertEquals(repaired.lines[1].words, repaired.lines[1].romanizedWords)
        assertSame(repaired, repaired.withRepeatedWordTimingAnchors())
        assertEquals(
            1.25,
            document.lines[1]
                .words!!
                .single()
                .startTime,
        )
    }

    @Test
    fun independentTimingsOverlapsAndDifferentTextArePreserved() {
        val first = LyricsEntry(1_000, "Verse", listOf(WordTimestamp("Verse", 1.0, 3.0)))
        val overlapping = first.copy(time = 2_000)
        val independent = first.copy(time = 61_000, words = listOf(WordTimestamp("Verse", 60.9, 63.0)))
        val different = first.copy(time = 81_000, text = "Different verse")
        val document = MlxDocument(lines = listOf(first, overlapping, independent, different))
        assertSame(document, document.withRepeatedWordTimingAnchors())
    }

    @Test
    fun sourceOffsetIsAppliedAfterOccurrenceAnchors() {
        val lines = MlxParser.parse("[offset:500]\n[00:01][01:01]<00:01>Verse<00:02>").lines
        assertEquals(listOf(1_500L, 61_500L), lines.map { it.time })
        assertEquals(listOf(1.5, 61.5), lines.map { it.words!!.first().startTime })
    }

    @Test
    fun alreadyAlignedRomanizationAndExplicitEndArePreserved() {
        val words = listOf(WordTimestamp("Verse", 1.0, 2.0))
        val romanized = listOf(WordTimestamp("Romanized", 61.0, 62.0))
        val document =
            MlxDocument(
                lines =
                    listOf(
                        LyricsEntry(1_000, "Verse", words),
                        LyricsEntry(61_000, "Verse", words, endTime = 63_000, romanizedWords = romanized),
                    ),
            )
        val repeated = document.withRepeatedWordTimingAnchors().lines[1]
        assertEquals(63_000L, repeated.endTime)
        assertEquals(romanized, repeated.romanizedWords)
    }
}
