package com.vegamstories.app.presentation

import android.content.Context
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.vegamstories.app.R
import com.vegamstories.app.presentation.components.FIRST_PAGE_TAG
import com.vegamstories.app.presentation.components.StoryCard
import com.vegamstories.app.presentation.preview.PreviewTheme
import com.vegamstories.app.testutil.testStory
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

/** A story card: tapped, it opens the story; held, its cover opens on the first page, a peek, and nothing opens. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StoryCardPeekTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val story = testStory().copy(firstPageUrl = "https://example.com/p0.webp")
    private var opened = 0

    private fun card() = compose.setContent {
        PreviewTheme { StoryCard(story, onClick = { opened++ }, modifier = Modifier.width(160.dp)) }
    }

    @Test
    fun `a tap opens the story`() {
        card()

        compose.onNodeWithContentDescription(story.title).performClick()

        assertEquals(1, opened)
    }

    @Test
    fun `holding it peeks at the first page, and letting go doesn't open the story`() {
        card()

        compose.onNodeWithContentDescription(story.title).performTouchInput { longClick(center) }
        compose.waitForIdle()

        compose.onNodeWithTag(FIRST_PAGE_TAG, useUnmergedTree = true).assertExists()
        assertEquals(0, opened)
    }

    @Test
    fun `TalkBack's long press peeks too, named as such`() {
        card()
        val card = compose.onNodeWithContentDescription(story.title)
        assertEquals(
            context.getString(R.string.cd_peek_story),
            card.fetchSemanticsNode().config[SemanticsActions.OnLongClick].label,
        )

        card.performSemanticsAction(SemanticsActions.OnLongClick)
        compose.waitForIdle()

        compose.onNodeWithTag(FIRST_PAGE_TAG, useUnmergedTree = true).assertExists()
        assertEquals(0, opened)
    }
}
