/*
 * DARK, based on the Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */
package com.metrolist.android.playback

import android.os.SystemClock
import androidx.compose.runtime.snapshotFlow
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.model.isPodcast
import com.metrolist.shared.replay.REPLAY_CHECKPOINT_MS
import com.metrolist.shared.replay.ReplayDao
import com.metrolist.shared.replay.ReplayMetadata
import com.metrolist.shared.replay.ReplaySnapshot
import com.metrolist.shared.replay.ReplayTracker
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.utils.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID

internal class AndroidReplayHistory(
    private val player: AndroidPlaybackPlayer,
    private val scope: CoroutineScope,
    private val dao: ReplayDao,
    private val reportingEnabled: StateFlow<Boolean>,
) {
    private val tracker = ReplayTracker { UUID.randomUUID().toString() }
    private val writes = Channel<ReplaySnapshot>(Channel.UNLIMITED)
    private val writerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val writerJob: Job
    private var song: SongItem? = null
    private var playing = false

    init {
        writerJob =
            writerScope.launch {
                val pending = linkedMapOf<String, ReplaySnapshot>()
                for (value in writes) {
                    pending[value.session.id] = value
                    for ((id, snapshot) in pending.toMap()) {
                        try {
                            dao.initialize(ReplayMetadata(sinceMs = snapshot.session.startedAtMs))
                            dao.save(snapshot)
                            pending.remove(id)
                        } catch (error: CancellationException) {
                            throw error
                        } catch (error: Exception) {
                            Logger.w("DarkReplay", "Checkpoint write failed: ${error::class.simpleName}")
                        }
                    }
                }
            }
        writerJob.invokeOnCompletion { writerScope.cancel() }
    }

    fun start() {
        scope.launch {
            observeAndroidScrobbles(player) { current, active, newPlayback ->
                song = current
                playing = active
                sample(newPlayback)
            }
        }
        scope.launch { snapshotFlow { Settings.shared.pauseListenHistory }.collect { sample() } }
        scope.launch { reportingEnabled.collect { sample() } }
        scope.launch {
            while (isActive) {
                delay(REPLAY_CHECKPOINT_MS)
                sample()
            }
        }
    }

    private fun sample(newPlayback: Boolean = false) {
        val queue = player.queueState.value
        val key = queue.entries.getOrNull(queue.currentIndex)?.key
        tracker
            .sample(
                song = song,
                queueKey = key,
                newPlayback = newPlayback,
                playing = playing,
                allowed = key != null && reportingEnabled.value && !Settings.shared.pauseListenHistory && song?.isPodcast != true,
                elapsedMs = SystemClock.elapsedRealtime(),
                wallMs = System.currentTimeMillis(),
            ).forEach { writes.trySend(it) }
    }

    fun close(): Job {
        tracker
            .sample(
                null,
                null,
                true,
                false,
                false,
                SystemClock.elapsedRealtime(),
                System.currentTimeMillis(),
            ).forEach { writes.trySend(it) }
        writes.close()
        return writerJob
    }
}
