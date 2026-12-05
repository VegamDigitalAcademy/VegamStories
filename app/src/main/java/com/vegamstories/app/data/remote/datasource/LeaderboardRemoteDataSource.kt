package com.vegamstories.app.data.remote.datasource

import com.vegamstories.app.core.logging.AppLogger
import com.vegamstories.app.data.remote.api.LeaderboardApi
import com.vegamstories.app.data.remote.api.LeaderboardEntryDto
import com.vegamstories.app.data.remote.api.LeaderboardRequest
import com.vegamstories.app.data.remote.api.SaveStreakRequest
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The server's streaks. Like the other data sources, a real one ([NetworkLeaderboardRemoteDataSource])
 * and a sample one ([FakeLeaderboardRemoteDataSource]) for builds without Supabase keys.
 * Network failures are thrown as they are.
 */
interface LeaderboardRemoteDataSource {
    suspend fun saveStreak(deviceId: String, current: Int, best: Int, lastReadDay: Long?)

    suspend fun leaderboard(deviceId: String, limit: Int): List<LeaderboardEntryDto>
}

class NetworkLeaderboardRemoteDataSource @Inject constructor(
    private val api: LeaderboardApi,
) : LeaderboardRemoteDataSource {
    override suspend fun saveStreak(deviceId: String, current: Int, best: Int, lastReadDay: Long?) =
        api.saveStreak(SaveStreakRequest(deviceId, current, best, lastReadDay))

    override suspend fun leaderboard(deviceId: String, limit: Int): List<LeaderboardEntryDto> =
        api.leaderboard(LeaderboardRequest(deviceId, limit))
}

/** A few made-up readers, with this device slotted in by its streak. */
@Singleton
class FakeLeaderboardRemoteDataSource @Inject constructor() : LeaderboardRemoteDataSource {

    private val mutex = Mutex()
    private val log = AppLogger("FakeLeaderboardRemoteDataSource")
    private var mine: Pair<Int, Int>? = null

    private val others = listOf(
        Triple("story_lover", "peacock", 21 to 30),
        Triple("ravi_reads", "tiger", 12 to 12),
        Triple("chinni", "owl", 7 to 15),
        Triple("reader", "fox", 3 to 9),
    )

    override suspend fun saveStreak(deviceId: String, current: Int, best: Int, lastReadDay: Long?) {
        delay(NETWORK_DELAY_MS)
        mutex.withLock { mine = current to best }
        log.d("Sample server: streak saved: $current (best $best)")
    }

    override suspend fun leaderboard(deviceId: String, limit: Int): List<LeaderboardEntryDto> {
        delay(NETWORK_DELAY_MS)
        val me = mutex.withLock { mine }
        val rows = others.map { (name, avatar, streak) -> Row(name, avatar, streak.first, streak.second, false) } +
            listOfNotNull(me?.let { Row("you", "fox", it.first, it.second, true) })
        val sorted = rows.filter { it.streak > 0 }.sortedWith(compareByDescending<Row> { it.streak }.thenByDescending { it.best })
        return sorted.map { row ->
            val rank = sorted.indexOfFirst { it.streak == row.streak && it.best == row.best } + 1
            LeaderboardEntryDto(rank, row.name, row.avatar, row.streak, row.best, row.me)
        }
    }

    private data class Row(val name: String, val avatar: String, val streak: Int, val best: Int, val me: Boolean)

    private companion object {
        const val NETWORK_DELAY_MS = 400L
    }
}
