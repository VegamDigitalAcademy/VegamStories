package com.vegamstories.app.testutil

import com.vegamstories.app.domain.model.ReadingStreak
import com.vegamstories.app.domain.repository.StreakRepository
import kotlinx.coroutines.flow.MutableStateFlow

/** Records what the reader reports to the streak. */
class FakeStreakRepository : StreakRepository {
    override val streak = MutableStateFlow(ReadingStreak())
    override val milestoneToCelebrate = MutableStateFlow<Int?>(null)

    var pagesRead = 0
    var storiesFinished = 0
    val celebrated = mutableListOf<Int>()

    override suspend fun onPagesRead(count: Int) {
        pagesRead += count
    }

    override suspend fun onStoryFinished() {
        storiesFinished++
    }

    override suspend fun onMilestoneCelebrated(milestone: Int) {
        celebrated += milestone
        milestoneToCelebrate.value = null
    }
}
