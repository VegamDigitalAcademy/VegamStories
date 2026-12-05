package com.vegamstories.app.presentation

import android.content.Context
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.vegamstories.app.R
import com.vegamstories.app.domain.model.ReaderSettings
import com.vegamstories.app.domain.model.ReadingProgress
import com.vegamstories.app.domain.model.Story
import com.vegamstories.app.domain.model.StoryDetail
import com.vegamstories.app.domain.model.StoryPage
import com.vegamstories.app.presentation.preview.PreviewTheme
import com.vegamstories.app.presentation.reader.ReaderScreenContent
import com.vegamstories.app.presentation.reader.ReaderSounds
import com.vegamstories.app.presentation.reader.ReaderUiState
import com.vegamstories.app.testutil.testStory
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

/** A story read to the end for the first time: a little celebration, and it goes by itself. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StoryFinishedTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val finishedNote get() = context.getString(R.string.story_finished)

    private fun reader(story: Story) {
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
                        settings = ReaderSettings(autoTurnPages = false, pageTurnHintShown = true, tornPages = false),
                    ),
                    onBack = {},
                    onPageChanged = {},
                    onToggleFavorite = {},
                    onToggleDownload = {},
                    onOpenNextStory = {},
                    openOnCover = false,
                    sounds = object : ReaderSounds {
                        override fun pageTurn() = Unit
                        override fun tear() = Unit
                        override fun glued() = Unit
                    },
                )
            }
        }
        compose.mainClock.advanceTimeBy(1_000)
    }

    /** Turns from the first page onto the like page at the end, each turn settling (1.1 s). */
    private fun readToTheEnd(pages: Int) {
        repeat(pages) {
            compose.onRoot().performTouchInput { click(Offset(width * 0.9f, height / 2f)) }
            compose.mainClock.advanceTimeBy(1_300)
        }
    }

    @Test
    fun `reading a story to the end the first time celebrates it, then the note goes by itself`() {
        reader(testStory(pageCount = 3))

        readToTheEnd(pages = 3)

        compose.onNodeWithText(finishedNote).assertExists()
        compose.mainClock.advanceTimeBy(5_000)
        compose.onNodeWithText(finishedNote).assertDoesNotExist()
    }

    @Test
    fun `a story read before isn't celebrated again`() {
        val story = testStory(pageCount = 3).copy(
            progress = ReadingProgress(storyId = "moral-1", lastPageIndex = 0, totalPages = 3, isCompleted = true, updatedAt = 0L),
        )
        reader(story)

        readToTheEnd(pages = 3)

        compose.onNodeWithText(finishedNote).assertDoesNotExist()
    }
}
