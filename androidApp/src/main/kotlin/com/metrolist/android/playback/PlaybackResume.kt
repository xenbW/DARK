/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */
package com.metrolist.android.playback

import androidx.media3.common.Player

/** Explicit user Play must recover states in which playWhenReady alone cannot advance. */
internal fun resumePlayback(
    player: Player,
    isLive: Boolean,
    onRestart: () -> Unit,
) {
    if (isLive || player.playbackState == Player.STATE_ENDED) {
        onRestart()
        player.seekToDefaultPosition()
    }
    if (player.playbackState == Player.STATE_IDLE && player.mediaItemCount > 0) player.prepare()
    player.play()
}

internal fun shouldPauseForToggle(
    wantsPlayback: Boolean,
    playbackState: Int,
): Boolean = wantsPlayback && playbackState != Player.STATE_IDLE && playbackState != Player.STATE_ENDED
