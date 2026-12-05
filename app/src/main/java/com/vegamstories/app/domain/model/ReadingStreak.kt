package com.vegamstories.app.domain.model

import java.util.TimeZone

/**
 * The daily reading streak (🔥): how many days in a row the reader has read. A day counts once
 * [PAGES_FOR_A_DAY] pages are read that day, or a story is finished. Days are the phone's own
 * dates, so a new day starts at midnight wherever the reader is.
 *
 * A streak not yet read today is still alive until today ends ([readToday] false, [current] as
 * of yesterday); missing a whole day starts it again from 0. [best] is never lost.
 */
data class ReadingStreak(
    val current: Int = 0,
    val best: Int = 0,
    val readToday: Boolean = false,
    /** Pages read today, towards [PAGES_FOR_A_DAY]. */
    val pagesToday: Int = 0,
    /** The last 7 days, oldest first and today last: was each one a reading day? */
    val week: List<Boolean> = List(7) { false },
    /** The last reading day (see [epochDayOf]), or null before the first. */
    val lastReadDay: Long? = null,
) {
    /** The next milestone to reach, or null past the last one. */
    val nextMilestone: Int? get() = STREAK_MILESTONES.firstOrNull { it > current }
}

/** Pages to read in a day for it to count, when no story is finished. */
const val PAGES_FOR_A_DAY = 3

/** Streak lengths celebrated with the mascot. */
val STREAK_MILESTONES = listOf(3, 7, 15, 30, 50, 100, 365)

/** The phone's date as a day number (days since 1 Jan 1970), in its own time zone. */
fun epochDayOf(millis: Long, zone: TimeZone = TimeZone.getDefault()): Long =
    Math.floorDiv(millis + zone.getOffset(millis), MILLIS_PER_DAY)

private const val MILLIS_PER_DAY = 24L * 60 * 60 * 1000

/**
 * The streak ending today (if [today] was a reading day) or yesterday (still alive today):
 * the run of reading days back from there.
 */
fun currentStreak(days: Set<Long>, today: Long): Int {
    val end = when {
        today in days -> today
        (today - 1) in days -> today - 1
        else -> return 0
    }
    var day = end
    while ((day - 1) in days) day--
    return (end - day + 1).toInt()
}

/** The first day of the streak ending today or yesterday; null when there's no streak. */
fun streakStart(days: Set<Long>, today: Long): Long? {
    val length = currentStreak(days, today)
    if (length == 0) return null
    val end = if (today in days) today else today - 1
    return end - length + 1
}

/** The highest milestone the streak has reached, or null below the first. */
fun milestoneReached(current: Int): Int? = STREAK_MILESTONES.lastOrNull { it <= current }
