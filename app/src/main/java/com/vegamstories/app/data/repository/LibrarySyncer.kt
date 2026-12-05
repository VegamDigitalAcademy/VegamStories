package com.vegamstories.app.data.repository

import com.vegamstories.app.core.logging.AppLogger
import com.vegamstories.app.data.local.dao.LibraryDao
import com.vegamstories.app.data.network.ConnectivityObserver
import com.vegamstories.app.data.remote.datasource.ProfileRemoteDataSource
import com.vegamstories.app.data.settings.DeviceIdProvider
import com.vegamstories.app.data.settings.ProfileStore
import com.vegamstories.app.di.ApplicationScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "LibrarySyncer"

/**
 * Copies the phone's favorites and reading progress to the server, under the profile. Only once
 * there is a profile. Changes are gathered for a few seconds (progress is saved on every page),
 * then the whole list is sent; if that fails, it's sent again when the internet is back.
 */
@OptIn(FlowPreview::class)
@Singleton
class LibrarySyncer @Inject constructor(
    private val libraryDao: LibraryDao,
    private val remote: ProfileRemoteDataSource,
    private val deviceIdProvider: DeviceIdProvider,
    private val profileStore: ProfileStore,
    connectivity: ConnectivityObserver,
    @ApplicationScope private val appScope: CoroutineScope,
) {
    private val log = AppLogger(TAG)
    private val mutex = Mutex()
    private val requests = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    init {
        appScope.launch {
            merge(
                requests.debounce(GATHER_MS),
                connectivity.isOnline.filter { it }.map { },
            ).collect { syncIfChanged() }
        }
    }

    /** Favorites or reads changed: send them soon. */
    fun libraryChanged() {
        appScope.launch {
            profileStore.setLibraryChanged(true)
            requests.tryEmit(Unit)
        }
    }

    /** Sends the whole library now (e.g. right after the profile is made). */
    suspend fun syncNow() {
        profileStore.setLibraryChanged(true)
        syncIfChanged()
    }

    private suspend fun syncIfChanged() = mutex.withLock {
        if (profileStore.current() == null || !profileStore.isLibraryChanged()) return@withLock
        // Cleared first: a change made while sending marks it again, and is sent next time.
        profileStore.setLibraryChanged(false)
        try {
            remote.syncLibrary(deviceIdProvider.get(), libraryDao.getAllFavorites(), libraryDao.getAllProgress())
            log.d("$TAG: Favorites and reads copied to the server")
        } catch (e: CancellationException) {
            profileStore.setLibraryChanged(true)
            throw e
        } catch (e: Exception) {
            profileStore.setLibraryChanged(true)
            log.w("$TAG: Favorites and reads not sent (offline?); will retry when online", e)
        }
    }

    private companion object {
        const val GATHER_MS = 3_000L
    }
}
