package com.vegamstories.app.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vegamstories.app.presentation.offline.NoInternetDialog
import com.vegamstories.app.presentation.offline.NoInternetNotice
import com.vegamstories.app.presentation.offline.OfflineViewModel
import com.vegamstories.app.presentation.profile.ProfileGateViewModel
import com.vegamstories.app.presentation.reader.StoryClosingOverlay
import com.vegamstories.app.presentation.reader.StoryOpeningOverlay
import com.vegamstories.app.presentation.navigation.StoryOpener
import com.vegamstories.app.presentation.navigation.LocalStoryOpener
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.vegamstories.app.presentation.navigation.EmphasizedEasing
import com.vegamstories.app.presentation.navigation.GlassBottomBar
import com.vegamstories.app.presentation.navigation.LocalNewDownloads
import com.vegamstories.app.presentation.navigation.NewDownloads
import com.vegamstories.app.presentation.navigation.NAV_ANIM_MS
import com.vegamstories.app.presentation.navigation.ProfileSetupRoute
import com.vegamstories.app.presentation.navigation.ReaderRoute
import com.vegamstories.app.presentation.navigation.SearchRoute
import com.vegamstories.app.presentation.navigation.VegamNavHost
import com.vegamstories.app.presentation.navigation.glassBottomBarSpace
import com.vegamstories.app.presentation.navigation.navigateToTopLevel
import com.vegamstories.app.presentation.shortcuts.ShortcutTarget
import com.vegamstories.app.ui.theme.AppBackground
import kotlinx.coroutines.launch

/**
 * @param shortcutTarget set when the app was opened from an app-icon shortcut.
 * @param onShortcutHandled called once we've navigated, so it isn't handled twice.
 */
@Composable
fun VegamApp(
    shortcutTarget: ShortcutTarget? = null,
    onShortcutHandled: () -> Unit = {},
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // The reader and search are full-screen; everything else keeps the bottom bar.
    // Visible before the first destination is known, since the app starts on Home.
    val showBottomBar = currentDestination == null ||
        (
            !currentDestination.hasRoute(ReaderRoute::class) &&
                !currentDestination.hasRoute(SearchRoute::class) &&
                !currentDestination.hasRoute(ProfileSetupRoute::class)
            )

    var lastTabDestination by remember { mutableStateOf(currentDestination) }
    LaunchedEffect(currentDestination, showBottomBar) {
        if (showBottomBar) lastTabDestination = currentDestination
    }

    // Gradient + arches behind every screen; screens are transparent on top.
    // No internet: said once each time the phone goes offline (not over a story being read), and
    // again when a story that isn't saved on the phone is asked for.
    val offline: OfflineViewModel = hiltViewModel()
    val profileGate: ProfileGateViewModel = hiltViewModel()
    val online by offline.isOnline.collectAsStateWithLifecycle()
    var noInternet by remember { mutableStateOf<NoInternetNotice?>(null) }
    val inReader = currentDestination?.hasRoute(ReaderRoute::class) == true
    LaunchedEffect(online) {
        noInternet = if (online) null else if (inReader) noInternet else NoInternetNotice.OFFLINE
    }

    // A story opening from its card grows over everything (StoryOpeningOverlay).
    val storyOpener = remember { StoryOpener() }
    // Stories downloaded in the reader, for the Downloads tab to hop about when the bar is back.
    val newDownloads = remember { NewDownloads() }
    CompositionLocalProvider(LocalStoryOpener provides storyOpener, LocalNewDownloads provides newDownloads) {
    // Everything under the bar, recorded as it's drawn, for the bar to blur (GlassBottomBar).
    val backdrop = rememberGraphicsLayer()
    // The bar and snackbar float over the screens instead of resizing them. If the bar's space
    // were taken from the screen area, every screen would shrink and grow while the bar animates
    // (the reader visibly squeezing on Back). Tab screens keep clear of it themselves instead
    // (VegamNavHost), so nothing resizes during a transition.
    Box(Modifier.fillMaxSize()) {
        AppBackground(
            Modifier.drawWithContent {
                backdrop.record { this@drawWithContent.drawContent() }
                drawLayer(backdrop)
            },
        ) {
            VegamNavHost(
                navController = navController,
                shortcutTarget = shortcutTarget,
                onShortcutHandled = onShortcutHandled,
                onShowMessage = { message ->
                    scope.launch {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarHostState.showSnackbar(message)
                    }
                },
                modifier = Modifier.fillMaxSize(),
                canOpenStory = offline::canOpen,
                onStoryNeedsInternet = { noInternet = NoInternetNotice.STORY_NOT_SAVED },
                needsProfile = profileGate::needsProfile,
            )
        }
            AnimatedVisibility(
                visible = showBottomBar,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = slideInVertically(barAnim()) { it } + fadeIn(barAnim()),
                exit = slideOutVertically(barAnim()) { it } + fadeOut(barAnim()),
            ) {
                GlassBottomBar(
                    // While sliding away, keep the tab we came from highlighted.
                    currentDestination = if (showBottomBar) currentDestination else lastTabDestination,
                    onNavigate = navController::navigateToTopLevel,
                    backdrop = backdrop,
                )
            }
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .then(if (showBottomBar) Modifier.glassBottomBarSpace() else Modifier.navigationBarsPadding()),
            )
            StoryOpeningOverlay(storyOpener)
            StoryClosingOverlay(storyOpener)
            noInternet?.let { notice -> NoInternetDialog(notice, onDismiss = { noInternet = null }) }
    }
    }
}

private fun <T> barAnim() = tween<T>(NAV_ANIM_MS, easing = EmphasizedEasing)
