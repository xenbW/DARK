/*
 * DARK, based on the Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */
package com.metrolist.shared.replay

import com.metrolist.shared.model.SongItem
import kotlinx.serialization.json.Json

enum class ReplayKind { TRACK, ARTIST, ALBUM }

data class ReplayRank(
    val id: String,
    val title: String,
    val subtitle: String?,
    val thumbnail: String?,
    val listenedMs: Long,
    val kind: ReplayKind,
    val song: SongItem? = null,
)

data class ReplaySummary(
    val listenedMs: Long = 0L,
    val validListens: Int = 0,
    val tracks: List<ReplayRank> = emptyList(),
    val artists: List<ReplayRank> = emptyList(),
    val albums: List<ReplayRank> = emptyList(),
)

fun summarizeReplay(
    rows: List<ReplayPeriodSession>,
    sinceMs: Long,
    untilMs: Long,
    includeSong: (SongItem) -> Boolean = {
        true
    },
): ReplaySummary {
    val tracks = mutableListOf<ReplayRank>()
    val artists = mutableListOf<ReplayRank>()
    val albums = mutableListOf<ReplayRank>()
    val included = rows.filter { includeSong(Json.decodeFromString<SongItem>(it.session.mediaJson)) }
    included.sortedByDescending { it.session.startedAtMs }.forEach { row ->
        val song = Json.decodeFromString<SongItem>(row.session.mediaJson)
        val credits = song.artists.filter { it.name.isNotBlank() }.distinctBy { it.id ?: it.name.trim().lowercase() }
        tracks +=
            ReplayRank(
                song.id,
                song.title,
                credits
                    .joinToString {
                        it.name
                    }.takeIf(String::isNotBlank),
                song.thumbnail,
                row.periodMs,
                ReplayKind.TRACK,
                song,
            )
        credits.forEach { artist ->
            artists +=
                ReplayRank(
                    artist.id ?: artist.name.trim().lowercase(),
                    artist.name,
                    null,
                    artist.thumbnail,
                    row.periodMs,
                    ReplayKind.ARTIST,
                )
        }
        song.album?.takeIf { it.name.isNotBlank() }?.let { album ->
            val creditKey = credits.map { it.id ?: it.name.trim().lowercase() }.sorted().joinToString("\u0000")
            albums +=
                ReplayRank(
                    album.id ?: "${album.name.trim().lowercase()}\u0000$creditKey",
                    album.name,
                    credits
                        .joinToString {
                            it.name
                        }.takeIf(String::isNotBlank),
                    song.thumbnail,
                    row.periodMs,
                    ReplayKind.ALBUM,
                )
        }
    }

    fun rank(items: List<ReplayRank>) =
        items
            .groupBy { it.id }
            .values
            .map { it.first().copy(listenedMs = it.sumOf { row -> row.listenedMs }) }
            .sortedWith(compareByDescending<ReplayRank> { it.listenedMs }.thenBy { it.title.lowercase() }.thenBy { it.id })
    return ReplaySummary(
        included.sumOf { it.periodMs },
        included.count {
            it.session.qualifiedAtMs?.let { time -> time in sinceMs..untilMs } ==
                true
        },
        rank(tracks),
        rank(artists),
        rank(albums),
    )
}
