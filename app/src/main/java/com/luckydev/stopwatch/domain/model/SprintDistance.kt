package com.luckydev.stopwatch.domain.model

enum class SprintDistance(
    val code: String,
    val title: String,
    val description: String,
    val isGpsTracked: Boolean = false
) {
    D100M(code = "100M", title = "100M SPRINT", description = "Short Sprint"),
    D200M(code = "200M", title = "200M SPRINT", description = "Speed Endurance"),
    D400M(code = "400M", title = "400M SPRINT", description = "Long Sprint"),
    CUSTOM(
        code = "CUSTOM",
        title = "TARGET RUN",
        description = "Distance & Time Goal",
        isGpsTracked = true
    ),
    LONG_RUN(
        code = "LONG",
        title = "LONG RUN",
        description = "GPS Route & Pace",
        isGpsTracked = true
    );

    val supportsStartSequence: Boolean
        get() = this != LONG_RUN

    companion object {
        val sprintDistances: List<SprintDistance> = listOf(D100M, D200M, D400M)

        fun fromCode(code: String?): SprintDistance {
            return entries.firstOrNull { it.code == code } ?: D100M
        }
    }
}
