package com.vegamstories.app.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.vegamstories.app.core.logging.AppLogger
import com.vegamstories.app.domain.model.PAGES_FOR_A_DAY
import com.vegamstories.app.domain.model.ReadingStreak
import com.vegamstories.app.domain.model.currentStreak
import com.vegamstories.app.domain.model.epochDayOf
import com.vegamstories.app.domain.model.milestoneReached
import com.vegamstories.app.domain.model.streakStart
import com.vegamstories.app.domain.repository.StreakRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "StreakRepository"

/** Today, as a day number: see [epochDayOf]. Swapped in tests. */
fun interface Today {
    fun epochDay(): Long
}

class SystemToday @Inject constructor() : Today {
    override fun epochDay(): Long = epochDayOf(System.currentTimeMillis())
}

/**
 * The streak in the app's settings file: the reading days (the last [KEEP_DAYS] only; a longer
 * streak is carried on by [BEST] and the days kept), today's page count, and the milestone last
 * celebrated with the streak it belonged to.
 *
 * A phone clock set back to before the last reading day counts nothing, so turning the clock back
 * and forth can't fill in days.
 */
@Singleton
class StreakRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val today: Today,
) : StreakRepository {

    private val log = AppLogger(TAG)

    private val prefs: Flow<Preferences> = dataStore.data
        .catch { e ->
            if (e is IOException) {
                log.w("$TAG: Settings file couldn't be read; no streak shown", e)
                emit(emptyPreferences())
            } else {
                throw e
            }
        }

    override val streak: Flow<ReadingStreak> = prefs
        .map { it.toStreak(today.epochDay()) }
        .distinctUntilChanged()

    override val milestoneToCelebrate: Flow<Int?> = prefs
        .map { p ->
            val day = today.epochDay()
            val days = p.days()
            val reached = milestoneReached(currentStreak(days, day)) ?: return@map null
            // The milestone celebrated belongs to a streak: a new streak celebrates afresh.
            val celebrated = if (p[MILESTONE_STREAK_START] == streakStart(days, day)) p[MILESTONE] ?: 0 else 0
            reached.takeIf { it > celebrated }
        }
        .distinctUntilChanged()

    override suspend fun onPagesRead(count: Int) {
        if (count <= 0) return
        dataStore.edit { p ->
            val day = today.epochDay()
            if (day < (p.days().maxOrNull() ?: Long.MIN_VALUE)) return@edit
            val pages = (if (p[PAGES_DAY] == day) p[PAGES] ?: 0 else 0) + count
            p[PAGES_DAY] = day
            p[PAGES] = pages
            if (pages >= PAGES_FOR_A_DAY) p.addDay(day, "$pages pages read")
        }
    }

    override suspend fun onStoryFinished() {
        dataStore.edit { p ->
            val day = today.epochDay()
            if (day < (p.days().maxOrNull() ?: Long.MIN_VALUE)) return@edit
            p.addDay(day, "a story finished")
        }
    }

    override suspend fun onMilestoneCelebrated(milestone: Int) {
        dataStore.edit { p ->
            val day = today.epochDay()
            p[MILESTONE] = milestone
            streakStart(p.days(), day)?.let { p[MILESTONE_STREAK_START] = it }
        }
        log.i("$TAG: Milestone celebrated: $milestone days")
    }

    private fun MutablePreferences.addDay(day: Long, why: String) {
        val days = days()
        if (day in days) return
        val kept = (days + day).filter { it > day - KEEP_DAYS }.toSet()
        this[DAYS] = kept.map(Long::toString).toSet()
        val current = currentStreak(kept, day)
        if (current > (this[BEST] ?: 0)) this[BEST] = current
        log.i("$TAG: Today counts ($why): streak $current")
    }

    private fun Preferences.days(): Set<Long> = this[DAYS].orEmpty().mapNotNull(String::toLongOrNull).toSet()

    private fun Preferences.toStreak(day: Long): ReadingStreak {
        val days = days()
        val current = currentStreak(days, day)
        return ReadingStreak(
            current = current,
            best = maxOf(this[BEST] ?: 0, current),
            readToday = day in days,
            pagesToday = if (this[PAGES_DAY] == day) this[PAGES] ?: 0 else 0,
            week = (6 downTo 0).map { (day - it) in days },
            lastReadDay = days.maxOrNull(),
        )
    }

    private companion object {
        /** Days kept: enough to show the week and carry any streak on. */
        const val KEEP_DAYS = 400L
        val DAYS = stringSetPreferencesKey("streak_days")
        val BEST = intPreferencesKey("streak_best")
        val PAGES_DAY = longPreferencesKey("streak_pages_day")
        val PAGES = intPreferencesKey("streak_pages")
        val MILESTONE = intPreferencesKey("streak_milestone")
        val MILESTONE_STREAK_START = longPreferencesKey("streak_milestone_start")
    }
}
