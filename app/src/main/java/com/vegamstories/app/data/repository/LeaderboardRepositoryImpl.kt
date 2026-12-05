package com.vegamstories.app.data.repository

import com.vegamstories.app.core.logging.AppLogger
import com.vegamstories.app.data.remote.datasource.LeaderboardRemoteDataSource
import com.vegamstories.app.data.settings.DeviceIdProvider
import com.vegamstories.app.domain.model.Leaderboard
import com.vegamstories.app.domain.model.LeaderboardEntry
import com.vegamstories.app.domain.model.ReadingStreak
import com.vegamstories.app.domain.repository.LeaderboardRepository
import com.vegamstories.app.domain.repository.ProfileRepository
import kotlinx.coroutines.CancellationException
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "LeaderboardRepository"

/**
 * The streak leaderboard: only readers with a profile take part. The phone's streak is sent
 * first, so the reader's own row is always up to date.
 */
@Singleton
class LeaderboardRepositoryImpl @Inject constructor(
    private val remote: LeaderboardRemoteDataSource,
    private val profiles: ProfileRepository,
    private val deviceId: DeviceIdProvider,
) : LeaderboardRepository {

    private val log = AppLogger(TAG)

    /** The streak last sent, so the same one isn't sent again and again. */
    private var sent: Triple<Int, Int, Long?>? = null

    override suspend fun load(streak: ReadingStreak): Leaderboard {
        if (profiles.currentProfile() == null) return Leaderboard.NoProfile
        return try {
            val device = deviceId.get()
            send(device, streak)
            val rows = remote.leaderboard(device, LIMIT)
            log.i("$TAG: Leaderboard: ${rows.size} reader(s)" + (rows.firstOrNull { it.me }?.let { ", me at ${it.rank}" } ?: ""))
            Leaderboard.Loaded(rows.map { LeaderboardEntry(it.rank, it.username, it.avatar, it.streak, it.best, it.me) })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.w("$TAG: Leaderboard couldn't load", e)
            Leaderboard.NoInternet
        }
    }

    override suspend fun sendStreak(streak: ReadingStreak) {
        if (profiles.currentProfile() == null) return
        try {
            send(deviceId.get(), streak)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.w("$TAG: Streak not sent (will be next time)", e)
        }
    }

    private suspend fun send(device: String, streak: ReadingStreak) {
        val key = Triple(streak.current, streak.best, streak.lastReadDay)
        if (key == sent) return
        remote.saveStreak(device, streak.current, streak.best, streak.lastReadDay)
        sent = key
        log.i("$TAG: Streak sent: ${streak.current} (best ${streak.best})")
    }

    private companion object {
        const val LIMIT = 50
    }
}
