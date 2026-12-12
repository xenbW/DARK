package com.metrolist.shared.viewmodels

import com.metrolist.shared.api.musicvideo.CounterpartPositionMap
import com.metrolist.shared.api.musicvideo.CounterpartSegment
import com.metrolist.shared.model.LyricsEntry
import com.metrolist.shared.model.WordTimestamp
import com.metrolist.shared.repository.isVideoLyricsProvider
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LyricsPlaybackTimingTest {
    private fun valid(
        video: Boolean = true,
        active: String? = "video",
        adapted: String? = null,
        retimed: Boolean = false,
        native: Boolean = false,
        explicit: Boolean = false,
    ) = canSynchronizeLyrics(video, if (native) "video" else "music", active, adapted, retimed, native, explicit)

    @Test
    fun aProtectedOrChosenGenericProviderIsNotEvidenceOfVideoTiming() {
        assertFalse(isVideoLyricsProvider("LyricsPlus"))
        assertFalse(isVideoLyricsProvider("LRCLIB"))
        assertTrue(isVideoLyricsProvider("SimpMusic"))
        assertTrue(isVideoLyricsProvider("YouTube Subtitle"))
        assertTrue(isVideoLyricsProvider("YouTube subtitles"))
    }

    @Test
    fun musicTimingsCannotBeUsedOnAnUnknownOrDifferentVideo() {
        assertTrue(valid(video = false))
        assertFalse(valid(active = null))
        assertFalse(valid())
        assertTrue(valid(active = "music"))
        assertFalse(valid(native = true))
        assertTrue(valid(native = true, explicit = true))
    }

    @Test
    fun adaptedTimingsBelongToOneRecordingAndCannotFlashOnMusicReturn() {
        assertTrue(valid(retimed = true, adapted = "video"))
        assertFalse(valid(retimed = true, adapted = "older-video"))
        assertFalse(valid(retimed = true, adapted = null))
        assertFalse(valid(video = false, retimed = true, adapted = "video"))
    }

    @Test
    fun textOnlyPresentationDoesNotMutateSavedWordsOrTranslations() {
        val words = listOf(WordTimestamp("Repeated", 21.0, 22.0))
        val source =
            listOf(LyricsEntry(21_000, "Repeated", words, endTime = 22_000, translatedText = "Translation", romanizedWords = words))
        val plain = source.withoutPlaybackTiming().single()
        assertEquals(0L, plain.time)
        assertEquals(null, plain.words)
        assertEquals(null, plain.romanizedWords)
        assertEquals(null, plain.endTime)
        assertEquals("Translation", plain.translatedText)
        assertEquals(words, source.single().words)
        assertEquals(21_000L, source.single().time)
    }

    @Test
    fun emptyPartialUnorderedAndGappedMapsCannotCertifyVocalTimings() {
        val line = listOf(LyricsEntry(1_000, "Line", endTime = 3_000, words = listOf(WordTimestamp("Line", 1.0, 3.0))))
        assertFalse(CounterpartPositionMap(emptyList()).coversLyrics(line))
        assertFalse(CounterpartPositionMap(listOf(CounterpartSegment(0, 5_000, 2_000))).coversLyrics(line))
        assertFalse(CounterpartPositionMap(listOf(CounterpartSegment(2_000, 5_000, 2_000))).coversLyrics(line))
        assertFalse(CounterpartPositionMap(listOf(CounterpartSegment(0, 5_000, 0))).coversLyrics(line))
        assertTrue(CounterpartPositionMap(listOf(CounterpartSegment(0, 5_000, 3_000))).coversLyrics(line))
        val gap = CounterpartPositionMap(listOf(CounterpartSegment(0, 5_000, 500), CounterpartSegment(2_000, 7_000, 2_000)))
        assertFalse(gap.coversLyrics(line))
        assertFalse(CounterpartPositionMap(gap.segments.reversed()).coversLyrics(line))
    }
}
