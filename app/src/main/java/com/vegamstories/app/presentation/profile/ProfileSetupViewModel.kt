package com.vegamstories.app.presentation.profile

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.vegamstories.app.core.logging.AppLogger
import com.vegamstories.app.domain.model.UsernameProblem
import com.vegamstories.app.domain.model.UsernameRules
import com.vegamstories.app.domain.repository.ProfileRepository
import com.vegamstories.app.domain.repository.SaveProfileResult
import com.vegamstories.app.domain.repository.UsernameCheck
import com.vegamstories.app.presentation.navigation.ProfileSetupRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val TAG = "ProfileSetupViewModel"

/** Where the username's server check is at. */
enum class NameStatus { NONE, CHECKING, AVAILABLE, TAKEN, NO_INTERNET }

data class ProfileSetupUiState(
    val username: String = "",
    /** Shown once something is typed. */
    val problem: UsernameProblem? = null,
    val status: NameStatus = NameStatus.NONE,
    /** Free names to tap when the typed one is taken. */
    val suggestions: List<String> = emptyList(),
    val avatarId: String = Avatar.random().id,
    /** Changing an existing profile, not making the first one. */
    val editing: Boolean = false,
    val saving: Boolean = false,
    /** Saving failed for lack of internet. */
    val saveFailed: Boolean = false,
    /** Saved: the screen closes (and opens the story it was asked for, if any). */
    val saved: Boolean = false,
) {
    val canSave: Boolean
        get() = !saving && username.isNotEmpty() && problem == null &&
            (status == NameStatus.AVAILABLE || status == NameStatus.NO_INTERNET)
}

/**
 * Making or changing the profile: a unique username and an avatar. The name is checked with the
 * server as it's typed (after a short pause); taken names get a few free suggestions.
 */
@HiltViewModel
class ProfileSetupViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val profileRepository: ProfileRepository,
) : ViewModel() {

    private val log = AppLogger(TAG)

    /** The story to open once the profile is made, when it was asked for to read on. */
    val storyId: String? = savedStateHandle.toRoute<ProfileSetupRoute>().storyId

    private val _uiState = MutableStateFlow(ProfileSetupUiState())
    val uiState: StateFlow<ProfileSetupUiState> = _uiState.asStateFlow()

    /** The current name (editing): always fine to keep. */
    private var ownName: String? = null
    private var checkJob: Job? = null

    init {
        viewModelScope.launch {
            profileRepository.currentProfile()?.let { profile ->
                ownName = profile.username
                _uiState.update {
                    it.copy(
                        username = profile.username,
                        avatarId = profile.avatarId,
                        editing = true,
                        status = NameStatus.AVAILABLE,
                    )
                }
            }
        }
    }

    fun onUsernameChange(typed: String) {
        // Spaces become underscores as you type; nothing past the maximum length.
        val username = typed.replace(' ', '_').take(UsernameRules.MAX_LENGTH)
        val problem = if (username.isEmpty()) null else UsernameRules.problem(username)
        _uiState.update {
            it.copy(username = username, problem = problem, suggestions = emptyList(), saveFailed = false, status = NameStatus.NONE)
        }
        checkJob?.cancel()
        if (username.isEmpty() || problem != null) return
        if (username.equals(ownName, ignoreCase = true)) {
            _uiState.update { it.copy(status = NameStatus.AVAILABLE) }
            return
        }
        checkJob = viewModelScope.launch {
            delay(CHECK_PAUSE_MS) // wait until typing stops
            _uiState.update { it.copy(status = NameStatus.CHECKING) }
            val check = profileRepository.checkUsername(username)
            showCheck(username, check)
        }
    }

    fun onSuggestionClick(username: String) {
        checkJob?.cancel()
        // Suggestions were just found free.
        _uiState.update {
            it.copy(username = username, problem = null, status = NameStatus.AVAILABLE, suggestions = emptyList(), saveFailed = false)
        }
    }

    fun onAvatarClick(avatarId: String) {
        _uiState.update { it.copy(avatarId = avatarId) }
    }

    fun onSave() {
        val state = _uiState.value
        if (!state.canSave) return
        checkJob?.cancel()
        _uiState.update { it.copy(saving = true, saveFailed = false) }
        viewModelScope.launch {
            val result = profileRepository.saveProfile(state.username, state.avatarId)
            log.i("$TAG: Save profile: $result")
            when (result) {
                SaveProfileResult.SAVED -> _uiState.update { it.copy(saving = false, saved = true) }
                SaveProfileResult.TAKEN -> {
                    _uiState.update { it.copy(saving = false) }
                    showCheck(state.username, UsernameCheck.TAKEN)
                }
                SaveProfileResult.NOT_ALLOWED ->
                    _uiState.update { it.copy(saving = false, problem = UsernameProblem.NOT_ALLOWED, status = NameStatus.NONE) }
                SaveProfileResult.NO_INTERNET ->
                    _uiState.update { it.copy(saving = false, saveFailed = true) }
            }
        }
    }

    private suspend fun showCheck(username: String, check: UsernameCheck) {
        if (_uiState.value.username != username) return // typed on since
        when (check) {
            UsernameCheck.AVAILABLE -> _uiState.update { it.copy(status = NameStatus.AVAILABLE) }
            UsernameCheck.NO_INTERNET -> _uiState.update { it.copy(status = NameStatus.NO_INTERNET) }
            UsernameCheck.TAKEN -> {
                _uiState.update { it.copy(status = NameStatus.TAKEN) }
                val free = freeSuggestions(username)
                if (_uiState.value.username == username) _uiState.update { it.copy(suggestions = free) }
            }
        }
    }

    /** Up to three suggestions the server says are free. */
    private suspend fun freeSuggestions(username: String): List<String> = kotlinx.coroutines.coroutineScope {
        UsernameRules.suggestions(username)
            .map { name -> async { name.takeIf { profileRepository.checkUsername(it) == UsernameCheck.AVAILABLE } } }
            .awaitAll()
            .filterNotNull()
            .take(MAX_SUGGESTIONS)
    }

    private companion object {
        const val CHECK_PAUSE_MS = 500L
        const val MAX_SUGGESTIONS = 3
    }
}
