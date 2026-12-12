/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */
package com.metrolist.shared.viewmodels

import com.metrolist.shared.api.musicvideo.CounterpartPositionMap
import com.metrolist.shared.model.LyricsEntry
import kotlin.math.roundToLong

internal fun canSynchronizeLyrics(
    isVideoContext: Boolean,
    sourceVideoId: String?,
    activeVideoId: String?,
    adaptedVideoId: String?,
    usesAdaptedTimeline: Boolean,
    sourceIsNativeVideo: Boolean,
    isExplicitSource: Boolean,
): Boolean {
    if (!isVideoContext) return !usesAdaptedTimeline
    if (activeVideoId == null) return false
    if (usesAdaptedTimeline) return adaptedVideoId == activeVideoId
    return sourceVideoId == activeVideoId && (!sourceIsNativeVideo || isExplicitSource)
}

internal fun List<LyricsEntry>.withoutPlaybackTiming(): List<LyricsEntry> =
    map { it.copy(time = 0L, endTime = null, words = null, romanizedWords = null) }

/** A partial map must not clamp unmapped verses onto the next segment or the final frame. */
internal fun CounterpartPositionMap.coversLyrics(lyrics: List<LyricsEntry>): Boolean {
    if (segments.isEmpty() || segments.any { it.durationMs <= 0L || it.sourceStartMs < 0L || it.targetStartMs < 0L }) return false
    if (segments.zipWithNext().any { (a, b) ->
            a.sourceStartMs + a.durationMs > b.sourceStartMs ||
                a.targetStartMs + a.durationMs > b.targetStartMs
        }
    ) {
        return false
    }

    fun covered(time: Long) = segments.any { time >= it.sourceStartMs && time - it.sourceStartMs <= it.durationMs }
    return lyrics.all { entry ->
        covered(entry.time) && (entry.endTime?.let(::covered) != false) &&
            (entry.words.orEmpty() + entry.romanizedWords.orEmpty()).all {
                covered((it.startTime * 1000).roundToLong()) && covered((it.endTime * 1000).roundToLong())
            }
    }
}
