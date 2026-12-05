package com.vegamstories.app.data.repository

import com.vegamstories.app.core.logging.AppLogger
import com.vegamstories.app.data.local.dao.LibraryDao
import com.vegamstories.app.data.remote.datasource.ProfileRemoteDataSource
import com.vegamstories.app.data.remote.datasource.UsernameNotAllowedException
import com.vegamstories.app.data.remote.datasource.UsernameTakenException
import com.vegamstories.app.data.settings.DeviceIdProvider
import com.vegamstories.app.data.settings.ProfileStore
import com.vegamstories.app.domain.model.Profile
import com.vegamstories.app.domain.model.ProfileStats
import com.vegamstories.app.domain.repository.ProfileRepository
import com.vegamstories.app.domain.repository.SaveProfileResult
import com.vegamstories.app.domain.repository.UsernameCheck
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "ProfileRepositoryImpl"

@Singleton
class ProfileRepositoryImpl @Inject constructor(
    private val remote: ProfileRemoteDataSource,
    private val store: ProfileStore,
    private val deviceIdProvider: DeviceIdProvider,
    private val libraryDao: LibraryDao,
    private val librarySyncer: LibrarySyncer,
) : ProfileRepository {

    private val log = AppLogger(TAG)

    override val profile: Flow<Profile?> = store.profile

    override suspend fun currentProfile(): Profile? = store.current()

    override fun observeStats(): Flow<ProfileStats> =
        combine(libraryDao.observeFavoriteCount(), libraryDao.observeCompletedCount()) { favorites, read ->
            ProfileStats(favorites = favorites, storiesRead = read)
        }

    override suspend fun checkUsername(username: String): UsernameCheck = try {
        if (remote.isAvailable(username, deviceIdProvider.get())) UsernameCheck.AVAILABLE else UsernameCheck.TAKEN
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        log.w("$TAG: Couldn't check \"$username\" (offline?)", e)
        UsernameCheck.NO_INTERNET
    }

    override suspend fun saveProfile(username: String, avatarId: String): SaveProfileResult = try {
        val saved = remote.save(deviceIdProvider.get(), username, avatarId)
        val first = store.current() == null
        store.save(saved)
        log.i("$TAG: Profile ${if (first) "made" else "changed"}", data = saved)
        // A new profile gets a copy of everything read and starred so far.
        if (first) librarySyncer.syncNow()
        SaveProfileResult.SAVED
    } catch (e: CancellationException) {
        throw e
    } catch (e: UsernameTakenException) {
        SaveProfileResult.TAKEN
    } catch (e: UsernameNotAllowedException) {
        SaveProfileResult.NOT_ALLOWED
    } catch (e: Exception) {
        log.w("$TAG: Profile not saved (offline?)", e)
        SaveProfileResult.NO_INTERNET
    }

    override suspend fun deleteProfile(): Boolean = try {
        remote.delete(deviceIdProvider.get())
        store.clear()
        log.i("$TAG: Profile deleted")
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        log.w("$TAG: Profile not deleted (offline?)", e)
        false
    }

    override suspend fun otherStoriesStarted(storyId: String): Int = libraryDao.countOtherStoriesStarted(storyId)
}
