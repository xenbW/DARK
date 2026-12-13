/*
 * DARK, based on the Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */
package com.metrolist.android.viewmodels

import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.replay.ReplaySummary
import com.metrolist.shared.replay.summarizeReplay
import com.metrolist.shared.settings.BlockedContent
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.screens.StatisticsPeriod
import com.metrolist.shared.ui.statistics.calendarRange
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlin.time.Clock
import kotlin.time.Instant

data class ReplayUiState(
    val period: StatisticsPeriod = StatisticsPeriod.WEEK,
    val summary: ReplaySummary = ReplaySummary(),
    val sinceMs: Long? = null,
    val paused: Boolean = false,
    val loading: Boolean = true,
    val failed: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class ReplayViewModel(
    database: MusicDatabase,
) : ViewModel() {
    private val period = MutableStateFlow(StatisticsPeriod.WEEK)
    private val refresh = MutableStateFlow(0L)
    private val clock =
        flow {
            while (true) {
                emit(Clock.System.now())
                delay(30_000L)
            }
        }
    val state =
        combine(
            period,
            refresh,
            clock,
            BlockedContent.version,
            snapshotFlow {
                Settings.shared.pauseListenHistory
            },
        ) { selected, _, now, _, paused ->
            Triple(selected, now, paused)
        }.flatMapLatest { (selected, now, paused) ->
            val fixedClock =
                object : Clock {
                    override fun now(): Instant = now
                }
            val (since, until) = requireNotNull(selected.calendarRange(clock = fixedClock)).epochRange()
            combine(
                database.replayDao().period(since.floorDiv(60_000L) * 60_000L, until.floorDiv(60_000L) * 60_000L),
                database.replayDao().metadata(),
            ) { rows, metadata ->
                ReplayUiState(
                    selected,
                    summarizeReplay(rows, since, until) { !BlockedContent.isBlocked(it) },
                    metadata?.sinceMs,
                    paused,
                    loading = false,
                )
            }.catch { emit(ReplayUiState(selected, paused = paused, loading = false, failed = true)) }
        }.flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReplayUiState())

    fun select(value: StatisticsPeriod) {
        period.value = value
    }

    fun refresh() {
        refresh.value++
    }
}
