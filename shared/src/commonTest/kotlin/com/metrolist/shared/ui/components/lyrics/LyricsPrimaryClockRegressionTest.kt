package com.metrolist.shared.ui.components.lyrics

import com.metrolist.shared.model.LyricsEntry
import com.metrolist.shared.model.WordTimestamp
import kotlin.test.Test
import kotlin.test.assertEquals

class LyricsPrimaryClockRegressionTest {
    @Test
    fun auxiliaryRomanizationDoesNotMoveTheOriginalVerseClock() {
        val original =
            listOf(
                LyricsEntry(21_000, "First", listOf(WordTimestamp("First", 21.0, 23.0))),
                LyricsEntry(24_000, "Second", listOf(WordTimestamp("Second", 24.0, 26.0))),
            )
        val withAuxiliary =
            original.map {
                it.copy(romanizedText = "Auxiliary", romanizedWords = listOf(WordTimestamp("Auxiliary", 1.0, 99.0)))
            }

        fun timeline(lines: List<LyricsEntry>) =
            buildLyricsTimelineItems(lines.mapIndexed { index, entry -> LyricsListItem.Line(index, entry) }, lines)
        val expected = timeline(original)
        val actual = timeline(withAuxiliary)
        assertEquals(expected.map { it.startTimeMs to it.sourceEndTimeMs }, actual.map { it.startTimeMs to it.sourceEndTimeMs })
        val engine = LyricsSyncEngine(actual, 0, activeByRealTiming = true)
        assertEquals(listOf(0), engine.update(21_000, true, true).activeLineIndices)
        assertEquals(listOf(1), engine.update(24_000, true, true).activeLineIndices)
        assertEquals(listOf(0), engine.update(21_000, true, true).activeLineIndices)
    }

    @Test
    fun romanizationTimingRemainsAvailableWhenOriginalWordsHaveNoTimings() {
        val line = LyricsEntry(21_000, "Original", romanizedWords = listOf(WordTimestamp("Romanized", 21.0, 23.0)))
        val item = buildLyricsTimelineItems(listOf(LyricsListItem.Line(0, line)), listOf(line)).single()
        assertEquals(21_000L, item.startTimeMs)
        assertEquals(23_000L, item.sourceEndTimeMs)
    }
}
