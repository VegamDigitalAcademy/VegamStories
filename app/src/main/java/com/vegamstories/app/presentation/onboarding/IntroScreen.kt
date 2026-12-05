package com.vegamstories.app.presentation.onboarding

import android.media.MediaPlayer
import android.net.Uri
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.vegamstories.app.R
import com.vegamstories.app.core.logging.AppLogger

/**
 * The mascot intro, shown once on the first launch (MainActivity): Vegam waves, "Hi! I'm Vegam",
 * then "Welcome to VEGAM STORIES" (res/raw/intro_vegam.mp4, 5 s, no sound). Skip, or the video
 * ending, goes on to the app ([onDone]); so does a video that can't play.
 *
 * Laid on the video's own cream, so the screen is never black while the video starts, and the
 * video fits the screen's width whatever its shape.
 */
@Composable
fun IntroScreen(onDone: () -> Unit) {
    val currentOnDone by rememberUpdatedState(onDone)
    var done by remember { mutableStateOf(false) }
    val finish = {
        if (!done) {
            done = true
            currentOnDone()
        }
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(IntroCream)
            .testTag(INTRO_TAG),
    ) {
        AndroidView(
            factory = { context ->
                VideoView(context).apply {
                    // Hidden until its first frame is drawn: a starting video can show black for a moment.
                    alpha = 0f
                    setVideoURI(Uri.parse("android.resource://${context.packageName}/${R.raw.intro_vegam}"))
                    setOnPreparedListener { player -> player.setVolume(0f, 0f) }
                    setOnInfoListener { _, what, _ ->
                        if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) alpha = 1f
                        false
                    }
                    setOnCompletionListener { finish() }
                    setOnErrorListener { _, what, extra ->
                        log.w("Intro: video can't play ($what, $extra); going on to the app")
                        finish()
                        true
                    }
                    start()
                }
            },
            onRelease = { it.stopPlayback() },
            modifier = Modifier.align(Alignment.Center),
        )
        TextButton(
            onClick = finish,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(8.dp),
        ) {
            Text(stringResource(R.string.intro_skip), color = IntroInk, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** Marks the intro, for tests. */
const val INTRO_TAG = "intro"

/** The video's background, and the Skip button's ink on it. */
private val IntroCream = Color(0xFFFFF8EC)
private val IntroInk = Color(0xFF2E7D80)

private val log = AppLogger("IntroScreen")
