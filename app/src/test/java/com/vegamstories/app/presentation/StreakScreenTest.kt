package com.vegamstories.app.presentation

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.vegamstories.app.R
import com.vegamstories.app.domain.model.Leaderboard
import com.vegamstories.app.domain.model.LeaderboardEntry
import com.vegamstories.app.domain.model.ReadingStreak
import com.vegamstories.app.presentation.preview.PreviewTheme
import com.vegamstories.app.presentation.streak.LEADERBOARD_TAG
import com.vegamstories.app.presentation.streak.STREAK_CARD_TAG
import com.vegamstories.app.presentation.streak.STREAK_MILESTONE_TAG
import com.vegamstories.app.presentation.streak.StreakButton
import com.vegamstories.app.presentation.streak.StreakCard
import com.vegamstories.app.presentation.streak.StreakMilestoneHost
import com.vegamstories.app.presentation.streak.StreakViewModel
import com.vegamstories.app.testutil.FakeLeaderboardRepository
import com.vegamstories.app.testutil.FakeStreakRepository
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

/** The 🔥 chip, the streak card it opens, and the mascot's milestone celebration. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StreakScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val repository = FakeStreakRepository()
    private val leaderboards = FakeLeaderboardRepository()

    @Test
    fun `the chip shows the streak and opens the streak card`() {
        repository.streak.value = ReadingStreak(current = 5, best = 9, readToday = true)
        compose.setContent { PreviewTheme { StreakButton(StreakViewModel(repository, leaderboards)) } }

        compose.onNodeWithContentDescription(context.resources.getQuantityString(R.plurals.cd_streak, 5, 5)).performClick()

        compose.onNodeWithTag(STREAK_CARD_TAG).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.streak_days, 5)).assertIsDisplayed()
        compose.onNodeWithText(context.resources.getQuantityString(R.plurals.streak_days_short, 9, 9)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.streak_next_value, 7, 2)).assertIsDisplayed()
    }

    @Test
    fun `one day reads as a day, not days`() {
        compose.setContent { PreviewTheme { StreakCard(ReadingStreak(current = 1, best = 1, readToday = true)) } }

        compose.onNodeWithText("1 day").assertIsDisplayed()
    }

    @Test
    fun `not read yet today, the card shows the pages still to read`() {
        compose.setContent { PreviewTheme { StreakCard(ReadingStreak(current = 2, pagesToday = 1)) } }

        compose.onNodeWithText(context.getString(R.string.streak_keep_going)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.streak_pages_today, 1, 3)).assertIsDisplayed()
    }

    @Test
    fun `a milestone is celebrated until Super is tapped`() {
        repository.milestoneToCelebrate.value = 7
        compose.setContent { PreviewTheme { StreakMilestoneHost(StreakViewModel(repository, leaderboards)) } }

        compose.onNodeWithTag(STREAK_MILESTONE_TAG).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.streak_milestone_title, 7)).assertIsDisplayed()

        compose.onNodeWithText(context.getString(R.string.streak_milestone_ok)).performClick()
        compose.waitForIdle()

        assertEquals(listOf(7), repository.celebrated)
        compose.onNodeWithTag(STREAK_MILESTONE_TAG).assertDoesNotExist()
    }

    @Test
    fun `the Leaderboard tab shows the top streaks with the reader's own row marked`() {
        leaderboards.board = Leaderboard.Loaded(
            listOf(
                LeaderboardEntry(1, "story_lover", "peacock", streak = 21, best = 30, isMe = false),
                LeaderboardEntry(2, "ajay_reads", "fox", streak = 5, best = 9, isMe = true),
            ),
        )
        repository.streak.value = ReadingStreak(current = 5, best = 9, readToday = true)
        compose.setContent { PreviewTheme { StreakButton(StreakViewModel(repository, leaderboards)) } }

        compose.onNodeWithContentDescription(context.resources.getQuantityString(R.plurals.cd_streak, 5, 5)).performClick()
        compose.onNodeWithText(context.getString(R.string.streak_tab_leaderboard)).performClick()

        compose.onNodeWithTag(LEADERBOARD_TAG).assertIsDisplayed()
        compose.onNodeWithText("story_lover").assertIsDisplayed()
        compose.onNodeWithText("🔥 21").assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.leaderboard_you, "ajay_reads")).assertIsDisplayed()
    }

    @Test
    fun `without a profile, the leaderboard asks for one`() {
        compose.setContent { PreviewTheme { StreakButton(StreakViewModel(repository, leaderboards)) } }

        compose.onNodeWithContentDescription(context.resources.getQuantityString(R.plurals.cd_streak, 0, 0)).performClick()
        compose.onNodeWithText(context.getString(R.string.streak_tab_leaderboard)).performClick()

        compose.onNodeWithText(context.getString(R.string.leaderboard_no_profile)).assertIsDisplayed()
    }
}
