package com.vegamstories.app.presentation.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vegamstories.app.R
import com.vegamstories.app.domain.model.UsernameProblem
import com.vegamstories.app.domain.model.UsernameRules
import com.vegamstories.app.presentation.components.BackTopBar
import com.vegamstories.app.presentation.preview.PreviewTheme
import com.vegamstories.app.presentation.preview.ScreenPreviews
import com.vegamstories.app.presentation.preview.TeluguPreview

/**
 * Make (or change) the profile: pick an avatar, choose a unique username, Save.
 * @param onSaved called once with the story to open now, if the profile was asked for to read it.
 */
@Composable
fun ProfileSetupScreen(
    onBack: () -> Unit,
    onSaved: (storyId: String?) -> Unit,
    viewModel: ProfileSetupViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.saved) {
        if (state.saved) onSaved(viewModel.storyId)
    }
    ProfileSetupContent(
        state = state,
        toReadOn = viewModel.storyId != null,
        onBack = onBack,
        onUsernameChange = viewModel::onUsernameChange,
        onSuggestionClick = viewModel::onSuggestionClick,
        onAvatarClick = viewModel::onAvatarClick,
        onSave = viewModel::onSave,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileSetupContent(
    state: ProfileSetupUiState,
    /** Asked for to read on (after the first story), rather than opened from the menu. */
    toReadOn: Boolean,
    onBack: () -> Unit,
    onUsernameChange: (String) -> Unit,
    onSuggestionClick: (String) -> Unit,
    onAvatarClick: (String) -> Unit,
    onSave: () -> Unit,
) {
    val title = stringResource(if (state.editing) R.string.profile_edit_title else R.string.profile_create_title)
    Scaffold(
        topBar = { BackTopBar(title = title, onBack = onBack) },
        containerColor = Color.Transparent, // AppBackground shows through
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(8.dp))
            AvatarImage(Avatar.of(state.avatarId), size = 104.dp)
            if (!state.editing) {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = stringResource(if (toReadOn) R.string.profile_create_to_read_on else R.string.profile_create_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 480.dp),
                )
            }

            Spacer(Modifier.height(24.dp))
            SectionLabel(stringResource(R.string.profile_choose_avatar))
            FlowRow(
                modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Avatar.entries.forEach { avatar ->
                    val selected = avatar.id == state.avatarId
                    AvatarImage(
                        avatar = avatar,
                        size = 56.dp,
                        selected = selected,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(role = Role.RadioButton) { onAvatarClick(avatar.id) }
                            .semantics {
                                this.selected = selected
                                contentDescription = avatar.id
                            },
                    )
                }
            }

            Spacer(Modifier.height(28.dp))
            SectionLabel(stringResource(R.string.profile_choose_username))
            OutlinedTextField(
                value = state.username,
                onValueChange = onUsernameChange,
                modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
                singleLine = true,
                placeholder = { Text(stringResource(R.string.profile_username_hint)) },
                isError = state.problem != null || state.status == NameStatus.TAKEN,
                supportingText = { NameStatusText(state) },
                trailingIcon = if (state.status == NameStatus.CHECKING) {
                    { CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { onSave() }),
                shape = RoundedCornerShape(16.dp),
            )
            if (state.suggestions.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    state.suggestions.forEach { name ->
                        SuggestionChip(onClick = { onSuggestionClick(name) }, label = { Text(name) })
                    }
                }
            }

            if (state.saveFailed) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.profile_needs_internet),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onSave,
                enabled = state.canSave,
                modifier = Modifier
                    .widthIn(max = 480.dp)
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                if (state.saving) {
                    CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Text(
                        text = stringResource(if (state.editing) R.string.profile_save else R.string.continue_action),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .widthIn(max = 480.dp)
            .fillMaxWidth()
            .padding(bottom = 12.dp),
    )
}

/** "✓ Available": readable on the light and the dark background. */
private val AvailableGreen = Color(0xFF2EA358)

/** Under the name: what's wrong with it, or whether it's free. */
@Composable
private fun NameStatusText(state: ProfileSetupUiState) {
    val text = when (state.problem) {
        UsernameProblem.TOO_SHORT -> stringResource(R.string.profile_username_too_short, UsernameRules.MIN_LENGTH)
        UsernameProblem.TOO_LONG -> stringResource(R.string.profile_username_too_long, UsernameRules.MAX_LENGTH)
        UsernameProblem.BAD_CHARACTERS -> stringResource(R.string.profile_username_bad_characters)
        UsernameProblem.NOT_ALLOWED -> stringResource(R.string.profile_username_not_allowed)
        null -> when (state.status) {
            NameStatus.NONE, NameStatus.CHECKING -> stringResource(R.string.profile_username_rules)
            NameStatus.AVAILABLE -> stringResource(R.string.profile_username_available)
            NameStatus.TAKEN -> stringResource(
                if (state.suggestions.isEmpty()) R.string.profile_username_taken else R.string.profile_username_taken_try,
            )
            NameStatus.NO_INTERNET -> stringResource(R.string.profile_username_unchecked)
        }
    }
    val color = when {
        state.problem != null || state.status == NameStatus.TAKEN -> MaterialTheme.colorScheme.error
        // Green, not the theme's red primary, which reads as an error here.
        state.status == NameStatus.AVAILABLE -> AvailableGreen
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Text(text = text, color = color)
}

// ---------------- Previews ----------------

@ScreenPreviews
@TeluguPreview
@Composable
private fun ProfileSetupPreview() = PreviewTheme {
    ProfileSetupContent(
        state = ProfileSetupUiState(
            username = "ajay",
            status = NameStatus.TAKEN,
            suggestions = listOf("ajay_27", "ajay_reads"),
            avatarId = Avatar.FOX.id,
        ),
        toReadOn = true,
        onBack = {},
        onUsernameChange = {},
        onSuggestionClick = {},
        onAvatarClick = {},
        onSave = {},
    )
}
