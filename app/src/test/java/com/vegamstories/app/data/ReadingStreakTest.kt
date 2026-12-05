package com.vegamstories.app.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.vegamstories.app.data.settings.StreakRepositoryImpl
import com.vegamstories.app.data.settings.Today
import com.vegamstories.app.domain.model.currentStreak
import com.vegamstories.app.domain.model.epochDayOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.TimeZone

/** The daily reading streak (🔥): which days count, how it grows and breaks, and its milestones. */
class ReadingStreakTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @After
    fun tearDown() = scope.cancel()

    private var day = 20_000L
    private val repository by lazy {
        StreakRepositoryImpl(
            PreferenceDataStoreFactory.create(scope = scope) { File(folder.root, "settings.preferences_pb") },
            Today { day },
        )
    }

    private suspend fun streak() = repository.streak.first()

    @Test
    fun `the run of days counts back from today, or from yesterday while today isn't read yet`() {
        assertEquals(3, currentStreak(setOf(8, 9, 10), today = 10))
        assertEquals(3, currentStreak(setOf(8, 9, 10), today = 11))
        assertEquals(0, currentStreak(setOf(8, 9, 10), today = 12))
        assertEquals(1, currentStreak(setOf(5, 10), today = 10))
        assertEquals(0, currentStreak(emptySet(), today = 10))
    }

    @Test
    fun `a day starts at the phone's own midnight`() {
        val india = TimeZone.getTimeZone("Asia/Kolkata")
        // 31 Dec 2025, 19:00 UTC is 1 Jan 2026, 00:30 in India.
        val millis = 1_767_207_600_000L
        assertEquals(epochDayOf(millis, TimeZone.getTimeZone("UTC")) + 1, epochDayOf(millis, india))
    }

    @Test
    fun `three pages count the day, two don't`() = runTest {
        repository.onPagesRead()
        repository.onPagesRead()
        assertFalse(streak().readToday)
        assertEquals(2, streak().pagesToday)

        repository.onPagesRead()
        assertTrue(streak().readToday)
        assertEquals(1, streak().current)
    }

    @Test
    fun `yesterday's pages don't carry over to today`() = runTest {
        repository.onPagesRead(2)
        day++
        repository.onPagesRead(1)

        assertEquals(1, streak().pagesToday)
        assertFalse(streak().readToday)
    }

    @Test
    fun `finishing a story counts the day`() = runTest {
        repository.onStoryFinished()

        assertTrue(streak().readToday)
        assertEquals(1, streak().current)
    }

    @Test
    fun `days in a row grow the streak, a missed day starts again, keeping the best`() = runTest {
        repeat(4) {
            repository.onStoryFinished()
            day++
        }
        // Today (day 5) not read yet: the streak is still 4 until today ends.
        assertEquals(4, streak().current)
        assertFalse(streak().readToday)
        assertEquals(listOf(false, false, true, true, true, true, false), streak().week)

        day++ // a whole day missed
        assertEquals(0, streak().current)

        repository.onStoryFinished()
        assertEquals(1, streak().current)
        assertEquals(4, streak().best)
    }

    @Test
    fun `turning the clock back counts nothing`() = runTest {
        repository.onStoryFinished()
        day -= 3
        repository.onStoryFinished()
        repository.onPagesRead(5)
        day += 3

        assertEquals(1, streak().current)
    }

    @Test
    fun `a milestone is celebrated once, and again in a new streak`() = runTest {
        repeat(2) {
            repository.onStoryFinished()
            day++
        }
        assertNull(repository.milestoneToCelebrate.first())

        repository.onStoryFinished()
        assertEquals(3, repository.milestoneToCelebrate.first())

        repository.onMilestoneCelebrated(3)
        assertNull(repository.milestoneToCelebrate.first())

        day += 5 // the streak breaks
        repeat(3) {
            repository.onStoryFinished()
            day++
        }
        assertEquals(3, repository.milestoneToCelebrate.first())
    }

    @Test
    fun `the next goal is the next milestone`() = runTest {
        repository.onStoryFinished()
        assertEquals(3, streak().nextMilestone)
    }
}
