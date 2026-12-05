package com.metrolist.shared.ui.screens

import com.metrolist.shared.model.AlbumTiny
import com.metrolist.shared.model.ArtistTiny
import com.metrolist.shared.model.PlaylistItem
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.model.canonicalHomeItemId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PersonalHomeTest {
    private val text = PersonalHomeText("Recent", "Continue", "Playlists", "Frequent", "Discovery")

    private fun song(id: String) = SongItem(id, id, null, emptyList(), null)

    @Test
    fun personalActivityPrecedesDiscoveryAndResumeIsNotDuplicated() {
        val resume = song("resume")
        val recent = song("recent")
        val frequent = song("frequent")
        val playlist = PlaylistItem("PLsaved", "Saved", null)
        val discovery = HomeShelf("external", "Recommended", listOf(recent, playlist, frequent, song("new")), HomeShelfStyle.CAROUSEL)
        val shelves =
            personalHomeShelves(
                PersonalHomeActivity(listOf(resume, recent), listOf(playlist), listOf(frequent)),
                resume,
                listOf(discovery),
                text,
            )
        assertEquals(listOf("dark_recent", "dark_continue", "dark_playlists", "dark_frequent", "external"), shelves.map { it.key })
        assertEquals(listOf(resume), shelves[1].items)
        assertEquals(listOf(song("new")), shelves.last().items)
        val ids = shelves.flatMap { it.items }.map(::canonicalHomeItemId)
        assertEquals(ids.distinct(), ids)
    }

    @Test
    fun emptyHistoryPreservesRecommendationsAndSavedLibrary() {
        val discovery = HomeShelf("external", "Recommended", listOf(song("new")), HomeShelfStyle.CAROUSEL)
        assertEquals(
            listOf(discovery.copy(label = "Discovery")),
            personalHomeShelves(PersonalHomeActivity(), null, listOf(discovery), text),
        )
        assertTrue(personalHomeShelves(PersonalHomeActivity(), null, emptyList(), text).isEmpty())
    }

    @Test
    fun albumAndArtistCardsRequireNavigableMetadata() {
        val song = song("played").copy(album = AlbumTiny("album", "Album"), artists = listOf(ArtistTiny("artist", "Artist", null)))
        val shelves = personalHomeShelves(PersonalHomeActivity(listOf(song), frequent = listOf(song)), null, emptyList(), text)
        assertEquals(listOf("played", "album"), shelves[0].items.map { it.id })
        assertEquals(listOf("artist"), shelves[1].items.map { it.id })
    }

    @Test
    fun incompleteMetadataAndPodcastCreditsDoNotCreateInvalidMusicLinks() {
        val incomplete = song("incomplete").copy(album = AlbumTiny(null, "Album"), artists = listOf(ArtistTiny(null, "Artist")))
        val podcast =
            song("episode").copy(
                podcastId = "podcast",
                album = AlbumTiny("podcast", "Podcast"),
                artists = listOf(ArtistTiny("channel", "Author")),
            )
        val shelves = personalHomeShelves(PersonalHomeActivity(frequent = listOf(incomplete, podcast)), null, emptyList(), text)
        assertEquals(listOf("incomplete", "episode"), shelves.single().items.map { it.id })
    }

    @Test
    fun hiddenFeaturedArtistsCannotReturnThroughDerivedMetadataCards() {
        val track = song("track").copy(artists = listOf(ArtistTiny("visible", "Visible"), ArtistTiny("hidden", "Hidden")))
        val shelves =
            personalHomeShelves(
                PersonalHomeActivity(frequent = listOf(track)),
                null,
                emptyList(),
                text,
                isVisible = { it.id != "hidden" },
            )
        assertEquals(listOf("track", "visible"), shelves.single().items.map { it.id })
    }
}
