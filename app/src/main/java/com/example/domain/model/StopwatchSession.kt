package com.example.domain.model

data class StopwatchSession(
    val id: Long = 0,
    val distance: SprintDistance,
    val elapsedTimeMs: Long,
    val sessionDate: String,
    val sessionTimestamp: Long,
    val notes: String? = null,
    val createdAt: Long
)
