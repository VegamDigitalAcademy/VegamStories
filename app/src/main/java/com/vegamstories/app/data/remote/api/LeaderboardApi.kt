package com.vegamstories.app.data.remote.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.POST

/** The streak functions in supabase/migrations/009_streak_leaderboard.sql. */
interface LeaderboardApi {
    @POST("rpc/save_streak")
    suspend fun saveStreak(@Body body: SaveStreakRequest)

    @POST("rpc/streak_leaderboard")
    suspend fun leaderboard(@Body body: LeaderboardRequest): List<LeaderboardEntryDto>
}

@Serializable
data class SaveStreakRequest(
    @SerialName("p_device_id") val deviceId: String,
    @SerialName("p_current") val current: Int,
    @SerialName("p_best") val best: Int,
    /** Days since 1 Jan 1970, the phone's date. */
    @SerialName("p_last_read_day") val lastReadDay: Long?,
)

@Serializable
data class LeaderboardRequest(
    @SerialName("p_device_id") val deviceId: String,
    @SerialName("p_limit") val limit: Int,
)

@Serializable
data class LeaderboardEntryDto(
    @SerialName("rank") val rank: Int,
    @SerialName("username") val username: String,
    @SerialName("avatar") val avatar: String,
    @SerialName("streak") val streak: Int,
    @SerialName("best") val best: Int,
    @SerialName("me") val me: Boolean,
)
