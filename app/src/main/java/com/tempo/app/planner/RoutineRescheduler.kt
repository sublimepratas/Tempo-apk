package com.tempo.app.planner

/**
 * Initial scheduling policy:
 * - preserves the remaining duration of each flexible activity;
 * - never moves fixed blocks;
 * - shifts flexible blocks forward to the next available gap;
 * - bedtime is a soft boundary and overflow is reported.
 *
 * Times are minutes from local midnight. Overnight schedules and date/time-zone
 * transitions need dedicated handling before production use.
 */
class RoutineRescheduler {
    data class Result(
        val blocks: List<ScheduledBlock>,
        val bedtimeOverflowMinutes: Int
    )

    fun reschedule(
        blocks: List<PlannedBlock>,
        nowMinute: Int,
        bedtimeMinute: Int
    ): Result {
        val fixed = blocks.filter { it.fixed }.sortedBy { it.startMinute }
        val flexible = blocks.filterNot { it.fixed }.sortedBy { it.startMinute }
        val placed = mutableListOf<ScheduledBlock>()

        fixed.forEach { placed += ScheduledBlock(it, it.startMinute) }

        flexible.forEach { block ->
            var candidate = maxOf(block.startMinute, nowMinute)
            while (true) {
                val conflict = placed
                    .filter { candidate < it.endMinute && candidate + block.durationMinutes > it.startMinute }
                    .minByOrNull { it.endMinute }
                if (conflict == null) break
                candidate = conflict.endMinute
            }
            placed += ScheduledBlock(block, candidate)
        }

        val ordered = placed.sortedBy { it.startMinute }
        val lastEnd = ordered.maxOfOrNull { it.endMinute } ?: nowMinute
        return Result(ordered, (lastEnd - bedtimeMinute).coerceAtLeast(0))
    }
}
