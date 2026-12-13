/*
 * DARK, based on the Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */
package com.metrolist.android.ui.screens.settings

import android.content.Intent
import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.android.LocalMiniPlayerBottomInset
import com.metrolist.android.playback.LocalPlayerConnection
import com.metrolist.android.viewmodels.ReplayViewModel
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.albums
import com.metrolist.shared.generated.resources.artists
import com.metrolist.shared.generated.resources.back
import com.metrolist.shared.generated.resources.dark_replay_empty
import com.metrolist.shared.generated.resources.dark_replay_legacy
import com.metrolist.shared.generated.resources.dark_replay_minutes
import com.metrolist.shared.generated.resources.dark_replay_month
import com.metrolist.shared.generated.resources.dark_replay_paused
import com.metrolist.shared.generated.resources.dark_replay_policy
import com.metrolist.shared.generated.resources.dark_replay_sessions
import com.metrolist.shared.generated.resources.dark_replay_share
import com.metrolist.shared.generated.resources.dark_replay_since
import com.metrolist.shared.generated.resources.dark_replay_tagline
import com.metrolist.shared.generated.resources.dark_replay_title
import com.metrolist.shared.generated.resources.dark_replay_week
import com.metrolist.shared.generated.resources.dark_replay_year
import com.metrolist.shared.generated.resources.play
import com.metrolist.shared.generated.resources.refresh
import com.metrolist.shared.generated.resources.share
import com.metrolist.shared.generated.resources.songs
import com.metrolist.shared.generated.resources.statistics_load_failed
import com.metrolist.shared.replay.ReplayRank
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.screens.StatisticsPeriod
import org.jetbrains.compose.resources.stringResource
import org.koin.androidx.compose.koinViewModel
import java.text.NumberFormat
import java.util.Date

private val replayPurple = Color(0xFFBE9BFF)
private val replayGray = Color(0xFFB7AFBF)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DarkReplayScreen(
    onNavigateBack: () -> Unit,
    onLegacy: () -> Unit,
    viewModel: ReplayViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val number = remember(locale) { NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = 2 } }
    val player = LocalPlayerConnection.current
    val title = stringResource(Res.string.dark_replay_title)
    val shareLabel = stringResource(Res.string.share)
    val periodText =
        when (state.period) {
            StatisticsPeriod.MONTH -> stringResource(Res.string.dark_replay_month)
            StatisticsPeriod.YEAR -> stringResource(Res.string.dark_replay_year)
            else -> stringResource(Res.string.dark_replay_week)
        }
    val top =
        state.summary.tracks
            .take(3)
            .mapIndexed { index, item -> "${index + 1}. ${item.title}" }
            .joinToString("\n")
    val shareText =
        stringResource(
            Res.string.dark_replay_share,
            periodText,
            number.format(state.summary.listenedMs / 60_000.0),
            state.summary.validListens,
            top,
        )
    val inset = LocalMiniPlayerBottomInset.current
    Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .fillMaxHeight()
                .widthIn(max = 1000.dp)
                .fillMaxWidth()
                .statusBarsPadding(),
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onNavigateBack) { Text(stringResource(Res.string.back), color = replayPurple) }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = viewModel::refresh) { Text(stringResource(Res.string.refresh), color = replayPurple) }
                TextButton(enabled = state.summary.listenedMs > 0 && !state.failed, onClick = {
                    context.startActivity(
                        Intent.createChooser(
                            Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            },
                            shareLabel,
                        ),
                    )
                }) { Text(shareLabel, color = if (state.summary.listenedMs > 0) replayPurple else replayGray) }
            }
            LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = inset + 24.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                item {
                    Text(title, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold, color = Color.White)
                    Text(stringResource(Res.string.dark_replay_tagline), color = replayGray, modifier = Modifier.padding(top = 6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(StatisticsPeriod.WEEK, StatisticsPeriod.MONTH, StatisticsPeriod.YEAR).forEach { period ->
                            val label =
                                when (period) {
                                    StatisticsPeriod.WEEK -> stringResource(Res.string.dark_replay_week)
                                    StatisticsPeriod.MONTH -> stringResource(Res.string.dark_replay_month)
                                    else -> stringResource(Res.string.dark_replay_year)
                                }
                            FilterChip(selected = state.period == period, onClick = { viewModel.select(period) }, label = { Text(label) })
                        }
                    }
                }
                if (state.loading) item { CircularProgressIndicator(color = replayPurple) }
                if (state.failed) item { Text(stringResource(Res.string.statistics_load_failed), color = replayGray) }
                if (!state.loading && !state.failed) {
                    item {
                        Surface(shape = RoundedCornerShape(26.dp), color = Color(0xFF100A19)) {
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.verticalGradient(listOf(Color(0xFF26113D), Color(0xFF100A19))),
                                    ).padding(24.dp),
                            ) {
                                Text(
                                    number.format(state.summary.listenedMs / 60_000.0),
                                    style = MaterialTheme.typography.displayLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(stringResource(Res.string.dark_replay_minutes), color = replayPurple)
                                Spacer(Modifier.height(18.dp))
                                Text(
                                    number.format(state.summary.validListens),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White,
                                )
                                Text(stringResource(Res.string.dark_replay_sessions), color = replayGray)
                            }
                        }
                    }
                    if (state.summary.listenedMs == 0L) item { Text(stringResource(Res.string.dark_replay_empty), color = replayGray) }
                    if (state.paused) item { Text(stringResource(Res.string.dark_replay_paused), color = replayPurple) }
                    if (state.summary.tracks.isNotEmpty()) {
                        item {
                            ReplayRanking(stringResource(Res.string.songs), state.summary.tracks, number) { rank ->
                                rank.song?.let {
                                    player?.playQueue(listOf(it), queueTitle = title)
                                }
                            }
                        }
                    }
                    if (state.summary.artists.isNotEmpty()) {
                        item {
                            ReplayRanking(
                                stringResource(Res.string.artists),
                                state.summary.artists,
                                number,
                            )
                        }
                    }
                    if (state.summary.albums.isNotEmpty()) {
                        item {
                            ReplayRanking(
                                stringResource(Res.string.albums),
                                state.summary.albums,
                                number,
                            )
                        }
                    }
                }
                item {
                    state.sinceMs?.let { since ->
                        val date = DateFormat.getDateFormat(context).format(Date(since))
                        Text(
                            stringResource(Res.string.dark_replay_since, date),
                            color = replayGray,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Text(
                        stringResource(Res.string.dark_replay_policy),
                        color = replayGray,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    TextButton(onClick = onLegacy) { Text(stringResource(Res.string.dark_replay_legacy), color = replayPurple) }
                }
            }
        }
    }
}

@Composable
private fun ReplayRanking(
    title: String,
    items: List<ReplayRank>,
    number: NumberFormat,
    onPlay: ((ReplayRank) -> Unit)? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
        items.take(10).forEachIndexed { index, item ->
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(number.format(index + 1), color = replayPurple, modifier = Modifier.widthIn(min = 20.dp))
                Surface(Modifier.size(48.dp), shape = RoundedCornerShape(12.dp), color = Color(0xFF241C2D)) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(item.title.take(1), color = replayPurple)
                        if (item.thumbnail !=
                            null
                        ) {
                            AsyncImage(url = item.thumbnail, modifier = Modifier.fillMaxSize(), contentDescription = null)
                        }
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(item.title, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    item.subtitle?.let {
                        Text(
                            it,
                            color = replayGray,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Text(
                        stringResource(Res.string.dark_replay_minutes) + ": " + number.format(item.listenedMs / 60_000.0),
                        color = replayGray,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
                if (onPlay != null) TextButton(onClick = { onPlay(item) }) { Text(stringResource(Res.string.play), color = replayPurple) }
            }
        }
    }
}
