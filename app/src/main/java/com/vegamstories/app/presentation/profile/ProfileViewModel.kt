package com.vegamstories.app.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vegamstories.app.BuildConfig
import com.vegamstories.app.domain.model.Profile
import com.vegamstories.app.domain.model.ProfileStats
import com.vegamstories.app.domain.model.needsProfileToOpen
import com.vegamstories.app.domain.repository.ProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileUiState(
    /** Still reading what's saved. */
    val loading: Boolean = true,
    /** Null: no profile made yet. */
    val profile: Profile? = null,
    val stats: ProfileStats = ProfileStats(favorites = 0, storiesRead = 0),
)

/** Deleting the profile: under way, or failed (offline). */
enum class DeleteStatus { NONE, DELETING, FAILED }

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
) : ViewModel() {

    val uiState: StateFlow<ProfileUiState> =
        combine(profileRepository.profile, profileRepository.observeStats()) { profile, stats ->
            ProfileUiState(loading = false, profile = profile, stats = stats)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())

    private val _deleteStatus = MutableStateFlow(DeleteStatus.NONE)
    val deleteStatus: StateFlow<DeleteStatus> = _deleteStatus.asStateFlow()

    fun onDelete() {
        _deleteStatus.value = DeleteStatus.DELETING
        viewModelScope.launch {
            _deleteStatus.value = if (profileRepository.deleteProfile()) DeleteStatus.NONE else DeleteStatus.FAILED
        }
    }

    fun onDeleteMessageShown() {
        _deleteStatus.value = DeleteStatus.NONE
    }
}

/** Just the profile, for the menu's top row. */
@HiltViewModel
class MenuProfileViewModel @Inject constructor(
    profileRepository: ProfileRepository,
) : ViewModel() {
    val profile: StateFlow<Profile?> = profileRepository.profile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

/** Whether opening a story needs a profile first (see needsProfileToOpen). */
@HiltViewModel
class ProfileGateViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
) : ViewModel() {
    suspend fun needsProfile(storyId: String): Boolean = needsProfileToOpen(
        enabled = BuildConfig.PROFILES_ENABLED,
        hasProfile = profileRepository.currentProfile() != null,
        otherStoriesStarted = profileRepository.otherStoriesStarted(storyId),
    )
}
