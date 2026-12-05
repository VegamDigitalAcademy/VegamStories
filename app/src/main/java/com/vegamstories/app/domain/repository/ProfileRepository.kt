package com.vegamstories.app.domain.repository

import com.vegamstories.app.domain.model.Profile
import com.vegamstories.app.domain.model.ProfileStats
import kotlinx.coroutines.flow.Flow

/** Answer to "can I have this username?". */
enum class UsernameCheck { AVAILABLE, TAKEN, NO_INTERNET }

/** How saving a profile went. */
enum class SaveProfileResult { SAVED, TAKEN, NOT_ALLOWED, NO_INTERNET }

/**
 * The user's profile (username + avatar), saved on the server and on the phone. No sign-in yet:
 * it belongs to this install. Its favorites and reads are copied to the server too.
 */
interface ProfileRepository {
    /** The profile, or null before one is made. */
    val profile: Flow<Profile?>

    suspend fun currentProfile(): Profile?

    fun observeStats(): Flow<ProfileStats>

    /** Asks the server. The name's format is checked first with UsernameRules. */
    suspend fun checkUsername(username: String): UsernameCheck

    /** Creates or changes the profile, on the server first, then on the phone. */
    suspend fun saveProfile(username: String, avatarId: String): SaveProfileResult

    /** Deletes the profile on the server and the phone. @return false when it couldn't (offline). */
    suspend fun deleteProfile(): Boolean

    /** Stories opened other than [storyId], for "a profile is needed after the first story". */
    suspend fun otherStoriesStarted(storyId: String): Int
}
