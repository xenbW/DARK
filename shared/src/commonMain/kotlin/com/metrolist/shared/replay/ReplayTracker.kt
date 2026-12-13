/*
 * DARK, based on the Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */
package com.metrolist.shared.replay

import com.metrolist.shared.model.SongItem
import kotlinx.serialization.json.Json

const val REPLAY_VALID_LISTEN_MS = 30_000L
const val REPLAY_CHECKPOINT_MS = 5_000L

/** Measures wall listening time, never media position, so seeks and speed changes cannot add time. */
class ReplayTracker(
    private val newId: () -> String,
) {
    private var session: ReplaySession? = null
    private var occurrence: Long? = null
    private val minutes = linkedMapOf<Long, Long>()
    private var previousElapsed: Long? = null
    private var recording = false

    fun sample(
        song: SongItem?,
        queueKey: Long?,
        newPlayback: Boolean,
        playing: Boolean,
        allowed: Boolean,
        elapsedMs: Long,
        wallMs: Long,
    ): List<ReplaySnapshot> {
        val writes = mutableListOf<ReplaySnapshot>()
        var active = session
        val delta = previousElapsed?.let { (elapsedMs - it).coerceAtLeast(0L) } ?: 0L
        if (recording && active != null && delta > 0L) {
            var cursor = wallMs - delta
            while (cursor < wallMs) {
                val minute = cursor.floorDiv(60_000L) * 60_000L
                val end = minOf(wallMs, minute + 60_000L)
                minutes[minute] = (minutes[minute] ?: 0L) + end - cursor
                cursor = end
            }
            val before = active
            val qualified =
                before.qualifiedAtMs ?: (wallMs - delta + REPLAY_VALID_LISTEN_MS - before.listenedMs)
                    .takeIf { before.listenedMs + delta >= REPLAY_VALID_LISTEN_MS }
            active = before.copy(listenedMs = before.listenedMs + delta, qualifiedAtMs = qualified, updatedAtMs = wallMs)
            session = active
            writes += snapshot(active)
        }
        if (newPlayback || queueKey != occurrence || !allowed || song == null) {
            session = null
            minutes.clear()
        }
        // A recording replacement keeps the queue key. Keep the original music credits for that occurrence.
        if (session == null && song != null && playing && allowed) {
            val media =
                SongItem(
                    id = song.id,
                    title = song.title,
                    thumbnail = song.thumbnail,
                    artists = song.artists,
                    album = song.album,
                    duration = song.duration,
                    isExplicit = song.isExplicit,
                    musicVideoType = song.musicVideoType,
                    isLocal = song.isLocal,
                    genre = song.genre,
                )
            session = ReplaySession(newId(), Json.encodeToString(media), wallMs, 0L, null, wallMs)
        }
        occurrence = queueKey
        previousElapsed = elapsedMs
        recording = playing && allowed && song != null && session != null
        return writes
    }

    private fun snapshot(value: ReplaySession) = ReplaySnapshot(value, minutes.map { ReplayMinute(value.id, it.key, it.value) })
}
