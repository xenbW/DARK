package com.metrolist.shared.replay

import com.metrolist.shared.model.AlbumTiny
import com.metrolist.shared.model.ArtistTiny
import com.metrolist.shared.model.SongItem
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class ReplaySummaryTest {
    private val a = ArtistTiny("a", "Artist A")
    private val b = ArtistTiny("b", "Artist B")

    private fun row(
        id: String,
        song: SongItem,
        time: Long,
        qualified: Long? = 30_000L,
    ) = ReplayPeriodSession(
        ReplaySession(id, Json.encodeToString(song), 0, 500_000, qualified, 500_000),
        time,
    )

    @Test
    fun collaborationsCreditEachArtistOnceWithoutInflatingTotalMinutes() {
        val duet = SongItem("duet", "Duet", null, listOf(a, b, a), AlbumTiny("album", "Album"))
        val summary = summarizeReplay(listOf(row("1", duet, 40_000), row("2", duet, 20_000, null)), 0, 100_000)
        assertEquals(60_000L, summary.listenedMs)
        assertEquals(1, summary.validListens)
        assertEquals(60_000L, summary.tracks.single().listenedMs)
        assertEquals(listOf(60_000L, 60_000L), summary.artists.map { it.listenedMs })
        assertEquals(60_000L, summary.albums.single().listenedMs)
    }

    @Test
    fun partialPeriodCountsOnlyItsTimeAndQualificationsWithinItsBounds() {
        val song = SongItem("s", "Song", null, listOf(a), null)
        val summary = summarizeReplay(listOf(row("1", song, 5_000, 59_999), row("2", song, 15_000, 60_000)), 60_000, 119_999)
        assertEquals(20_000L, summary.listenedMs)
        assertEquals(1, summary.validListens)
        assertEquals(0, summary.albums.size)
    }

    @Test
    fun blockedMusicIsExcludedFromAllTotalsAndUnknownAlbumNamesDoNotMergeArtists() {
        val first = SongItem("s1", "One", null, listOf(a), AlbumTiny(null, "Greatest Hits"))
        val second = SongItem("s2", "Two", null, listOf(b), AlbumTiny(null, "Greatest Hits"))
        val rows = listOf(row("1", first, 30_000), row("2", second, 60_000))
        assertEquals(2, summarizeReplay(rows, 0, 100_000).albums.size)
        val filtered = summarizeReplay(rows, 0, 100_000) { it.id != "s2" }
        assertEquals(30_000L, filtered.listenedMs)
        assertEquals(1, filtered.validListens)
        assertEquals("s1", filtered.tracks.single().id)
        assertEquals("a", filtered.artists.single().id)
        assertEquals(1, filtered.albums.size)
    }
}
