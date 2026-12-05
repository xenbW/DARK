package com.metrolist.android.playback

import androidx.media3.common.Player
import org.junit.Assert.assertEquals
import org.junit.Test
import java.lang.reflect.Proxy

class PlaybackResumeTest {
    @Test
    fun explicitPlayRepreparesIdleAtTheRetainedPosition() {
        assertEquals(listOf("prepare", "play"), resume(Player.STATE_IDLE))
    }

    @Test
    fun explicitPlayRewindsEndedButDoesNotSeekPausedOrBufferingMedia() {
        assertEquals(listOf("restart", "seekToDefaultPosition", "play"), resume(Player.STATE_ENDED))
        for (state in listOf(Player.STATE_READY, Player.STATE_BUFFERING)) {
            assertEquals(listOf("play"), resume(state))
        }
    }

    @Test
    fun liveResumeReturnsToLiveEdgeAndEmptyIdleDoesNotPrepare() {
        assertEquals(listOf("restart", "seekToDefaultPosition", "play"), resume(Player.STATE_READY, live = true))
        assertEquals(listOf("play"), resume(Player.STATE_IDLE, count = 0))
    }

    @Test
    fun toggleRecoversTerminalPlaybackIntentButStillCancelsActiveBuffering() {
        for (state in listOf(Player.STATE_IDLE, Player.STATE_ENDED)) {
            assertEquals(false, shouldPauseForToggle(true, state))
        }
        for (state in listOf(Player.STATE_READY, Player.STATE_BUFFERING)) {
            assertEquals(true, shouldPauseForToggle(true, state))
            assertEquals(false, shouldPauseForToggle(false, state))
        }
    }

    private fun resume(
        state: Int,
        live: Boolean = false,
        count: Int = 1,
    ): List<String> {
        val calls = mutableListOf<String>()
        val player =
            Proxy.newProxyInstance(Player::class.java.classLoader, arrayOf(Player::class.java)) { _, method, _ ->
                when (method.name) {
                    "getPlaybackState" -> {
                        state
                    }

                    "getMediaItemCount" -> {
                        count
                    }

                    "prepare", "play", "seekToDefaultPosition" -> {
                        calls += method.name
                        null
                    }

                    else -> {
                        error("Unexpected player call: ${method.name}")
                    }
                }
            } as Player
        resumePlayback(player, live) { calls += "restart" }
        return calls
    }
}
