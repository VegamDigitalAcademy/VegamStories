package com.vegamstories.app.data.remote.datasource

import com.vegamstories.app.core.logging.AppLogger
import com.vegamstories.app.data.local.entity.FavoriteEntity
import com.vegamstories.app.data.local.entity.ReadingProgressEntity
import com.vegamstories.app.data.remote.api.StoryApi
import com.vegamstories.app.data.remote.dto.DeleteProfileRequest
import com.vegamstories.app.data.remote.dto.FavoriteSyncDto
import com.vegamstories.app.data.remote.dto.ReadSyncDto
import com.vegamstories.app.data.remote.dto.SaveProfileRequest
import com.vegamstories.app.data.remote.dto.SyncProfileLibraryRequest
import com.vegamstories.app.data.remote.dto.UsernameAvailableRequest
import com.vegamstories.app.domain.model.Profile
import retrofit2.HttpException
import javax.inject.Inject

private const val TAG = "NetworkProfileRemoteDataSource"

/** Calls the profile functions in supabase/migrations/008_profiles.sql. */
class NetworkProfileRemoteDataSource @Inject constructor(
    private val api: StoryApi,
) : ProfileRemoteDataSource {

    private val log = AppLogger(TAG)

    override suspend fun isAvailable(username: String, deviceId: String): Boolean =
        api.usernameAvailable(UsernameAvailableRequest(username, deviceId))
            .also { log.d("$TAG: username_available \"$username\" → $it") }

    override suspend fun save(deviceId: String, username: String, avatarId: String): Profile {
        log.d("$TAG: save_profile", data = mapOf("username" to username, "avatar" to avatarId))
        val saved = try {
            api.saveProfile(SaveProfileRequest(deviceId, username, avatarId))
        } catch (e: HttpException) {
            // Postgres' message comes back in the body, e.g. {"code":"23505","message":"username_taken",…}
            val body = e.response()?.errorBody()?.string().orEmpty()
            when {
                "username_taken" in body -> throw UsernameTakenException()
                "username_invalid" in body -> throw UsernameNotAllowedException()
                else -> throw e
            }
        }
        return Profile(username = saved.username, avatarId = saved.avatar)
    }

    override suspend fun delete(deviceId: String) {
        api.deleteProfile(DeleteProfileRequest(deviceId))
        log.d("$TAG: delete_profile done")
    }

    override suspend fun syncLibrary(
        deviceId: String,
        favorites: List<FavoriteEntity>,
        reads: List<ReadingProgressEntity>,
    ) {
        api.syncProfileLibrary(
            SyncProfileLibraryRequest(
                deviceId = deviceId,
                favorites = favorites.map { FavoriteSyncDto(it.storyId, it.addedAt) },
                reads = reads.map { ReadSyncDto(it.storyId, it.isCompleted, it.lastPageIndex, it.totalPages, it.updatedAt) },
            ),
        )
        log.d("$TAG: sync_profile_library: ${favorites.size} favorite(s), ${reads.size} read(s)")
    }
}
