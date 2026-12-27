package com.tempo.app.planner

data class PlannedBlock(
    val id: String,
    val title: String,
    val startMinute: Int,
    val durationMinutes: Int,
    val fixed: Boolean
) {
    val endMinute: Int get() = startMinute + durationMinutes
}

data class ScheduledBlock(
    val source: PlannedBlock,
    val startMinute: Int
) {
    val endMinute: Int get() = startMinute + source.durationMinutes
}
