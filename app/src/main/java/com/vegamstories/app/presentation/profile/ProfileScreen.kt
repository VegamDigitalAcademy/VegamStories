package com.vegamstories.app.presentation.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vegamstories.app.R
import com.vegamstories.app.domain.model.Profile
import com.vegamstories.app.domain.model.ProfileStats
import com.vegamstories.app.presentation.components.BackTopBar
import com.vegamstories.app.presentation.preview.PreviewTheme
import com.vegamstories.app.presentation.preview.ScreenPreviews
import com.vegamstories.app.presentation.preview.TeluguPreview

/** Menu → Profile: avatar, @username, favorites and stories read; change or delete the profile. */
@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onEdit: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val deleteStatus by viewModel.deleteStatus.collectAsStateWithLifecycle()
    ProfileContent(
        state = state,
        deleteStatus = deleteStatus,
        onBack = onBack,
        onEdit = onEdit,
        onDelete = viewModel::onDelete,
        onDeleteMessageShown = viewModel::onDeleteMessageShown,
    )
}

@Composable
fun ProfileContent(
    state: ProfileUiState,
    deleteStatus: DeleteStatus,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDeleteMessageShown: () -> Unit,
) {
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        topBar = { BackTopBar(title = stringResource(R.string.menu_profile), onBack = onBack) },
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val profile = state.profile
            Spacer(Modifier.height(16.dp))
            when {
                state.loading -> CircularProgressIndicator()
                profile == null -> NoProfile(onCreate = onEdit)
                else -> {
                    AvatarImage(Avatar.of(profile.avatarId), size = 112.dp, modifier = Modifier.profileShared(ProfileShared.AVATAR))
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = profile.username,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.profileShared(ProfileShared.NAME),
                    )
                    Spacer(Modifier.height(24.dp))
                    Row(
                        modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        StatCard(state.stats.favorites, stringResource(R.string.profile_stat_favorites), Modifier.weight(1f))
                        StatCard(state.stats.storiesRead, stringResource(R.string.profile_stat_read), Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(24.dp))
                    OutlinedButton(
                        onClick = onEdit,
                        modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Icon(painterResource(R.drawable.ic_edit), contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(stringResource(R.string.profile_edit_title))
                    }
                    Spacer(Modifier.height(32.dp))
                    TextButton(
                        onClick = { confirmDelete = true },
                        enabled = deleteStatus != DeleteStatus.DELETING,
                    ) {
                        Text(stringResource(R.string.profile_delete), color = MaterialTheme.colorScheme.error)
                    }
                    if (deleteStatus == DeleteStatus.FAILED) {
                        Text(
                            text = stringResource(R.string.profile_needs_internet),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.profile_delete_title)) },
            text = { Text(stringResource(R.string.profile_delete_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDeleteMessageShown()
                    onDelete()
                }) { Text(stringResource(R.string.profile_delete_confirm), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun NoProfile(onCreate: () -> Unit) {
    Icon(
        painter = painterResource(R.drawable.ic_person),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(72.dp),
    )
    Spacer(Modifier.height(16.dp))
    Text(
        text = stringResource(R.string.profile_create_subtitle),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(24.dp))
    Button(onClick = onCreate, shape = RoundedCornerShape(16.dp)) {
        Text(stringResource(R.string.profile_create_title))
    }
}

@Composable
private fun StatCard(value: Int, label: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(value.toString(), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ---------------- Previews ----------------

@ScreenPreviews
@TeluguPreview
@Composable
private fun ProfilePreview() = PreviewTheme {
    ProfileContent(
        state = ProfileUiState(
            loading = false,
            profile = Profile("ajay_reads", Avatar.PEACOCK.id),
            stats = ProfileStats(favorites = 12, storiesRead = 34),
        ),
        deleteStatus = DeleteStatus.NONE,
        onBack = {},
        onEdit = {},
        onDelete = {},
        onDeleteMessageShown = {},
    )
}
