package com.vegamstories.app.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.vegamstories.app.domain.model.Profile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The profile as saved on the phone, after the server accepted it. It's in the same DataStore as
 * the device id, so a phone backup restores both together.
 */
@Singleton
class ProfileStore @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    val profile: Flow<Profile?> = dataStore.data.map { prefs ->
        val username = prefs[USERNAME]
        val avatar = prefs[AVATAR]
        if (username != null && avatar != null) Profile(username, avatar) else null
    }.distinctUntilChanged()

    suspend fun current(): Profile? = profile.first()

    suspend fun save(profile: Profile) {
        dataStore.edit {
            it[USERNAME] = profile.username
            it[AVATAR] = profile.avatarId
        }
    }

    suspend fun clear() {
        dataStore.edit {
            it.remove(USERNAME)
            it.remove(AVATAR)
            it.remove(LIBRARY_CHANGED)
        }
    }

    /** Favorites or reads changed since the server last got a copy. */
    suspend fun isLibraryChanged(): Boolean = dataStore.data.first()[LIBRARY_CHANGED] == true

    suspend fun setLibraryChanged(changed: Boolean) {
        dataStore.edit { it[LIBRARY_CHANGED] = changed }
    }

    private companion object {
        val USERNAME = stringPreferencesKey("profile_username")
        val AVATAR = stringPreferencesKey("profile_avatar")
        val LIBRARY_CHANGED = booleanPreferencesKey("profile_library_changed")
    }
}
