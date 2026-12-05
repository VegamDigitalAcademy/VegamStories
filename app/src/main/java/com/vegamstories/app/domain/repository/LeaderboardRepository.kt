package com.vegamstories.app.domain.repository

import com.vegamstories.app.domain.model.Leaderboard
import com.vegamstories.app.domain.model.ReadingStreak

/** The streak leaderboard on the server (supabase/migrations/009_streak_leaderboard.sql). */
interface LeaderboardRepository {
    /** Sends this reader's [streak], then fetches the leaderboard. Never throws. */
    suspend fun load(streak: ReadingStreak): Leaderboard

    /** Sends this reader's [streak], when there's a profile. Quietly does nothing offline. */
    suspend fun sendStreak(streak: ReadingStreak)
}
