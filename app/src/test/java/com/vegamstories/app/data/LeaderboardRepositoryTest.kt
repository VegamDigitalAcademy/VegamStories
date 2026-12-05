package com.vegamstories.app.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.vegamstories.app.data.remote.api.LeaderboardEntryDto
import com.vegamstories.app.data.remote.datasource.LeaderboardRemoteDataSource
import com.vegamstories.app.data.repository.LeaderboardRepositoryImpl
import com.vegamstories.app.data.settings.DeviceIdProvider
import com.vegamstories.app.domain.model.Leaderboard
import com.vegamstories.app.domain.model.LeaderboardEntry
import com.vegamstories.app.domain.model.Profile
import com.vegamstories.app.domain.model.ProfileStats
import com.vegamstories.app.domain.model.ReadingStreak
import com.vegamstories.app.domain.repository.ProfileRepository
import com.vegamstories.app.domain.repository.SaveProfileResult
import com.vegamstories.app.domain.repository.UsernameCheck
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

/** The streak leaderboard: who takes part, what's sent, and being offline. */
class LeaderboardRepositoryTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @After
    fun tearDown() = scope.cancel()

    private val remote = object : LeaderboardRemoteDataSource {
        var offline = false
        val saved = mutableListOf<Triple<Int, Int, Long?>>()
        var rows = listOf(LeaderboardEntryDto(1, "ajay_reads", "fox", 4, 6, me = true))

        override suspend fun saveStreak(deviceId: String, current: Int, best: Int, lastReadDay: Long?) {
            if (offline) throw IOException("offline")
            saved += Triple(current, best, lastReadDay)
        }

        override suspend fun leaderboard(deviceId: String, limit: Int): List<LeaderboardEntryDto> {
            if (offline) throw IOException("offline")
            return rows
        }
    }

    private val profile = MutableStateFlow<Profile?>(Profile("ajay_reads", "fox"))

    private val profiles = object : ProfileRepository {
        override val profile = this@LeaderboardRepositoryTest.profile
        override suspend fun currentProfile() = profile.value
        override fun observeStats() = flowOf(ProfileStats(0, 0))
        override suspend fun checkUsername(username: String) = UsernameCheck.AVAILABLE
        override suspend fun saveProfile(username: String, avatarId: String) = SaveProfileResult.SAVED
        override suspend fun deleteProfile() = true
        override suspend fun otherStoriesStarted(storyId: String) = 0
    }

    private val repository by lazy {
        val dataStore = PreferenceDataStoreFactory.create(scope = scope) { File(folder.root, "settings.preferences_pb") }
        LeaderboardRepositoryImpl(remote, profiles, DeviceIdProvider(dataStore))
    }

    private val streak = ReadingStreak(current = 4, best = 6, readToday = true, lastReadDay = 20_000L)

    @Test
    fun `without a profile nothing is sent, and the leaderboard asks for one`() = runTest {
        profile.value = null

        assertEquals(Leaderboard.NoProfile, repository.load(streak))
        repository.sendStreak(streak)
        assertEquals(emptyList<Any>(), remote.saved)
    }

    @Test
    fun `the streak is sent before the leaderboard loads`() = runTest {
        val board = repository.load(streak)

        assertEquals(listOf(Triple(4, 6, 20_000L)), remote.saved)
        assertEquals(Leaderboard.Loaded(listOf(LeaderboardEntry(1, "ajay_reads", "fox", 4, 6, isMe = true))), board)
    }

    @Test
    fun `the same streak isn't sent twice`() = runTest {
        repository.sendStreak(streak)
        repository.sendStreak(streak)
        repository.sendStreak(streak.copy(current = 5, best = 6))

        assertEquals(2, remote.saved.size)
    }

    @Test
    fun `offline, the leaderboard says so and sending quietly waits for next time`() = runTest {
        remote.offline = true

        assertEquals(Leaderboard.NoInternet, repository.load(streak))
        repository.sendStreak(streak)

        remote.offline = false
        repository.sendStreak(streak)
        assertEquals(1, remote.saved.size)
    }
}
