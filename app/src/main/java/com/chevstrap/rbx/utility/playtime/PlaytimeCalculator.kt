package com.chevstrap.rbx.utility.playtime

/**
 * One completed (or still running) play session. Pure data so it can be aggregated in unit tests.
 */
data class PlaySession(
    val placeId: Long,
    val universeId: Long,
    val name: String,
    val creator: String,
    val startedAt: Long,
    val endedAt: Long
) {
    val durationMillis: Long
        get() = (endedAt - startedAt).coerceAtLeast(0L)

    val isActive: Boolean
        get() = endedAt <= 0L
}

data class ExperiencePlaytime(
    val key: String,
    val placeId: Long,
    val universeId: Long,
    val name: String,
    val creator: String,
    val totalMillis: Long,
    val sessionCount: Int
)

data class PlaytimeSummary(
    val totalMillis: Long,
    val sessionCount: Int,
    val experiences: List<ExperiencePlaytime>,
    val recentSessions: List<PlaySession>,
    val dailyStreak: Int,
    val longestDailyStreak: Int
)

object PlaytimeCalculator {

    private const val DAY_MILLIS = 24L * 60L * 60L * 1000L

    fun dayKey(millis: Long): Long = Math.floorDiv(millis, DAY_MILLIS)

    fun summarize(
        sessions: List<PlaySession>,
        now: Long,
        recentLimit: Int = 20
    ): PlaytimeSummary {
        val completed = sessions.filter { it.endedAt > it.startedAt }
        val total = completed.sumOf { it.durationMillis }

        val experiences = completed
            .groupBy { if (it.universeId != 0L) "u:${it.universeId}" else "p:${it.placeId}" }
            .map { (key, group) ->
                val first = group.first()
                ExperiencePlaytime(
                    key = key,
                    placeId = first.placeId,
                    universeId = first.universeId,
                    name = group.firstOrNull { it.name.isNotBlank() }?.name.orEmpty(),
                    creator = group.firstOrNull { it.creator.isNotBlank() }?.creator.orEmpty(),
                    totalMillis = group.sumOf { it.durationMillis },
                    sessionCount = group.size
                )
            }
            .sortedByDescending { it.totalMillis }

        val days = completed.map { dayKey(it.startedAt) }.toSortedSet()
        val streak = dailyStreak(days, now)

        return PlaytimeSummary(
            totalMillis = total,
            sessionCount = completed.size,
            experiences = experiences,
            recentSessions = completed.sortedByDescending { it.startedAt }.take(recentLimit),
            dailyStreak = streak.current,
            longestDailyStreak = streak.longest
        )
    }

    data class Streak(val current: Int, val longest: Int)

    fun dailyStreak(days: Set<Long>, now: Long): Streak {
        if (days.isEmpty()) return Streak(0, 0)

        val sorted = days.sorted()
        var longest = 1
        var run = 1
        for (index in 1 until sorted.size) {
            if (sorted[index] == sorted[index - 1] + 1L) {
                run++
            } else if (sorted[index] != sorted[index - 1]) {
                run = 1
            }
            if (run > longest) longest = run
        }

        val today = dayKey(now)
        val daySet = sorted.toHashSet()
        var cursor = when {
            daySet.contains(today) -> today
            daySet.contains(today - 1L) -> today - 1L
            else -> return Streak(0, longest)
        }
        var current = 0
        while (daySet.contains(cursor)) {
            current++
            cursor--
        }
        return Streak(current, longest)
    }

    fun formatDuration(millis: Long): String {
        val totalMinutes = (millis / 60_000L).coerceAtLeast(0L)
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return when {
            hours > 0L -> "${hours}h ${minutes}m"
            totalMinutes > 0L -> "${totalMinutes}m"
            else -> "<1m"
        }
    }
}
