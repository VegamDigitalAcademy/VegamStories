package com.vegamstories.app.data.remote.datasource

import com.vegamstories.app.data.local.entity.FavoriteEntity
import com.vegamstories.app.data.local.entity.ReadingProgressEntity
import com.vegamstories.app.domain.model.Profile

/**
 * The server's profiles (supabase/migrations/008_profiles.sql). Same two implementations as the
 * other data sources: [FakeProfileRemoteDataSource] and [NetworkProfileRemoteDataSource].
 * Network failures are thrown as they are (usually an IOException: offline).
 */
interface ProfileRemoteDataSource {
    /** Whether [username] is free and allowed. This device's own name counts as free. */
    suspend fun isAvailable(username: String, deviceId: String): Boolean

    /**
     * Creates or changes this device's profile.
     * @throws UsernameTakenException someone else has the name.
     * @throws UsernameNotAllowedException the server refuses the name.
     */
    suspend fun save(deviceId: String, username: String, avatarId: String): Profile

    /** Deletes this device's profile with its favorites and reads. Nothing happens without one. */
    suspend fun delete(deviceId: String)

    /** Replaces the server's copy of this device's favorites and reading progress. */
    suspend fun syncLibrary(deviceId: String, favorites: List<FavoriteEntity>, reads: List<ReadingProgressEntity>)
}

class UsernameTakenException : Exception("username_taken")

class UsernameNotAllowedException : Exception("username_invalid")
