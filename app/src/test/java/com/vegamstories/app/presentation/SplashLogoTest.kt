package com.vegamstories.app.presentation

import android.content.Context
import android.graphics.drawable.AnimatedVectorDrawable
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.vegamstories.app.R
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import kotlin.math.roundToInt

/**
 * The splash's logo animation (Android 12+) loads: its keyframes are read when it's loaded, so a
 * broken one fails here. (Robolectric doesn't play vector animations; the phone shows that.)
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SplashLogoTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `the splash logo loads, at the logo's size, and starts`() {
        val logo = context.getDrawable(R.drawable.avd_vegam_splash) as AnimatedVectorDrawable
        val size = (108 * context.resources.displayMetrics.density).roundToInt()

        assertEquals(size, logo.intrinsicWidth)
        assertEquals(size, logo.intrinsicHeight)
        logo.start()
        logo.stop()
    }
}
