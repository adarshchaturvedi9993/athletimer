package com.luckydev.athletimer.domain.model

data class TrainingDayEntry(
    val dayLetter: String,
    val dateIso: String,
    val shortDateLabel: String,
    val distanceMeters: Int,
    val durationMs: Long,
    val caloriesKcal: Int,
    val elevationGainMeters: Int,
    val relativeEffort: Int,
    val runsCount: Int,
    val isToday: Boolean,
    val isFuture: Boolean
)

data class WeeklyProgressPoint(
    val weekIndex: Int, // 0 = oldest (11 weeks ago), 11 = current week
    val weekStartMs: Long,
    val weekEndMs: Long,
    val rangeLabel: String,
    val shortRangeLabel: String,
    val monthTag: String?,
    val distanceMeters: Long,
    val durationMs: Long,
    val elevationGainMeters: Int,
    val caloriesKcal: Int,
    val avgPaceSecPerKm: Int,
    val runsCount: Int,
    val relativeEffort: Int,
    val dailyEntries: List<TrainingDayEntry>
)

data class MonthCalendarDot(
    val dayOfMonth: Int,
    val isActive: Boolean,
    val isToday: Boolean,
    val isFuture: Boolean
)

data class DistanceRacePrediction(
    val distanceLabel: String, // "5K", "10K"
    val distanceMeters: Int,
    val predictedMs: Long,
    val paceSecPerKm: Int,
    val deltaFromBaselineMs: Long? // positive = faster improvement (green down arrow), negative = slower
)

data class BestEffortEntry(
    val id: String,
    val title: String,
    val badgeCode: String, // "PR", "2", "100", "200", "400", "MAX"
    val isGoldPr: Boolean,
    val achievedTimestampMs: Long,
    val dateLabel: String,
    val formattedValue: String,
    val distanceMeters: Int,
    val sessionId: Long
)

data class RunningAchievement(
    val id: String,
    val title: String,
    val subtitle: String,
    val badgeShort: String,
    val currentText: String,
    val progressFraction: Float,
    val isUnlocked: Boolean,
    val unlockedTimestampMs: Long? = null
)

data class RunningProgressSummary(
    val weeklyPoints12W: List<WeeklyProgressPoint> = emptyList(),
    val currentWeek: WeeklyProgressPoint? = null,
    val previousWeek: WeeklyProgressPoint? = null,
    val weeklyStreakCount: Int = 0,
    val longestWeeklyStreak: Int = 0,
    val monthLabel: String = "This month",
    val monthLeadingBlanks: Int = 0,
    val monthDots: List<MonthCalendarDot> = emptyList(),
    val racePredictions5k10k: List<DistanceRacePrediction> = emptyList(),
    val bestEfforts: List<BestEffortEntry> = emptyList(),
    val weeklyRunsCompleted: Int = 0,
    val weeklyRunsGoal: Int = 4,
    val weeklyRunsProgress: Float = 0f,
    val weeklyDistanceMeters: Long = 0L,
    val weeklyDistanceGoalMeters: Int = 20_000,
    val weeklyDistanceProgress: Float = 0f,
    val currentWeekEffort: Int = 0,
    val previousWeekEffort: Int = 0,
    val effortDeltaPercent: Int? = null,
    val distanceDeltaPercent: Int? = null,
    val achievements: List<RunningAchievement> = emptyList(),
    val unlockedAchievementsCount: Int = 0
)
