package com.vegamstories.app.presentation

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.vegamstories.app.R
import com.vegamstories.app.domain.model.ReaderSettings
import com.vegamstories.app.domain.model.Story
import com.vegamstories.app.domain.model.StoryDetail
import com.vegamstories.app.domain.model.StoryPage
import com.vegamstories.app.presentation.navigation.GlassBottomBar
import com.vegamstories.app.presentation.navigation.LocalNewDownloads
import com.vegamstories.app.presentation.navigation.NewDownloads
import com.vegamstories.app.presentation.preview.PreviewTheme
import com.vegamstories.app.presentation.reader.DOWNLOAD_DROP_TAG
import com.vegamstories.app.presentation.reader.ReaderScreenContent
import com.vegamstories.app.presentation.reader.ReaderUiState
import com.vegamstories.app.testutil.testStory
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

/**
 * Download tapped in the reader: the story's book drops into the download button, and the
 * Downloads tab hops once the bottom bar is back.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DownloadDropTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val download get() = context.getString(R.string.cd_download)
    private val newDownloads = NewDownloads()
    private var toggles = 0

    private fun reader(story: Story) {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(LocalNewDownloads provides newDownloads) {
                PreviewTheme {
                    ReaderScreenContent(
                        state = ReaderUiState(
                            isLoading = false,
                            detail = StoryDetail(
                                story = story,
                                pages = List(story.pageCount) { StoryPage(index = it, imageUrl = "https://example.com/p$it.webp") },
                            ),
                            settings = ReaderSettings(autoTurnPages = false, pageTurnHintShown = true, tornPages = false),
                        ),
                        onBack = {},
                        onPageChanged = {},
                        onToggleFavorite = {},
                        onToggleDownload = { toggles++ },
                        onOpenNextStory = {},
                        openOnCover = false,
                    )
                }
            }
        }
        compose.mainClock.advanceTimeBy(1_000)
    }

    /** Taps download. The tap changes state outside composition; a phone sends that on at once, the test clock needs telling. */
    private fun tapDownload() {
        compose.onNodeWithContentDescription(download).performClick()
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeBy(300)
    }

    @Test
    fun `downloading a story drops its book into the download button, then it's gone`() {
        reader(testStory())

        tapDownload()

        assertEquals(1, toggles)
        assertEquals("the Downloads tab will hop when the bar is back", 1, newDownloads.count)
        compose.onNodeWithTag(DOWNLOAD_DROP_TAG).assertExists()
        compose.mainClock.advanceTimeBy(2_000)
        compose.onNodeWithTag(DOWNLOAD_DROP_TAG).assertDoesNotExist()
    }

    @Test
    fun `removing a download drops nothing`() {
        reader(testStory().copy(isDownloaded = true))

        tapDownload()

        assertEquals(1, toggles)
        assertEquals(0, newDownloads.count)
        compose.onNodeWithTag(DOWNLOAD_DROP_TAG).assertDoesNotExist()
    }

    @Test
    fun `the Downloads tab hops once for new downloads, then stops`() {
        newDownloads.added()
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(LocalNewDownloads provides newDownloads) {
                PreviewTheme { GlassBottomBar(currentDestination = null, onNavigate = {}) }
            }
        }
        compose.mainClock.advanceTimeBy(200)
        assertEquals("not before the bar has slid in", 1, newDownloads.count)

        compose.mainClock.advanceTimeBy(3_000)
        assertEquals(0, newDownloads.count)
    }
}
