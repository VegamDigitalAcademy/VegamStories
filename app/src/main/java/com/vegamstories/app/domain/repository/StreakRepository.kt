package com.vegamstories.app.domain.repository

import com.vegamstories.app.domain.model.ReadingStreak
import kotlinx.coroutines.flow.Flow

/** The daily reading streak, kept on the phone. */
interface StreakRepository {
    val streak: Flow<ReadingStreak>

    /**
     * A streak milestone reached but not celebrated yet (3, 7, 15 … days), or null. A streak that
     * breaks and starts again celebrates its milestones again.
     */
    val milestoneToCelebrate: Flow<Int?>

    /** [count] more pages read today; the [com.vegamstories.app.domain.model.PAGES_FOR_A_DAY]th counts the day. */
    suspend fun onPagesRead(count: Int = 1)

    /** A story read to the end: today counts. */
    suspend fun onStoryFinished()

    suspend fun onMilestoneCelebrated(milestone: Int)
}
