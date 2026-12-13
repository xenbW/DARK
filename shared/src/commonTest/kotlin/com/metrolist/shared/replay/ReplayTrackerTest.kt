package com.metrolist.shared.replay

import com.metrolist.shared.model.SongItem
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ReplayTrackerTest {
    private val song = SongItem("music", "Title", null, emptyList(), null)
    private var id = 0

    private fun tracker() = ReplayTracker { "session-${++id}" }

    @Test
    fun openingDoesNotCountAndPartialListeningDoesNotQualify() {
        val tracker = tracker()
        assertTrue(tracker.sample(song, 1, false, false, true, 0, 0).isEmpty())
        assertTrue(tracker.sample(song, 1, false, true, true, 60_000, 60_000).isEmpty())
        val partial = tracker.sample(song, 1, false, false, true, 65_000, 65_000).single()
        assertEquals(5_000L, partial.session.listenedMs)
        assertNull(partial.session.qualifiedAtMs)
        assertTrue(tracker.sample(song, 1, false, false, true, 120_000, 120_000).isEmpty())
    }

    @Test
    fun seeksAndBufferingOnlyCountActualPlayingIntervals() {
        val tracker = tracker()
        tracker.sample(song, 1, false, true, true, 0, 0)
        val forwardSeek = song.copy(playbackPositionMs = 200_000)
        assertEquals(
            5_000L,
            tracker
                .sample(forwardSeek, 1, false, true, true, 5_000, 5_000)
                .single()
                .session.listenedMs,
        )
        val backwardSeek = song.copy(playbackPositionMs = 0)
        assertEquals(
            10_000L,
            tracker
                .sample(backwardSeek, 1, false, false, true, 10_000, 10_000)
                .single()
                .session.listenedMs,
        )
        assertTrue(tracker.sample(song, 1, false, true, true, 90_000, 90_000).isEmpty())
        assertEquals(
            15_000L,
            tracker
                .sample(song, 1, false, false, true, 95_000, 95_000)
                .single()
                .session.listenedMs,
        )
    }

    @Test
    fun musicVideoReplacementRetainsOneSessionAndOriginalCredits() {
        val tracker = tracker()
        tracker.sample(song, 42, false, true, true, 0, 0)
        val music = tracker.sample(song, 42, false, false, true, 15_000, 15_000).single()
        tracker.sample(song.copy(id = "video"), 42, false, true, true, 20_000, 20_000)
        val video = tracker.sample(song.copy(id = "video"), 42, false, true, true, 35_000, 35_000).single()
        assertEquals(music.session.id, video.session.id)
        assertEquals(30_000L, video.session.listenedMs)
        assertEquals(35_000L, video.session.qualifiedAtMs)
        assertEquals("music", Json.decodeFromString<SongItem>(video.session.mediaJson).id)
    }

    @Test
    fun explicitRepeatCreatesNewSessionButSeekingDoesNot() {
        val tracker = tracker()
        tracker.sample(song, 1, false, true, true, 0, 0)
        val first = tracker.sample(song, 1, true, true, true, 30_000, 30_000).single()
        val second = tracker.sample(song, 1, false, true, true, 60_000, 60_000).single()
        assertTrue(first.session.id != second.session.id)
        assertEquals(30_000L, first.session.listenedMs)
        assertEquals(30_000L, second.session.listenedMs)
        assertEquals(30_000L, first.session.qualifiedAtMs)
        assertEquals(60_000L, second.session.qualifiedAtMs)
    }

    @Test
    fun minuteBoundaryAndQualificationHaveIndependentAccurateTimestamps() {
        val tracker = tracker()
        tracker.sample(song, 1, false, true, true, 1_000, 50_000)
        val value = tracker.sample(song, 1, false, false, true, 41_000, 90_000).single()
        assertEquals(mapOf(0L to 10_000L, 60_000L to 30_000L), value.minutes.associate { it.minuteStartMs to it.listenedMs })
        assertEquals(80_000L, value.session.qualifiedAtMs)
        assertEquals(40_000L, value.session.listenedMs)
    }

    @Test
    fun privacyToggleExcludesDisabledTimeAndStartsFreshSession() {
        val tracker = tracker()
        tracker.sample(song, 1, false, true, true, 0, 0)
        val before = tracker.sample(song, 1, false, true, false, 5_000, 5_000).single()
        assertTrue(tracker.sample(song, 1, false, true, false, 100_000, 100_000).isEmpty())
        tracker.sample(song, 1, false, true, true, 120_000, 120_000)
        val after = tracker.sample(song, 1, false, false, true, 125_000, 125_000).single()
        assertTrue(before.session.id != after.session.id)
        assertEquals(5_000L, after.session.listenedMs)
        assertNull(after.session.qualifiedAtMs)
    }

    @Test
    fun mediaSnapshotDoesNotPersistActionTokensOrQueuePlaybackPosition() {
        val tracker = tracker()
        val sensitive = song.copy(libraryAddToken = "secret-add", libraryRemoveToken = "secret-remove", playbackPositionMs = 100_000)
        tracker.sample(sensitive, 1, false, true, true, 0, 0)
        val json =
            tracker
                .sample(sensitive, 1, false, false, true, 1_000, 1_000)
                .single()
                .session.mediaJson
        val saved = Json.decodeFromString<SongItem>(json)
        assertNull(saved.libraryAddToken)
        assertNull(saved.libraryRemoveToken)
        assertNull(saved.playbackPositionMs)
        assertTrue("secret" !in json)
    }

    @Test
    fun wallClockChangesDoNotInventListeningTime() {
        val tracker = tracker()
        tracker.sample(song, 1, false, true, true, 0, 100_000)
        val value = tracker.sample(song, 1, false, false, true, 5_000, 3_700_000).single()
        assertEquals(5_000L, value.session.listenedMs)
        assertEquals(5_000L, value.minutes.sumOf { it.listenedMs })
    }
}
