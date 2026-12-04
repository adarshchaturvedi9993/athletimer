package com.example.domain.model

enum class SprintDistance(
    val code: String,
    val title: String,
    val description: String
) {
    D100M(code = "100M", title = "100M SPRINT", description = "Short Sprint"),
    D200M(code = "200M", title = "200M SPRINT", description = "Speed Endurance"),
    D400M(code = "400M", title = "400M SPRINT", description = "Long Sprint");

    companion object {
        fun fromCode(code: String?): SprintDistance {
            return entries.firstOrNull { it.code == code } ?: D100M
        }
    }
}
