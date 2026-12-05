package com.vegamstories.app.domain.model

/** One reader on the streak leaderboard. [rank] is shared by equal streaks. */
data class LeaderboardEntry(
    val rank: Int,
    val username: String,
    val avatarId: String,
    val streak: Int,
    val best: Int,
    val isMe: Boolean,
)

/** What the leaderboard shows. */
sealed interface Leaderboard {
    data object Loading : Leaderboard

    /** Only profiles are on the leaderboard: make one first. */
    data object NoProfile : Leaderboard

    data object NoInternet : Leaderboard

    /** The top streaks, with this reader's own row too when it's further down. */
    data class Loaded(val entries: List<LeaderboardEntry>) : Leaderboard
}
