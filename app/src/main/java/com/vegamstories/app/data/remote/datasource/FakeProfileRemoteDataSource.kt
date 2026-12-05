package com.vegamstories.app.data.remote.datasource

import com.vegamstories.app.core.logging.AppLogger
import com.vegamstories.app.data.local.entity.FavoriteEntity
import com.vegamstories.app.data.local.entity.ReadingProgressEntity
import com.vegamstories.app.domain.model.Profile
import com.vegamstories.app.domain.model.UsernameRules
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "FakeProfileRemoteDataSource"

/** Pretends to be the server's profiles, in memory. A few names are already taken, to try that out. */
@Singleton
class FakeProfileRemoteDataSource @Inject constructor() : ProfileRemoteDataSource {

    private val mutex = Mutex()
    /** lower(username) → device id; "" for the made-up users. */
    private val owners = mutableMapOf("ajay" to "", "reader" to "", "story_lover" to "")

    private val log = AppLogger(TAG)

    override suspend fun isAvailable(username: String, deviceId: String): Boolean {
        delay(NETWORK_DELAY_MS)
        return mutex.withLock { isFreeLocked(username, deviceId) }
    }

    override suspend fun save(deviceId: String, username: String, avatarId: String): Profile {
        delay(NETWORK_DELAY_MS)
        mutex.withLock {
            if (UsernameRules.problem(username) != null) throw UsernameNotAllowedException()
            if (!isFreeLocked(username, deviceId)) throw UsernameTakenException()
            owners.values.removeAll { it == deviceId }
            owners[username.lowercase()] = deviceId
        }
        log.d("$TAG: Sample server: profile saved", data = mapOf("username" to username, "avatar" to avatarId))
        return Profile(username, avatarId)
    }

    override suspend fun delete(deviceId: String) {
        delay(NETWORK_DELAY_MS)
        mutex.withLock { owners.values.removeAll { it == deviceId } }
    }

    override suspend fun syncLibrary(deviceId: String, favorites: List<FavoriteEntity>, reads: List<ReadingProgressEntity>) {
        delay(NETWORK_DELAY_MS)
        log.d("$TAG: Sample server: library synced: ${favorites.size} favorite(s), ${reads.size} read(s)")
    }

    private fun isFreeLocked(username: String, deviceId: String): Boolean =
        UsernameRules.problem(username) == null && owners[username.lowercase()].let { it == null || it == deviceId }

    private companion object {
        const val NETWORK_DELAY_MS = 400L
    }
}
