package com.luckydev.deltarun

import androidx.compose.ui.geometry.Offset
import com.luckydev.deltarun.ads.AdShowRules
import com.luckydev.deltarun.config.DefaultFeatureFlagsProvider
import com.luckydev.deltarun.config.FeatureFlags
import com.luckydev.deltarun.config.FeatureFlagsProvider
import com.luckydev.deltarun.domain.model.GpsRunTelemetry
import com.luckydev.deltarun.domain.model.SprintDistance
import com.luckydev.deltarun.domain.model.StopwatchSession
import com.luckydev.deltarun.engine.StopwatchSessionLogic
import com.luckydev.deltarun.ui.StopwatchUiState
import com.luckydev.deltarun.ui.components.ActiveSide
import com.luckydev.deltarun.ui.components.AvatarRenderLayer
import com.luckydev.deltarun.ui.components.ExerciseAnimType
import com.luckydev.deltarun.ui.components.HumanAnatomyGeometry
import com.luckydev.deltarun.ui.components.computeHumanPose
import com.luckydev.deltarun.widget.DeltaRunWidgetCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FeatureFlagsAndSplitLogicTest {

    private class FakeFeatureFlagsProvider(
        override var enableHumanAnatomyRenderer: Boolean = DefaultFeatureFlagsProvider.enableHumanAnatomyRenderer,
        override var enable3DMapView: Boolean = DefaultFeatureFlagsProvider.enable3DMapView,
        override var enableBannerAds: Boolean = DefaultFeatureFlagsProvider.enableBannerAds,
        override var enablePostRunInterstitialAds: Boolean = DefaultFeatureFlagsProvider.enablePostRunInterstitialAds,
        override var enableRewardedAds: Boolean = DefaultFeatureFlagsProvider.enableRewardedAds,
        override var enableAppOpenAds: Boolean = DefaultFeatureFlagsProvider.enableAppOpenAds,
        override var enableRewardedInterstitialAds: Boolean = DefaultFeatureFlagsProvider.enableRewardedInterstitialAds,
        override var enableNativeAds: Boolean = DefaultFeatureFlagsProvider.enableNativeAds,
        override var preferRewardedOnRunCompleted: Boolean = DefaultFeatureFlagsProvider.preferRewardedOnRunCompleted,
        override var enableWidgetTodaySummary: Boolean = DefaultFeatureFlagsProvider.enableWidgetTodaySummary,
        override var enableWidgetTodayDistanceRuns: Boolean = DefaultFeatureFlagsProvider.enableWidgetTodayDistanceRuns,
        override var enableWidgetTodayStepsBurn: Boolean = DefaultFeatureFlagsProvider.enableWidgetTodayStepsBurn,
        override var enableWidgetDailySteps: Boolean = DefaultFeatureFlagsProvider.enableWidgetDailySteps,
        override var enableWidgetCaloriesBurn: Boolean = DefaultFeatureFlagsProvider.enableWidgetCaloriesBurn,
        override var enableWidgetRelativeEffort: Boolean = DefaultFeatureFlagsProvider.enableWidgetRelativeEffort,
        override var enableWidgetElevationClimb: Boolean = DefaultFeatureFlagsProvider.enableWidgetElevationClimb,
        override var enableWidgetAchievements: Boolean = DefaultFeatureFlagsProvider.enableWidgetAchievements,
        override var enableWidgetRacePredictor: Boolean = DefaultFeatureFlagsProvider.enableWidgetRacePredictor,
        override var enableWidgetWeeklyStreak: Boolean = DefaultFeatureFlagsProvider.enableWidgetWeeklyStreak,
        override var enableWidgetRoadPrs: Boolean = DefaultFeatureFlagsProvider.enableWidgetRoadPrs,
        override var enableWidgetCadenceSpeed: Boolean = DefaultFeatureFlagsProvider.enableWidgetCadenceSpeed,
        override var enableWidgetHydration: Boolean = DefaultFeatureFlagsProvider.enableWidgetHydration,
        override var enableWidgetRecoveryVitals: Boolean = DefaultFeatureFlagsProvider.enableWidgetRecoveryVitals,
        override var enableWidgetLastRun: Boolean = DefaultFeatureFlagsProvider.enableWidgetLastRun
    ) : FeatureFlagsProvider {
        fun enableAll() {
            enableHumanAnatomyRenderer = true
            enable3DMapView = true
            enableBannerAds = true
            enablePostRunInterstitialAds = true
            enableRewardedAds = true
            enableAppOpenAds = true
            enableRewardedInterstitialAds = true
            enableNativeAds = true
            preferRewardedOnRunCompleted = true
            enableWidgetTodaySummary = true
            enableWidgetTodayDistanceRuns = true
            enableWidgetTodayStepsBurn = true
            enableWidgetDailySteps = true
            enableWidgetCaloriesBurn = true
            enableWidgetRelativeEffort = true
            enableWidgetElevationClimb = true
            enableWidgetAchievements = true
            enableWidgetRacePredictor = true
            enableWidgetWeeklyStreak = true
            enableWidgetRoadPrs = true
            enableWidgetCadenceSpeed = true
            enableWidgetHydration = true
            enableWidgetRecoveryVitals = true
            enableWidgetLastRun = true
        }
    }

    @Test
    fun `feature flags default ad setup enables banner interstitial rewarded app open and native`() {
        assertTrue(FeatureFlags.enableHumanAnatomyRenderer)
        assertTrue(FeatureFlags.enable3DMapView)

        assertTrue(FeatureFlags.enableBannerAds)
        assertTrue(FeatureFlags.enablePostRunInterstitialAds)
        assertTrue(FeatureFlags.enableRewardedAds)
        assertTrue(FeatureFlags.enableAppOpenAds)
        assertTrue(FeatureFlags.enableNativeAds)

        assertFalse(FeatureFlags.enableRewardedInterstitialAds)
        assertFalse(FeatureFlags.preferRewardedOnRunCompleted)

        val defaultProvider: FeatureFlagsProvider = DefaultFeatureFlagsProvider
        assertEquals(FeatureFlags.enableBannerAds, defaultProvider.enableBannerAds)
        assertEquals(FeatureFlags.enableAppOpenAds, defaultProvider.enableAppOpenAds)
        assertEquals(FeatureFlags.enableNativeAds, defaultProvider.enableNativeAds)

        val fakeFlags = FakeFeatureFlagsProvider().apply { enableAll() }
        assertTrue(fakeFlags.enableAppOpenAds)
        assertTrue(fakeFlags.enableRewardedInterstitialAds)
        assertTrue(fakeFlags.enableNativeAds)
        assertTrue(fakeFlags.preferRewardedOnRunCompleted)
    }

    @Test
    fun `feature flags toggle each of the 15 pro widgets individually without removing catalog entries`() {
        val fakeFlags = FakeFeatureFlagsProvider()
        assertEquals(19, DeltaRunWidgetCatalog.allWidgets.size)
        assertEquals(4, DeltaRunWidgetCatalog.freeWidgets.size)
        assertEquals(15, DeltaRunWidgetCatalog.proWidgets.size)
        assertEquals(15, DeltaRunWidgetCatalog.enabledProWidgets(fakeFlags).size)

        val toggles: List<Pair<String, (Boolean) -> Unit>> = listOf(
            DeltaRunWidgetCatalog.ID_TODAY_SUMMARY to { fakeFlags.enableWidgetTodaySummary = it },
            DeltaRunWidgetCatalog.ID_TODAY_DISTANCE_RUNS to { fakeFlags.enableWidgetTodayDistanceRuns = it },
            DeltaRunWidgetCatalog.ID_TODAY_STEPS_BURN to { fakeFlags.enableWidgetTodayStepsBurn = it },
            DeltaRunWidgetCatalog.ID_DAILY_STEPS to { fakeFlags.enableWidgetDailySteps = it },
            DeltaRunWidgetCatalog.ID_CALORIES_BURN to { fakeFlags.enableWidgetCaloriesBurn = it },
            DeltaRunWidgetCatalog.ID_RELATIVE_EFFORT to { fakeFlags.enableWidgetRelativeEffort = it },
            DeltaRunWidgetCatalog.ID_ELEVATION_CLIMB to { fakeFlags.enableWidgetElevationClimb = it },
            DeltaRunWidgetCatalog.ID_ACHIEVEMENTS to { fakeFlags.enableWidgetAchievements = it },
            DeltaRunWidgetCatalog.ID_RACE_PREDICTOR to { fakeFlags.enableWidgetRacePredictor = it },
            DeltaRunWidgetCatalog.ID_WEEKLY_STREAK to { fakeFlags.enableWidgetWeeklyStreak = it },
            DeltaRunWidgetCatalog.ID_ROAD_PRS to { fakeFlags.enableWidgetRoadPrs = it },
            DeltaRunWidgetCatalog.ID_CADENCE_SPEED to { fakeFlags.enableWidgetCadenceSpeed = it },
            DeltaRunWidgetCatalog.ID_HYDRATION to { fakeFlags.enableWidgetHydration = it },
            DeltaRunWidgetCatalog.ID_RECOVERY_VITALS to { fakeFlags.enableWidgetRecoveryVitals = it },
            DeltaRunWidgetCatalog.ID_LAST_RUN to { fakeFlags.enableWidgetLastRun = it }
        )

        toggles.forEach { (id, setter) ->
            setter(false)
            assertFalse(fakeFlags.isWidgetEnabled(id))
            assertEquals(14, DeltaRunWidgetCatalog.enabledProWidgets(fakeFlags).size)
            assertTrue(DeltaRunWidgetCatalog.enabledProWidgets(fakeFlags).none { it.id == id })

            setter(true)
            assertTrue(fakeFlags.isWidgetEnabled(id))
            assertEquals(15, DeltaRunWidgetCatalog.enabledProWidgets(fakeFlags).size)
        }

        // Free widgets always remain enabled
        DeltaRunWidgetCatalog.freeWidgets.forEach { freeSpec ->
            assertTrue(fakeFlags.isWidgetEnabled(freeSpec.id))
        }
        assertEquals(19, DeltaRunWidgetCatalog.allWidgets.size)
        assertEquals(4, DeltaRunWidgetCatalog.freeWidgets.size)
        assertEquals(15, DeltaRunWidgetCatalog.proWidgets.size)
    }

    @Test
    fun `ad show rules enforce defaults cooldowns focus mode and no-ads-during-a-run`() {
        val fakeFlags = FakeFeatureFlagsProvider()
        var runActive = false
        val rules = AdShowRules(
            featureFlags = fakeFlags,
            shouldBlockInterruptiveAd = { runActive }
        )

        val now = 1_000_000L

        // With default FeatureFlags: app open, interstitial, and rewarded are on; rewarded interstitial is off
        assertTrue(rules.canShowAppOpen(nowMs = now, isShowingFullScreenAd = false, isConsentFlowInProgress = false))
        assertFalse(rules.canShowRewardedInterstitial(isShowingFullScreenAd = false, isWaitingForFullScreenLoad = false))
        assertTrue(rules.canShowInterstitialAfterRun(nowMs = now, isShowingFullScreenAd = false, isConsentFlowInProgress = false))
        assertTrue(rules.canShowRewardedForUnlock(isShowingFullScreenAd = false, isWaitingForFullScreenLoad = false))
        assertTrue(rules.canShowAutoRunAd(runElapsedMs = 10_000L, nowMs = now))

        // Runs shorter than MIN_ELAPSED_FOR_POST_RUN_AD_MS skip auto post-run ads
        assertFalse(rules.canShowAutoRunAd(runElapsedMs = AdShowRules.MIN_ELAPSED_FOR_POST_RUN_AD_MS - 1L, nowMs = now))

        // No-ads-during-a-run blocks interruptive ads cleanly
        runActive = true
        assertFalse(rules.canShowAppOpen(nowMs = now, isShowingFullScreenAd = false, isConsentFlowInProgress = false))
        assertFalse(rules.canShowInterstitialAfterRun(nowMs = now, isShowingFullScreenAd = false, isConsentFlowInProgress = false))
        assertFalse(rules.canShowAutoRunAd(runElapsedMs = 10_000L, nowMs = now))
        runActive = false

        // Turn on all flags -> RewardedInterstitial also becomes eligible
        fakeFlags.enableAll()
        assertTrue(rules.canShowAppOpen(nowMs = now, isShowingFullScreenAd = false, isConsentFlowInProgress = false))
        assertTrue(rules.canShowRewardedInterstitial(isShowingFullScreenAd = false, isWaitingForFullScreenLoad = false))

        // Cooldown enforcement
        rules.recordInterstitialShown(now)
        assertFalse(
            rules.canShowInterstitialAfterRun(
                nowMs = now + AdShowRules.INTERSTITIAL_COOLDOWN_MS - 1L,
                isShowingFullScreenAd = false,
                isConsentFlowInProgress = false
            )
        )
        assertTrue(
            rules.canShowInterstitialAfterRun(
                nowMs = now + AdShowRules.INTERSTITIAL_COOLDOWN_MS,
                isShowingFullScreenAd = false,
                isConsentFlowInProgress = false
            )
        )

        rules.recordAppOpenShown(now)
        assertFalse(
            rules.canShowAppOpen(
                nowMs = now + AdShowRules.APP_OPEN_COOLDOWN_MS - 1L,
                isShowingFullScreenAd = false,
                isConsentFlowInProgress = false
            )
        )
        assertTrue(
            rules.canShowAppOpen(
                nowMs = now + AdShowRules.APP_OPEN_COOLDOWN_MS,
                isShowingFullScreenAd = false,
                isConsentFlowInProgress = false
            )
        )

        // Focus mode suppresses interruptive ads for 15 minutes
        rules.grantFocusWindow(minutes = 15, nowMs = now)
        assertTrue(rules.isAdFreeFocusActive(now + 60_000L))
        assertEquals(14, rules.remainingFocusMinutes(now + 60_000L))
        assertFalse(rules.canShowAutoRunAd(runElapsedMs = 20_000L, nowMs = now + 60_000L))
        assertFalse(rules.canShowAppOpen(nowMs = now + 60_000L, isShowingFullScreenAd = false, isConsentFlowInProgress = false))

        rules.resetCooldownsAndFocus()
        assertFalse(rules.isAdFreeFocusActive(now))
        assertTrue(rules.canShowAutoRunAd(runElapsedMs = 20_000L, nowMs = now))
    }

    @Test
    fun `stopwatch session logic evaluates gps mode auto-pause milestones and personal bests`() {
        assertTrue(StopwatchSessionLogic.isGpsEnabledFor(SprintDistance.LONG_RUN, customGpsEnabled = false))
        assertTrue(StopwatchSessionLogic.isGpsEnabledFor(SprintDistance.CUSTOM, customGpsEnabled = true))
        assertFalse(StopwatchSessionLogic.isGpsEnabledFor(SprintDistance.CUSTOM, customGpsEnabled = false))
        assertFalse(StopwatchSessionLogic.isGpsEnabledFor(SprintDistance.D100M, customGpsEnabled = true))

        val ui = StopwatchUiState(
            selectedDistance = SprintDistance.CUSTOM,
            customTargetMeters = 500,
            customGpsEnabled = true
        )
        val idleTelemetry = GpsRunTelemetry(
            hasFix = true,
            exactMeters = 480,
            exactDistanceCm = 48_000L,
            stationaryDurationMs = StopwatchSessionLogic.AUTO_PAUSE_THRESHOLD_MS
        )
        assertTrue(
            StopwatchSessionLogic.shouldTriggerAutoPause(
                autoPauseEnabled = true,
                ui = ui,
                elapsedRunMs = 20_000L,
                telemetry = idleTelemetry,
                hasMotionSensor = true
            )
        )
        assertFalse(StopwatchSessionLogic.isCustomTargetReached(SprintDistance.CUSTOM, ui, idleTelemetry))

        val reachedTelemetry = idleTelemetry.copy(exactMeters = 500, exactDistanceCm = 50_000L)
        assertTrue(StopwatchSessionLogic.isCustomTargetReached(SprintDistance.CUSTOM, ui, reachedTelemetry))

        assertEquals(2, StopwatchSessionLogic.findNewAnnouncedKm(SprintDistance.LONG_RUN, exactMeters = 2015, lastAnnouncedKm = 1))
        assertNull(StopwatchSessionLogic.findNewAnnouncedKm(SprintDistance.LONG_RUN, exactMeters = 1990, lastAnnouncedKm = 1))

        val best100 = StopwatchSession(
            id = 1L,
            distance = SprintDistance.D100M,
            elapsedTimeMs = 11_500L,
            sessionDate = "2026-12-10",
            sessionTimestamp = 1_000L,
            createdAt = 1_000L
        )
        assertTrue(
            StopwatchSessionLogic.evaluateIsNewPersonalBest(
                distance = SprintDistance.D100M,
                useGps = false,
                targetMetersToSave = 0,
                finalMs = 11_200L,
                finalCm = 0L,
                previousBest = best100,
                allSessions = listOf(best100)
            )
        )
        assertFalse(
            StopwatchSessionLogic.evaluateIsNewPersonalBest(
                distance = SprintDistance.D100M,
                useGps = false,
                targetMetersToSave = 0,
                finalMs = 11_800L,
                finalCm = 0L,
                previousBest = best100,
                allSessions = listOf(best100)
            )
        )
    }

    @Test
    fun `human anatomy geometry sorts layers by depth and computes shading deterministically`() {
        val near = HumanAnatomyGeometry.computeLimbSkinPalette(0.8f)
        val far = HumanAnatomyGeometry.computeLimbSkinPalette(-0.8f)
        assertTrue(near.isNearLayer)
        assertFalse(far.isNearLayer)
        assertTrue(near.depthLum > far.depthLum)

        assertEquals(0f, HumanAnatomyGeometry.computeBlinkFactor(1.0f), 0.001f)
        assertTrue(HumanAnatomyGeometry.computeBlinkFactor(5.93f) > 0.8f)

        val pose = computeHumanPose(
            type = ExerciseAnimType.HIGH_KNEE_MARCH,
            phase = 0.25f,
            activeSide = ActiveSide.RIGHT,
            cx = 200f,
            groundY = 360f,
            unit = 90f,
            cameraYawDeg = 90f
        )
        val layers = mutableListOf<Pair<AvatarRenderLayer, Float>>()
        HumanAnatomyGeometry.sortAvatarLayers(pose, includeProp = false, out = layers)
        assertEquals(6, layers.size)
        for (i in 0 until layers.lastIndex) {
            assertTrue(layers[i].second <= layers[i + 1].second)
        }
        assertEquals(1f, HumanAnatomyGeometry.computeLimbSideSign(Offset(0f, 0f), Offset(0f, 100f), facingSign = -1f, profileTurn = 1f, lateralSideSign = 1f), 0.01f)
    }
}
