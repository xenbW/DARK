package com.metrolist.shared.ui.components.lyrics

import com.metrolist.shared.api.lyrics.LyricsUtils
import com.metrolist.shared.model.LyricsEntry
import kotlin.test.Test
import kotlin.test.assertEquals

class LyricsRepeatedTimingRegressionTest {
    @Test
    fun repeatedEnhancedLrcDoesNotActivateLaterVersesAtTwentyFourSeconds() {
        val raw =
            "[00:21.000][01:21.000]<00:21.000>Verse A<00:23.000>\n" +
                "[00:24.000][01:24.000]<00:24.000>Verse B<00:26.000>"
        verifyOccurrences(LyricsUtils.parseLyrics(raw))
    }

    @Test
    fun cachedJsonWithReusedWordTimesKeepsEachOccurrenceOnItsOwnClock() {
        val raw = """{"version":2,"lines":[
            {"startMs":21000,"text":"Verse A","words":[{"text":"Verse A","startMs":21000,"endMs":23000}]},
            {"startMs":24000,"text":"Verse B","words":[{"text":"Verse B","startMs":24000,"endMs":26000}]},
            {"startMs":81000,"text":"Verse A","words":[{"text":"Verse A","startMs":21000,"endMs":23000}]},
            {"startMs":84000,"text":"Verse B","words":[{"text":"Verse B","startMs":24000,"endMs":26000}]}
        ]}"""
        verifyOccurrences(LyricsUtils.parseLyrics(raw))
    }

    private fun verifyOccurrences(lines: List<LyricsEntry>) {
        assertEquals(listOf(21_000L, 24_000L, 81_000L, 84_000L), lines.map { it.time })
        assertEquals(listOf(21.0, 24.0, 81.0, 84.0), lines.map { it.words!!.first().startTime })
        val processed = lines.mapIndexed { i, entry -> LyricsListItem.Line(i, entry) }
        val engine = LyricsSyncEngine(buildLyricsTimelineItems(processed, lines), 0, activeByRealTiming = true)
        for ((time, expected) in listOf(21_000L to 0, 24_000L to 1, 81_000L to 2, 84_000L to 3, 24_000L to 1)) {
            assertEquals(listOf(expected), engine.update(time, true, true).activeLineIndices, "position=$time")
        }
    }
}
