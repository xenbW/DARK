package com.metrolist.android.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.db.entities.toPlaylistItem
import com.metrolist.shared.db.historyChanges
import com.metrolist.shared.db.historySong
import com.metrolist.shared.db.mostPlayedHistorySongs
import com.metrolist.shared.db.recentVisibleHistory
import com.metrolist.shared.state.GlobalYouTube
import com.metrolist.shared.ui.screens.PersonalHomeActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import com.metrolist.shared.viewmodels.HomeViewModel as SharedHomeViewModel

class HomeViewModel(
    database: MusicDatabase,
    likedSongsName: String,
) : ViewModel() {
    private val historyActivity =
        combine(database.historyChanges(), GlobalYouTube.innerTube.sessionFlow) { _, _ -> Unit }
            .map {
                PersonalHomeActivity(
                    recent = database.recentVisibleHistory(24).mapNotNull { database.historySong(it.id) },
                    frequent = database.mostPlayedHistorySongs(24).first(),
                )
            }

    val personalActivity =
        combine(historyActivity, database.dao().playlistsByUpdatedDateAsc()) { activity, playlists ->
            activity.copy(playlists = playlists.asReversed().map { it.playlist.toPlaylistItem(it.songCount) })
        }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PersonalHomeActivity(isLoading = true))

    val shared = SharedHomeViewModel(database, viewModelScope, likedSongsName = likedSongsName)
}
