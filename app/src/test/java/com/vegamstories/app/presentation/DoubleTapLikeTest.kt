package com.vegamstories.app.presentation

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.vegamstories.app.domain.model.ReaderScrollMode
import com.vegamstories.app.domain.model.ReaderSettings
import com.vegamstories.app.domain.model.Story
import com.vegamstories.app.domain.model.StoryDetail
import com.vegamstories.app.domain.model.StoryPage
import com.vegamstories.app.presentation.preview.PreviewTheme
import com.vegamstories.app.presentation.reader.ReaderScreenContent
import com.vegamstories.app.presentation.reader.ReaderUiState
import com.vegamstories.app.testutil.testStory
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

/** Double-tapping a comic page likes the story; it never unlikes it, and the cover and page turns stay as they were. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DoubleTapLikeTest {

    @get:Rule
    val compose = createComposeRule()

    private var likeTaps = 0
    private var favoriteTaps = 0
    private val pagesSettled = mutableListOf<Int>()

    private fun reader(
        story: Story = testStory(pageCount = 4),
        scrollMode: ReaderScrollMode = ReaderScrollMode.PAGED,
        openOnCover: Boolean = false,
    ) {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            PreviewTheme {
                ReaderScreenContent(
                    state = ReaderUiState(
                        isLoading = false,
                        detail = StoryDetail(
                            story = story,
                            pages = List(story.pageCount) { StoryPage(index = it, imageUrl = "https://example.com/p$it.webp") },
                        ),
                        settings = ReaderSettings(autoTurnPages = false, pageTurnHintShown = true, tornPages = false, scrollMode = scrollMode),
                    ),
                    onBack = {},
                    onPageChanged = { pagesSettled += it },
                    onToggleFavorite = { favoriteTaps++ },
                    onToggleLike = { likeTaps++ },
                    onToggleDownload = {},
                    onOpenNextStory = {},
                    openOnCover = openOnCover,
                )
            }
        }
        compose.mainClock.advanceTimeBy(1_000)
    }

    private fun doubleTapAt(x: Float, y: Float = 0.6f) {
        compose.onRoot().performTouchInput { doubleClick(Offset(width * x, height * y)) }
        compose.mainClock.advanceTimeBy(1_200)
    }

    @Test
    fun `double-tapping the middle of a comic page likes the story`() {
        reader()

        doubleTapAt(0.5f)

        assertEquals(1, likeTaps)
        assertEquals("a like doesn't save to Favorites", 0, favoriteTaps)
    }

    @Test
    fun `double-tapping a story already liked doesn't unlike it`() {
        reader(testStory(pageCount = 4).copy(isLiked = true))

        doubleTapAt(0.5f)

        assertEquals(0, likeTaps)
    }

    @Test
    fun `a single tap in the middle doesn't like it`() {
        reader()

        compose.onRoot().performTouchInput { click(Offset(width * 0.5f, height * 0.6f)) }
        compose.mainClock.advanceTimeBy(1_200)

        assertEquals(0, likeTaps)
    }

    @Test
    fun `the sides still turn pages, and don't like it`() {
        reader()
        val before = pagesSettled.last()

        doubleTapAt(0.9f)

        assertEquals(0, likeTaps)
        assert(pagesSettled.last() > before) { "a tap on the right turns on" }
    }

    @Test
    fun `the cover doesn't take double taps`() {
        reader(openOnCover = true)

        doubleTapAt(0.5f)

        assertEquals(0, likeTaps)
    }

    @Test
    fun `in the strip, double-tapping a comic page anywhere likes the story`() {
        reader(scrollMode = ReaderScrollMode.VERTICAL)

        doubleTapAt(0.85f, y = 0.4f)

        assertEquals(1, likeTaps)
    }
}
