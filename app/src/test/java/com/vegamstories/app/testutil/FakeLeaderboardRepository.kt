package com.vegamstories.app.testutil

import com.vegamstories.app.domain.model.Leaderboard
import com.vegamstories.app.domain.model.ReadingStreak
import com.vegamstories.app.domain.repository.LeaderboardRepository

/** Hands back [board], and records the streaks sent. */
class FakeLeaderboardRepository(var board: Leaderboard = Leaderboard.NoProfile) : LeaderboardRepository {
    val sent = mutableListOf<ReadingStreak>()

    override suspend fun load(streak: ReadingStreak): Leaderboard {
        sent += streak
        return board
    }

    override suspend fun sendStreak(streak: ReadingStreak) {
        sent += streak
    }
}
