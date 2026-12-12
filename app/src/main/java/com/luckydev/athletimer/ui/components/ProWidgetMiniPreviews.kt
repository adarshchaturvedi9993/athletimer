package com.luckydev.athletimer.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import com.luckydev.athletimer.R
import com.luckydev.athletimer.util.TimeFormatter
import com.luckydev.athletimer.widget.AthletimerWidgetCatalog
import com.luckydev.athletimer.widget.WidgetTelemetrySnapshot
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
internal fun ProWidgetMiniPreview(
    specId: String,
    snapshot: WidgetTelemetrySnapshot?
) {
    val dashboard = snapshot?.dashboard
    val rp = dashboard?.runningProgress
    val settings = snapshot?.settings
    val nf = NumberFormat.getIntegerInstance(Locale.US)

    when (specId) {
        AthletimerWidgetCatalog.ID_TODAY_SUMMARY -> {
            val distMeters = dashboard?.todayDistanceMeters?.coerceAtLeast(0) ?: 0
            val distStr = if (distMeters >= 1000) {
                stringResource(R.string.widget_preview_compact_km_format, distMeters / 1000.0)
            } else {
                stringResource(R.string.widget_preview_compact_m_format, distMeters)
            }
            val stepsPct = ((dashboard?.stepsGoalProgress ?: 0f) * 100f).roundToInt().coerceIn(0, 100)
            val distPct = ((dashboard?.distanceGoalProgress ?: 0f) * 100f).roundToInt().coerceIn(0, 100)
            FourCellMaroonMiniPreview(
                title = stringResource(R.string.widget_preview_today_summary),
                subtitle = stringResource(
                    R.string.widget_preview_runs_today_format,
                    dashboard?.todayWorkoutsCount ?: 0,
                    dashboard?.todayActiveMinutes ?: 0
                ),
                ctaText = stringResource(R.string.widget_preview_action_stats),
                cells = listOf(
                    Triple(
                        stringResource(R.string.widget_preview_today_steps),
                        nf.format(dashboard?.todaySteps ?: 0L),
                        stringResource(R.string.percent_format, stepsPct)
                    ),
                    Triple(
                        stringResource(R.string.widget_preview_today_dist),
                        distStr,
                        stringResource(R.string.percent_format, distPct)
                    ),
                    Triple(
                        stringResource(R.string.widget_preview_today_runs),
                        "${dashboard?.todayWorkoutsCount ?: 0}",
                        "${dashboard?.todayActiveMinutes ?: 0} min"
                    ),
                    Triple(
                        stringResource(R.string.widget_preview_today_cal),
                        nf.format(dashboard?.todayCaloriesKcal ?: 0),
                        stringResource(R.string.unit_kcal_short)
                    )
                )
            )
        }
        AthletimerWidgetCatalog.ID_TODAY_DISTANCE_RUNS -> {
            val kmDone = (dashboard?.todayDistanceMeters?.coerceAtLeast(0) ?: 0) / 1000.0
            val kmGoal = (settings?.dailyDistanceGoalMeters?.coerceAtLeast(500) ?: 5000) / 1000.0
            val pctFloat = (dashboard?.distanceGoalProgress ?: 0f).coerceIn(0f, 1f)
            val pctInt = (pctFloat * 100f).roundToInt().coerceIn(0, 100)
            WideCreamWidgetMiniPreview(
                title = stringResource(R.string.widget_preview_today_dist),
                subtitle = stringResource(
                    R.string.widget_preview_runs_today_format,
                    dashboard?.todayWorkoutsCount ?: 0,
                    dashboard?.todayActiveMinutes ?: 0
                ),
                heroValue = stringResource(R.string.widget_preview_compact_km_format, kmDone),
                heroTarget = stringResource(R.string.widget_preview_km_target_format, kmGoal),
                badge = stringResource(R.string.percent_format, pctInt),
                progressFraction = pctFloat,
                actionText = stringResource(R.string.widget_preview_action_run),
                showDays = false,
                footerText = stringResource(
                    R.string.widget_preview_kcal_today_footer_format,
                    nf.format(dashboard?.todayCaloriesKcal ?: 0),
                    "${nf.format(dashboard?.todaySteps ?: 0L)} steps"
                )
            )
        }
        AthletimerWidgetCatalog.ID_TODAY_STEPS_BURN -> {
            val steps = dashboard?.todaySteps ?: 0L
            val goal = settings?.dailyStepsGoal?.coerceAtLeast(1) ?: 10_000
            val prog = (dashboard?.stepsGoalProgress ?: 0f).coerceIn(0f, 1f)
            val pct = (prog * 100f).roundToInt().coerceIn(0, 100)
            val distMeters = dashboard?.todayDistanceMeters?.coerceAtLeast(0) ?: 0
            val distStr = if (distMeters >= 1000) {
                stringResource(R.string.widget_preview_compact_km_format, distMeters / 1000.0)
            } else {
                stringResource(R.string.widget_preview_compact_m_format, distMeters)
            }
            CompactTelemetryMiniPreview(
                title = stringResource(R.string.widget_preview_today_steps),
                badge = stringResource(R.string.percent_format, pct),
                eyebrow = stringResource(
                    R.string.widget_preview_runs_today_format,
                    dashboard?.todayWorkoutsCount ?: 0,
                    dashboard?.todayActiveMinutes ?: 0
                ),
                value = nf.format(steps),
                subtitle = stringResource(R.string.widget_preview_of_goal_format, nf.format(goal)),
                progress = prog,
                footer = stringResource(
                    R.string.widget_preview_kcal_today_footer_format,
                    nf.format(dashboard?.todayCaloriesKcal ?: 0),
                    distStr
                )
            )
        }
        AthletimerWidgetCatalog.ID_DAILY_STEPS -> {
            val steps = dashboard?.todaySteps ?: 0L
            val goal = settings?.dailyStepsGoal?.coerceAtLeast(1) ?: 10_000
            val prog = (dashboard?.stepsGoalProgress ?: 0f).coerceIn(0f, 1f)
            val pct = (prog * 100f).roundToInt().coerceIn(0, 100)
            CompactTelemetryMiniPreview(
                title = stringResource(R.string.widget_preview_daily_steps),
                badge = stringResource(R.string.percent_format, pct),
                eyebrow = stringResource(R.string.widget_preview_today_steps),
                value = nf.format(steps),
                subtitle = stringResource(R.string.widget_preview_of_goal_format, nf.format(goal)),
                progress = prog,
                footer = stringResource(R.string.widget_preview_7d_total_format, nf.format(dashboard?.periodSteps ?: 0L))
            )
        }
        AthletimerWidgetCatalog.ID_CALORIES_BURN -> {
            val kcal = dashboard?.todayCaloriesKcal ?: 0
            val goal = settings?.dailyCaloriesGoalKcal?.coerceAtLeast(1) ?: 500
            val prog = (dashboard?.caloriesGoalProgress ?: 0f).coerceIn(0f, 1f)
            val pct = (prog * 100f).roundToInt().coerceIn(0, 100)
            CompactTelemetryMiniPreview(
                title = stringResource(R.string.widget_preview_calories_burn),
                badge = stringResource(R.string.percent_format, pct),
                eyebrow = stringResource(R.string.widget_preview_today_kcal),
                value = kcal.toString(),
                subtitle = stringResource(R.string.widget_preview_of_kcal_goal_format, goal),
                progress = prog,
                footer = stringResource(
                    R.string.widget_preview_active_7d_format,
                    dashboard?.todayActiveMinutes ?: 0,
                    dashboard?.periodCaloriesKcal ?: 0
                )
            )
        }
        AthletimerWidgetCatalog.ID_RELATIVE_EFFORT -> {
            val effort = rp?.currentWeekEffort ?: 0
            val prev = rp?.previousWeekEffort ?: 0
            val delta = rp?.effortDeltaPercent
            val deltaStr = when {
                delta == null -> stringResource(R.string.widget_preview_weekly_load)
                delta >= 0 -> stringResource(R.string.widget_preview_delta_pos_wk_format, delta)
                else -> stringResource(R.string.widget_preview_delta_neg_wk_format, delta)
            }
            val prog = (effort / 200f).coerceIn(0f, 1f)
            CompactTelemetryMiniPreview(
                title = stringResource(R.string.widget_preview_relative_effort),
                badge = when {
                    delta == null -> stringResource(R.string.widget_preview_effort_score_badge)
                    delta >= 0 -> stringResource(R.string.widget_preview_pct_signed_format, delta)
                    else -> stringResource(R.string.percent_format, delta)
                },
                eyebrow = stringResource(R.string.widget_preview_this_week),
                value = effort.toString(),
                subtitle = deltaStr,
                progress = prog,
                footer = stringResource(R.string.widget_preview_prev_week_effort_format, prev)
            )
        }
        AthletimerWidgetCatalog.ID_ELEVATION_CLIMB -> {
            val weekElev = dashboard?.periodElevationGainMeters ?: 0
            val todayElev = dashboard?.todayElevationGainMeters ?: 0
            val prog = (weekElev / 500f).coerceIn(0f, 1f)
            CompactTelemetryMiniPreview(
                title = stringResource(R.string.widget_preview_elevation_climb),
                badge = stringResource(R.string.widget_preview_elev_plus_m_format, todayElev),
                eyebrow = stringResource(R.string.widget_preview_7d_gain),
                value = stringResource(R.string.widget_preview_elev_plus_m_format, weekElev),
                subtitle = stringResource(R.string.widget_preview_today_climbed_format, todayElev),
                progress = prog,
                footer = stringResource(R.string.widget_preview_7d_workouts_format, dashboard?.periodWorkoutsCount ?: 0)
            )
        }
        AthletimerWidgetCatalog.ID_ACHIEVEMENTS -> {
            val unlocked = rp?.unlockedAchievementsCount ?: 0
            val total = rp?.achievements?.size?.coerceAtLeast(1) ?: 8
            val prog = (unlocked.toFloat() / total).coerceIn(0f, 1f)
            val pct = (prog * 100f).roundToInt().coerceIn(0, 100)
            val nextBadge = rp?.achievements?.firstOrNull { !it.isUnlocked } ?: rp?.achievements?.lastOrNull()
            CompactTelemetryMiniPreview(
                title = stringResource(R.string.widget_preview_achievements),
                badge = stringResource(R.string.percent_format, pct),
                eyebrow = stringResource(R.string.widget_preview_unlocked_badges),
                value = stringResource(R.string.widget_preview_ratio_format, unlocked, total),
                subtitle = nextBadge?.title ?: stringResource(R.string.widget_preview_track_milestones),
                progress = prog,
                footer = nextBadge?.currentText ?: stringResource(R.string.widget_preview_badges_local_note)
            )
        }
        AthletimerWidgetCatalog.ID_WEEKLY_STREAK -> {
            val streakWks = rp?.weeklyStreakCount ?: 0
            val bestWks = rp?.longestWeeklyStreak ?: 0
            val activeMonthDays = rp?.monthDots?.count { it.isActive } ?: 0
            val prog = if (bestWks > 0) (streakWks.toFloat() / bestWks).coerceIn(0f, 1f) else 0f
            val days = rp?.currentWeek?.dailyEntries.orEmpty()
            val activeDays = BooleanArray(7) { i ->
                val entry = days.getOrNull(i)
                (entry?.runsCount ?: 0) > 0 || (entry?.distanceMeters ?: 0) > 0
            }
            val monthText = (rp?.monthLabel ?: stringResource(R.string.widget_preview_month_fallback)).uppercase()
            WideCreamWidgetMiniPreview(
                title = stringResource(R.string.widget_preview_weekly_streak),
                subtitle = stringResource(R.string.widget_preview_active_days_header_format, monthText, activeMonthDays),
                heroValue = if (streakWks == 1) {
                    stringResource(R.string.widget_preview_wk_singular_format, streakWks)
                } else {
                    stringResource(R.string.widget_preview_wk_plural_format, streakWks)
                },
                heroTarget = stringResource(R.string.widget_preview_best_streak_wks_format, bestWks),
                badge = stringResource(R.string.widget_preview_days_badge_format, activeMonthDays),
                progressFraction = prog,
                actionText = stringResource(R.string.widget_preview_action_stats),
                showDays = true,
                activeDays = activeDays
            )
        }
        AthletimerWidgetCatalog.ID_HYDRATION -> {
            val logged = snapshot?.todayHydrationMl ?: 0
            val goal = settings?.dailyHydrationGoalMl?.coerceAtLeast(500) ?: 2_500
            val prog = (logged.toFloat() / goal).coerceIn(0f, 1f)
            val pct = (prog * 100f).roundToInt().coerceIn(0, 100)
            val remaining = (goal - logged).coerceAtLeast(0)
            WideCreamWidgetMiniPreview(
                title = stringResource(R.string.widget_preview_hydration),
                subtitle = stringResource(R.string.widget_preview_today_fluid_intake),
                heroValue = stringResource(R.string.widget_preview_ml_value_format, nf.format(logged)),
                heroTarget = stringResource(R.string.widget_preview_ml_goal_format, nf.format(goal)),
                badge = stringResource(R.string.percent_format, pct),
                progressFraction = prog,
                actionText = stringResource(R.string.widget_preview_plus_500_upper),
                secondaryActionText = stringResource(R.string.widget_preview_plus_250_upper),
                showDays = false,
                footerText = if (remaining == 0) {
                    stringResource(R.string.widget_preview_hydration_goal_reached)
                } else {
                    stringResource(R.string.widget_preview_hydration_remaining_format, nf.format(remaining))
                }
            )
        }
        AthletimerWidgetCatalog.ID_RACE_PREDICTOR -> {
            val pred5k = rp?.racePredictions5k10k?.firstOrNull { it.distanceLabel == "5K" }
            val pred10k = rp?.racePredictions5k10k?.firstOrNull { it.distanceLabel == "10K" }
            val analytics = dashboard?.analyticsSummary
            val emptyPace = stringResource(R.string.empty_pace_placeholder)
            val need200 = stringResource(R.string.widget_preview_need_200m)
            val doubleDash = stringResource(R.string.double_dash_placeholder)
            FourCellMaroonMiniPreview(
                title = stringResource(R.string.widget_preview_race_predictor),
                subtitle = stringResource(R.string.widget_preview_based_on_runs_format, analytics?.totalSessions ?: 0),
                ctaText = stringResource(R.string.widget_preview_action_open),
                cells = listOf(
                    Triple(
                        stringResource(R.string.widget_preview_5k_est),
                        pred5k?.let { TimeFormatter.formatDurationCompact(it.predictedMs) } ?: emptyPace,
                        pred5k?.let { stringResource(R.string.pace_per_km_format, TimeFormatter.formatPace(it.paceSecPerKm)) } ?: need200
                    ),
                    Triple(
                        stringResource(R.string.widget_preview_10k_est),
                        pred10k?.let { TimeFormatter.formatDurationCompact(it.predictedMs) } ?: emptyPace,
                        pred10k?.let { stringResource(R.string.pace_per_km_format, TimeFormatter.formatPace(it.paceSecPerKm)) } ?: need200
                    ),
                    Triple(
                        stringResource(R.string.widget_preview_vo2max),
                        if ((analytics?.estimatedVo2Max ?: 0) > 0) "${analytics?.estimatedVo2Max}" else doubleDash,
                        stringResource(R.string.widget_preview_vo2max_unit)
                    ),
                    Triple(
                        stringResource(R.string.widget_preview_form),
                        "${analytics?.consistencyScore ?: 0}",
                        stringResource(R.string.widget_preview_form_unit)
                    )
                )
            )
        }
        AthletimerWidgetCatalog.ID_ROAD_PRS -> {
            val emptyPace = stringResource(R.string.empty_pace_placeholder)
            val bestEffortLabel = stringResource(R.string.widget_preview_best_effort)
            FourCellMaroonMiniPreview(
                title = stringResource(R.string.widget_preview_road_prs),
                subtitle = stringResource(R.string.widget_preview_total_sessions_format, snapshot?.sessions?.size ?: 0),
                ctaText = stringResource(R.string.widget_preview_action_history),
                cells = listOf(
                    Triple(stringResource(R.string.widget_preview_1k_pr), snapshot?.best1kText ?: emptyPace, stringResource(R.string.widget_preview_prorated)),
                    Triple(stringResource(R.string.widget_preview_5k_pr), snapshot?.best5kText ?: emptyPace, bestEffortLabel),
                    Triple(stringResource(R.string.widget_preview_10k_pr), snapshot?.best10kText ?: emptyPace, bestEffortLabel),
                    Triple(stringResource(R.string.widget_preview_longest), snapshot?.longestRunText ?: stringResource(R.string.widget_preview_0_m), stringResource(R.string.widget_preview_max_distance))
                )
            )
        }
        AthletimerWidgetCatalog.ID_CADENCE_SPEED -> {
            val avgPaceSecPerKm = dashboard?.avgPaceSecPerKm ?: 0
            val paceStr = if (avgPaceSecPerKm > 0) {
                TimeFormatter.formatPace(avgPaceSecPerKm)
            } else {
                stringResource(R.string.empty_pace_placeholder)
            }
            val peakSpeedKmh = dashboard?.peakSpeedKmh ?: 0f
            val peakStr = if (peakSpeedKmh > 0.1f) {
                String.format(Locale.US, "%.1f", peakSpeedKmh)
            } else {
                stringResource(R.string.widget_preview_0_0_kmh)
            }
            val avgCadenceSpm = dashboard?.avgCadenceSpm ?: 0
            val cadStr = if (avgCadenceSpm > 0) {
                "$avgCadenceSpm"
            } else {
                stringResource(R.string.double_dash_placeholder)
            }
            FourCellMaroonMiniPreview(
                title = stringResource(R.string.widget_preview_cadence_speed),
                subtitle = stringResource(R.string.widget_preview_biomechanics_sub),
                ctaText = stringResource(R.string.widget_preview_action_run),
                cells = listOf(
                    Triple(stringResource(R.string.widget_preview_avg_pace), paceStr, stringResource(R.string.widget_preview_per_km_unit)),
                    Triple(stringResource(R.string.widget_preview_top_speed), peakStr, stringResource(R.string.widget_preview_kmh_unit)),
                    Triple(stringResource(R.string.widget_preview_cadence), cadStr, stringResource(R.string.unit_spm_short)),
                    Triple(
                        stringResource(R.string.widget_preview_7d_runs),
                        "${dashboard?.periodWorkoutsCount ?: 0}",
                        stringResource(R.string.widget_preview_d_streak_format, dashboard?.activeStreakDays ?: 0)
                    )
                )
            )
        }
        AthletimerWidgetCatalog.ID_RECOVERY_VITALS -> {
            val hc = snapshot?.healthState
            val doubleDash = stringResource(R.string.double_dash_placeholder)
            val rhrBpm = hc?.latestRestingHeartRateBpm ?: 0
            val rhr = if (rhrBpm > 0) "$rhrBpm" else doubleDash
            val sleepMin = hc?.lastNightSleepMinutes ?: 0
            val sleepStr = if (sleepMin > 0) {
                stringResource(R.string.widget_preview_sleep_duration_format, sleepMin / 60, sleepMin % 60)
            } else {
                doubleDash
            }
            val avgHrBpm = hc?.todayAvgHeartRateBpm ?: 0
            val avgHr = if (avgHrBpm > 0) "$avgHrBpm" else doubleDash
            val latestWeightKg = hc?.latestWeightKg ?: 0f
            val weightStr = if (latestWeightKg > 1f) {
                String.format(Locale.US, "%.1f", latestWeightKg)
            } else {
                doubleDash
            }
            FourCellMaroonMiniPreview(
                title = stringResource(R.string.widget_preview_recovery_vitals),
                subtitle = stringResource(
                    if (hc?.hasAnyReadPermission == true) R.string.widget_preview_hc_live else R.string.widget_preview_hc_tap
                ),
                ctaText = stringResource(R.string.widget_preview_action_stats),
                cells = listOf(
                    Triple(stringResource(R.string.widget_preview_rest_hr), rhr, stringResource(R.string.unit_bpm_short)),
                    Triple(stringResource(R.string.widget_preview_sleep), sleepStr, stringResource(R.string.widget_preview_last_night)),
                    Triple(stringResource(R.string.widget_preview_avg_hr), avgHr, stringResource(R.string.widget_preview_today_bpm)),
                    Triple(stringResource(R.string.widget_preview_weight), weightStr, stringResource(R.string.unit_kg_short))
                )
            )
        }
        else -> {
            val s = snapshot?.lastSession
            if (s == null) {
                FourCellMaroonMiniPreview(
                    title = stringResource(R.string.widget_preview_latest_run),
                    subtitle = stringResource(R.string.widget_preview_no_runs_yet),
                    ctaText = stringResource(R.string.widget_preview_action_start),
                    cells = listOf(
                        Triple(stringResource(R.string.widget_preview_distance), stringResource(R.string.widget_preview_0_m), stringResource(R.string.widget_preview_ready)),
                        Triple(stringResource(R.string.widget_preview_time), stringResource(R.string.widget_preview_00_00), stringResource(R.string.widget_preview_elapsed)),
                        Triple(stringResource(R.string.widget_preview_pace), stringResource(R.string.empty_pace_placeholder), stringResource(R.string.widget_preview_per_km_unit)),
                        Triple(stringResource(R.string.widget_preview_burn), "0", stringResource(R.string.unit_kcal_short))
                    )
                )
            } else {
                val meters = AthletimerWidgetCatalog.effectiveMeters(s)
                val distStr = if (meters >= 1000) {
                    stringResource(R.string.widget_preview_compact_km_format, meters / 1000.0)
                } else {
                    stringResource(R.string.widget_preview_compact_m_format, meters)
                }
                val timeStr = TimeFormatter.formatDurationCompact(s.elapsedTimeMs)
                val paceStr = if (s.avgPaceSecPerKm > 0) {
                    TimeFormatter.formatPace(s.avgPaceSecPerKm)
                } else {
                    stringResource(R.string.empty_pace_placeholder)
                }
                val cal = s.caloriesKcal.coerceAtLeast(((meters / 1000.0) * 65).roundToInt())
                val locale = LocalLocale.current.platformLocale
                val dateStr = SimpleDateFormat("MMM d · HH:mm", locale).format(Date(s.sessionTimestamp))
                FourCellMaroonMiniPreview(
                    title = stringResource(R.string.widget_preview_latest_code_format, s.distance.code),
                    subtitle = dateStr.uppercase(),
                    ctaText = stringResource(R.string.widget_preview_action_open),
                    cells = listOf(
                        Triple(
                            stringResource(R.string.widget_preview_distance),
                            distStr,
                            stringResource(if (snapshot.lastSessionIsPersonalBest) R.string.widget_preview_pr_bang else R.string.widget_preview_recorded)
                        ),
                        Triple(stringResource(R.string.widget_preview_duration), timeStr, stringResource(R.string.widget_preview_elapsed)),
                        Triple(stringResource(R.string.widget_preview_avg_pace), paceStr, stringResource(R.string.widget_preview_per_km_unit)),
                        Triple(
                            stringResource(R.string.widget_preview_energy),
                            "$cal",
                            stringResource(R.string.widget_preview_elev_plus_compact_format, s.elevationGainMeters)
                        )
                    )
                )
            }
        }
    }
}
