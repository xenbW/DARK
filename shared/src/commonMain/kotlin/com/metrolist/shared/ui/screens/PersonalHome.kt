/*
 * DARK, based on the Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */
package com.metrolist.shared.ui.screens

import com.metrolist.shared.db.entities.withoutHistoryArtistPlaceholder
import com.metrolist.shared.model.AlbumItem
import com.metrolist.shared.model.ArtistItem
import com.metrolist.shared.model.PlaylistItem
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.model.YTItem
import com.metrolist.shared.model.canonicalHomeItemId
import com.metrolist.shared.model.isPodcast

data class PersonalHomeActivity(
    val recent: List<SongItem> = emptyList(),
    val playlists: List<PlaylistItem> = emptyList(),
    val frequent: List<SongItem> = emptyList(),
    val isLoading: Boolean = false,
)

data class PersonalHomeText(
    val recent: String,
    val continueListening: String,
    val playlists: String,
    val frequent: String,
    val discovery: String,
)

/** Android opts in; other platform home policies remain unchanged. */
fun personalHomeShelves(
    activity: PersonalHomeActivity,
    currentSong: SongItem?,
    discovery: List<HomeShelf>,
    text: PersonalHomeText,
    isVisible: (YTItem) -> Boolean = { true },
): List<HomeShelf> {
    val seen = mutableSetOf<String>()
    // The resumable item has its own action and should not also restart through a recent card.
    currentSong?.takeIf(isVisible)?.let { seen.add(canonicalHomeItemId(it)) }

    fun unique(
        items: List<YTItem>,
        limit: Int = 24,
    ) = items
        .filter(isVisible)
        .distinctBy(::canonicalHomeItemId)
        .filterNot {
            canonicalHomeItemId(it) in seen
        }.take(limit)
        .onEach { seen.add(canonicalHomeItemId(it)) }

    fun listeningItems(
        songs: List<SongItem>,
        includeArtists: Boolean,
    ): List<YTItem> =
        buildList {
            for (song in songs) {
                add(song)
                if (!song.isPodcast) {
                    song.album?.takeIf { it.name.isNotBlank() }?.let { album ->
                        album.id?.takeIf(String::isNotBlank)?.let { add(AlbumItem(it, album.name, song.thumbnail, song.artists)) }
                    }
                }
                if (includeArtists && !song.isPodcast) {
                    song.artists.filter { it.name.isNotBlank() }.forEach { artist ->
                        artist.id.withoutHistoryArtistPlaceholder()?.let { add(ArtistItem(it, artist.name, artist.thumbnail)) }
                    }
                }
            }
        }
    return buildList {
        fun addPersonal(
            key: String,
            title: String,
            items: List<YTItem>,
        ) {
            if (items.isNotEmpty()) add(HomeShelf(key, title, items, HomeShelfStyle.CAROUSEL, isPersonal = true))
        }
        addPersonal("dark_recent", text.recent, unique(listeningItems(activity.recent, includeArtists = false)))
        addPersonal("dark_continue", text.continueListening, listOfNotNull(currentSong?.takeIf(isVisible)))
        addPersonal("dark_playlists", text.playlists, unique(activity.playlists))
        addPersonal("dark_frequent", text.frequent, unique(listeningItems(activity.frequent, includeArtists = true)))
        var firstDiscovery = true
        for (shelf in discovery) {
            val items = unique(shelf.items, shelf.items.size)
            if (items.isEmpty()) continue
            add(shelf.copy(items = items, label = if (firstDiscovery) text.discovery else shelf.label))
            firstDiscovery = false
        }
    }
}
