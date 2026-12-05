package com.vegamstories.app.presentation.profile

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import com.vegamstories.app.presentation.navigation.EmphasizedEasing
import com.vegamstories.app.presentation.navigation.NAV_ANIM_MS

/**
 * Menu → Profile: the avatar and name grow from the menu's header into the profile screen (and
 * shrink back on Back). VegamNavHost provides both scopes; without them (previews, tests) the
 * modifiers do nothing.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

/** The navigation destination's enter/exit animation, which the shared elements follow. */
val LocalNavAnimatedVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/** Which part of the profile header moves between the screens. */
enum class ProfileShared { AVATAR, NAME }

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.profileShared(part: ProfileShared): Modifier {
    val shared = LocalSharedTransitionScope.current ?: return this
    val visibility = LocalNavAnimatedVisibilityScope.current ?: return this
    return with(shared) {
        val state = rememberSharedContentState(key = "profile-${part.name}")
        val transform = BoundsTransformSpec
        when (part) {
            ProfileShared.AVATAR -> this@profileShared.sharedElement(
                sharedContentState = state,
                animatedVisibilityScope = visibility,
                boundsTransform = { _, _ -> transform },
            )
            // The name's text is a different size on each screen: sharedBounds scales it (its default
            // resize mode), rather than laying it out again.
            ProfileShared.NAME -> this@profileShared.sharedBounds(
                sharedContentState = state,
                animatedVisibilityScope = visibility,
                boundsTransform = { _, _ -> transform },
            )
        }
    }
}

/** Slower than a screen change (NAV_ANIM_MS), so the growing avatar is seen. */
private const val PROFILE_EXPAND_MS = 2 * NAV_ANIM_MS

private val BoundsTransformSpec = tween<Rect>(PROFILE_EXPAND_MS, easing = EmphasizedEasing)
