package com.vegamstories.app.presentation.streak

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vegamstories.app.domain.model.Leaderboard
import com.vegamstories.app.domain.model.ReadingStreak
import com.vegamstories.app.domain.repository.LeaderboardRepository
import com.vegamstories.app.domain.repository.StreakRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class StreakViewModel @Inject constructor(
    private val repository: StreakRepository,
    private val leaderboards: LeaderboardRepository,
) : ViewModel() {

    /** Re-read each time it's shown again, so a new day (midnight) shows on coming back. */
    val streak: StateFlow<ReadingStreak> = repository.streak
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(0), ReadingStreak())

    val milestone: StateFlow<Int?> = repository.milestoneToCelebrate
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(0), null)

    private val _leaderboard = MutableStateFlow<Leaderboard>(Leaderboard.Loading)
    val leaderboard: StateFlow<Leaderboard> = _leaderboard.asStateFlow()

    init {
        // Keeps this reader's row on the leaderboard current: sent when it changes (and once on
        // first showing), only with a profile; nothing happens offline.
        viewModelScope.launch {
            repository.streak.collect { leaderboards.sendStreak(it) }
        }
    }

    /** Fetches the leaderboard (again). */
    fun loadLeaderboard() {
        _leaderboard.value = Leaderboard.Loading
        viewModelScope.launch {
            _leaderboard.value = leaderboards.load(repository.streak.first())
        }
    }

    fun onMilestoneCelebrated(milestone: Int) {
        viewModelScope.launch { repository.onMilestoneCelebrated(milestone) }
    }
}
