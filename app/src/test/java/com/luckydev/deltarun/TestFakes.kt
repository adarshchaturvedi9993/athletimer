package com.luckydev.deltarun

import com.luckydev.deltarun.data.repository.BackupImportCounts
import com.luckydev.deltarun.data.repository.RestoreMode
import com.luckydev.deltarun.data.repository.SessionMergeKey
import com.luckydev.deltarun.audio.TickSoundPlayer
import com.luckydev.deltarun.audio.VoiceCoach
import com.luckydev.deltarun.data.local.InterruptedSessionSnapshot
import com.luckydev.deltarun.data.local.UserPreferencesRepository
import com.luckydev.deltarun.data.repository.SessionHistoryRepository
import com.luckydev.deltarun.domain.model.AppSettings
import com.luckydev.deltarun.domain.model.RoutePoint
import com.luckydev.deltarun.domain.model.SprintDistance
import com.luckydev.deltarun.domain.model.StopwatchSession
import com.luckydev.deltarun.domain.model.ThemeMode
import com.luckydev.deltarun.domain.model.TickVolume
import com.luckydev.deltarun.engine.MonotonicClock
import com.luckydev.deltarun.map.GeoBoundingBox
import com.luckydev.deltarun.map.MapHeatmapOption
import com.luckydev.deltarun.map.MapTerrainOption
import com.luckydev.deltarun.map.MapTypeOption
import com.luckydev.deltarun.map.MapVisualStyle
import com.luckydev.deltarun.map.OfflineMapBackend
import com.luckydev.deltarun.map.OfflineRegionSummary
import com.luckydev.deltarun.util.TimeFormatter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import org.json.JSONObject

class FakeMonotonicClock(
    var nanos: Long = 10_000_000_000L
) : MonotonicClock {
    override fun elapsedNanos(): Long = nanos

    fun advanceMs(ms: Long) {
        nanos += ms * 1_000_000L
    }
}

class FakePreferencesRepository(
    initialSettings: AppSettings = AppSettings(),
    var interruptedSnapshot: InterruptedSessionSnapshot? = null
) : UserPreferencesRepository {
    private val _settings = MutableStateFlow(initialSettings)
    override val settingsFlow: Flow<AppSettings> = _settings

    private val _hasPromptedInitial = MutableStateFlow(false)
    override val hasPromptedInitialPermissionsFlow: Flow<Boolean> = _hasPromptedInitial

    private val _hasPromptedHealth = MutableStateFlow(false)
    override val hasPromptedHealthActivityFlow: Flow<Boolean> = _hasPromptedHealth

    private val _hasPromptedVolumeMusic = MutableStateFlow(false)
    override val hasPromptedVolumeMusicControlFlow: Flow<Boolean> = _hasPromptedVolumeMusic

    private val _unlockedWidgets = MutableStateFlow<Set<String>>(emptySet())
    override val unlockedProWidgetsFlow: Flow<Set<String>> = _unlockedWidgets

    private val _unlockedShareTemplates = MutableStateFlow<Set<String>>(emptySet())
    override val unlockedShareTemplatesFlow: Flow<Set<String>> = _unlockedShareTemplates

    private val _hydration = MutableStateFlow("" to 0)
    override val todayLocalHydrationFlow: Flow<Pair<String, Int>> = _hydration

    private val _acceptedLegalVersion = MutableStateFlow(0)
    override val acceptedLegalVersionFlow: Flow<Int> = _acceptedLegalVersion

    private val _lastUpdateCheckEpochMs = MutableStateFlow(0L)
    override val lastUpdateCheckEpochMsFlow: Flow<Long> = _lastUpdateCheckEpochMs

    private val _lastSeenVersionCode = MutableStateFlow(0)
    override val lastSeenVersionCodeFlow: Flow<Int> = _lastSeenVersionCode

    private val _syncedHealthConnectSessionIds = MutableStateFlow<Set<String>>(emptySet())
    override val syncedHealthConnectSessionIdsFlow: Flow<Set<String>> = _syncedHealthConnectSessionIds

    private val _lastAppOpenShownAtMs = MutableStateFlow(0L)
    private val _lastDailyHealthSyncEpochMs = MutableStateFlow(0L)

    var lastSavedCheckpoint: ActiveCheckpoint? = null
        private set
    var clearedCheckpointCount: Int = 0
        private set

    data class ActiveCheckpoint(
        val distance: SprintDistance,
        val accumulatedMs: Long,
        val startedElapsedRealtimeMs: Long,
        val isRunning: Boolean,
        val customTargetMeters: Int = 0,
        val customTargetTimeSeconds: Int = 0,
        val customGpsEnabled: Boolean = false,
        val distanceCm: Long = 0L
    )

    override suspend fun getInitialSettings(): AppSettings = _settings.value

    override suspend fun setAcceptedLegalVersion(version: Int) {
        _acceptedLegalVersion.value = version
    }

    override suspend fun setAutoCheckUpdates(enabled: Boolean) {
        _settings.value = _settings.value.copy(autoCheckUpdates = enabled)
    }

    override suspend fun getLastUpdateCheckEpochMs(): Long = _lastUpdateCheckEpochMs.value

    override suspend fun setLastUpdateCheckEpochMs(epochMs: Long) {
        _lastUpdateCheckEpochMs.value = epochMs.coerceAtLeast(0L)
    }

    override suspend fun getLastSeenVersionCode(): Int = _lastSeenVersionCode.value

    override suspend fun setLastSeenVersionCode(versionCode: Int) {
        _lastSeenVersionCode.value = versionCode.coerceAtLeast(0)
    }

    override suspend fun getLastAppOpenShownAtMs(): Long = _lastAppOpenShownAtMs.value

    override suspend fun setLastAppOpenShownAtMs(timestampMs: Long) {
        _lastAppOpenShownAtMs.value = timestampMs.coerceAtLeast(0L)
    }

    override suspend fun getSyncedHealthConnectSessionIds(): Set<String> = _syncedHealthConnectSessionIds.value

    override suspend fun markHealthConnectSessionsSynced(sessionIds: Set<Long>) {
        if (sessionIds.isEmpty()) return
        _syncedHealthConnectSessionIds.value = _syncedHealthConnectSessionIds.value + sessionIds.map { it.toString() }
    }

    override suspend fun getLastDailyHealthSyncEpochMs(): Long = _lastDailyHealthSyncEpochMs.value

    override suspend fun setLastDailyHealthSyncEpochMs(epochMs: Long) {
        _lastDailyHealthSyncEpochMs.value = epochMs.coerceAtLeast(0L)
    }

    override suspend fun unlockProWidget(widgetId: String) {
        _unlockedWidgets.value = _unlockedWidgets.value + widgetId
    }

    override suspend fun getUnlockedProWidgets(): Set<String> = _unlockedWidgets.value

    override suspend fun unlockShareTemplate(templateId: String) {
        _unlockedShareTemplates.value = _unlockedShareTemplates.value + templateId
    }

    override suspend fun getUnlockedShareTemplates(): Set<String> = _unlockedShareTemplates.value

    override suspend fun readTodayLocalHydrationMl(todayIso: String): Int {
        val (date, ml) = _hydration.value
        return if (date == todayIso) ml else 0
    }

    override suspend fun addTodayLocalHydrationMl(amountMl: Int, todayIso: String): Int {
        val next = readTodayLocalHydrationMl(todayIso) + amountMl
        _hydration.value = todayIso to next
        return next
    }

    override suspend fun markInitialPermissionsPrompted() {
        _hasPromptedInitial.value = true
    }

    override suspend fun markHealthActivityPrompted() {
        _hasPromptedHealth.value = true
    }

    override suspend fun markVolumeMusicControlPrompted() {
        _hasPromptedVolumeMusic.value = true
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        _settings.value = _settings.value.copy(themeMode = mode)
    }

    override suspend fun setTickSoundEnabled(enabled: Boolean) {
        _settings.value = _settings.value.copy(tickSoundEnabled = enabled)
    }

    override suspend fun setTickVolume(volume: TickVolume) {
        _settings.value = _settings.value.copy(tickVolume = volume)
    }

    override suspend fun setDefaultDistance(distance: SprintDistance) {
        _settings.value = _settings.value.copy(defaultDistance = distance)
    }

    override suspend fun setVolumeControlsEnabled(enabled: Boolean) {
        _settings.value = _settings.value.copy(volumeControlsEnabled = enabled)
    }

    override suspend fun setVolumeAllowWhenMusicPlaying(allowed: Boolean) {
        _settings.value = _settings.value.copy(volumeAllowWhenMusicPlaying = allowed)
    }

    override suspend fun setStopConfirmation(enabled: Boolean) {
        _settings.value = _settings.value.copy(stopConfirmation = enabled)
    }

    override suspend fun setKeepScreenAwake(enabled: Boolean) {
        _settings.value = _settings.value.copy(keepScreenAwake = enabled)
    }

    override suspend fun setShowCentiseconds(enabled: Boolean) {
        _settings.value = _settings.value.copy(showCentiseconds = enabled)
    }

    override suspend fun setAnimationsEnabled(enabled: Boolean) {
        _settings.value = _settings.value.copy(animationsEnabled = enabled)
    }

    override suspend fun setHapticFeedbackEnabled(enabled: Boolean) {
        _settings.value = _settings.value.copy(hapticFeedbackEnabled = enabled)
    }

    override suspend fun setCustomRunConfig(targetMeters: Int, gpsEnabled: Boolean, targetTimeSeconds: Int) {
        _settings.value = _settings.value.copy(
            customTargetMeters = targetMeters,
            customGpsEnabled = gpsEnabled,
            customTargetTimeSeconds = targetTimeSeconds
        )
    }

    override suspend fun setAutoPauseEnabled(enabled: Boolean) {
        _settings.value = _settings.value.copy(autoPauseEnabled = enabled)
    }

    override suspend fun setWarmUpGuideEnabled(enabled: Boolean) {
        _settings.value = _settings.value.copy(warmUpGuideEnabled = enabled)
    }

    override suspend fun setCoolDownGuideEnabled(enabled: Boolean) {
        _settings.value = _settings.value.copy(coolDownGuideEnabled = enabled)
    }

    override suspend fun setVoiceCoachEnabled(enabled: Boolean) {
        _settings.value = _settings.value.copy(voiceCoachEnabled = enabled)
    }

    override suspend fun setSprintStartSequenceEnabled(enabled: Boolean) {
        _settings.value = _settings.value.copy(sprintStartSequenceEnabled = enabled)
    }

    override suspend fun setSprintStartMarksPauseSec(seconds: Int) {
        _settings.value = _settings.value.copy(sprintStartMarksPauseSec = seconds.coerceIn(1, 15))
    }

    override suspend fun setMapVisualStyle(style: MapVisualStyle) {
        _settings.value = _settings.value.copy(mapVisualStyle = style)
    }

    override suspend fun setMapType(type: MapTypeOption) {
        _settings.value = _settings.value.copy(mapType = type)
    }

    override suspend fun setMapHeatmap(heatmap: MapHeatmapOption) {
        _settings.value = _settings.value.copy(mapHeatmap = heatmap)
    }

    override suspend fun setShowPointsOfInterest(enabled: Boolean) {
        _settings.value = _settings.value.copy(showPointsOfInterest = enabled)
    }

    override suspend fun setShowBikeLanes(enabled: Boolean) {
        _settings.value = _settings.value.copy(showBikeLanes = enabled)
    }

    override suspend fun setMapTerrain(terrain: MapTerrainOption) {
        _settings.value = _settings.value.copy(mapTerrain = terrain)
    }

    override suspend fun setAutoDownloadOfflineMap(enabled: Boolean) {
        _settings.value = _settings.value.copy(autoDownloadOfflineMap = enabled)
    }

    override suspend fun setOfflineMapRadiusKm(radiusKm: Int) {
        _settings.value = _settings.value.copy(offlineMapRadiusKm = radiusKm)
    }

    override suspend fun setOfflineMapWifiOnly(wifiOnly: Boolean) {
        _settings.value = _settings.value.copy(offlineMapWifiOnly = wifiOnly)
    }

    override suspend fun setDailyFitnessGoals(
        stepsGoal: Int,
        distanceGoalMeters: Int,
        caloriesGoalKcal: Int,
        activeMinutesGoal: Int,
        hydrationGoalMl: Int,
        weeklyRunsGoal: Int?,
        weeklyDistanceGoalMeters: Int?
    ) {
        _settings.value = _settings.value.copy(
            dailyStepsGoal = stepsGoal,
            dailyDistanceGoalMeters = distanceGoalMeters,
            dailyCaloriesGoalKcal = caloriesGoalKcal,
            dailyActiveMinutesGoal = activeMinutesGoal,
            dailyHydrationGoalMl = hydrationGoalMl,
            weeklyRunsGoal = weeklyRunsGoal ?: _settings.value.weeklyRunsGoal,
            weeklyDistanceGoalMeters = weeklyDistanceGoalMeters ?: _settings.value.weeklyDistanceGoalMeters
        )
    }

    override suspend fun resetSettings() {
        _settings.value = AppSettings()
    }

    override suspend fun restoreSettings(settings: AppSettings) {
        _settings.value = settings
    }

    override suspend fun clearAll() {
        _settings.value = AppSettings()
        _hasPromptedInitial.value = false
        _hasPromptedHealth.value = false
        _hasPromptedVolumeMusic.value = false
        _unlockedWidgets.value = emptySet()
        _unlockedShareTemplates.value = emptySet()
        _hydration.value = "" to 0
        _acceptedLegalVersion.value = 0
        _lastUpdateCheckEpochMs.value = 0L
        _lastSeenVersionCode.value = 0
        _lastAppOpenShownAtMs.value = 0L
        _syncedHealthConnectSessionIds.value = emptySet()
        _lastDailyHealthSyncEpochMs.value = 0L
        interruptedSnapshot = null
        lastSavedCheckpoint = null
    }

    override suspend fun saveActiveSessionCheckpoint(
        distance: SprintDistance,
        accumulatedMs: Long,
        startedElapsedRealtimeMs: Long,
        isRunning: Boolean,
        customTargetMeters: Int,
        customTargetTimeSeconds: Int,
        customGpsEnabled: Boolean,
        distanceCm: Long
    ) {
        lastSavedCheckpoint = ActiveCheckpoint(
            distance = distance,
            accumulatedMs = accumulatedMs,
            startedElapsedRealtimeMs = startedElapsedRealtimeMs,
            isRunning = isRunning,
            customTargetMeters = customTargetMeters,
            customTargetTimeSeconds = customTargetTimeSeconds,
            customGpsEnabled = customGpsEnabled,
            distanceCm = distanceCm
        )
    }

    override suspend fun clearActiveSessionCheckpoint() {
        clearedCheckpointCount++
        lastSavedCheckpoint = null
        interruptedSnapshot = null
    }

    override suspend fun readInterruptedSession(currentElapsedRealtimeMs: Long): InterruptedSessionSnapshot? {
        return interruptedSnapshot
    }
}

class FakeHistoryRepository(
    initialSessions: List<StopwatchSession> = emptyList()
) : SessionHistoryRepository {
    private val _sessions = MutableStateFlow(initialSessions)
    private var nextId = (initialSessions.maxOfOrNull { it.id } ?: 0L) + 1L

    override val allSessions: Flow<List<StopwatchSession>> = _sessions
    override val totalSessionCount: Flow<Int> = _sessions.map { it.size }
    override val longestRunSession: Flow<StopwatchSession?> = _sessions.map { list ->
        list.filter { it.distance == SprintDistance.LONG_RUN }
            .maxWithOrNull(
                compareBy<StopwatchSession> { it.effectiveDistanceCm }
                    .thenByDescending { -it.elapsedTimeMs }
            )
    }
    override val totalLongRunMeters: Flow<Int> = _sessions.map { list ->
        list.filter { it.distance == SprintDistance.LONG_RUN }.sumOf { it.distanceMeters }
    }

    override fun getPersonalBest(distance: SprintDistance): Flow<StopwatchSession?> =
        if (distance == SprintDistance.LONG_RUN) {
            longestRunSession
        } else {
            _sessions.map { list ->
                list.filter { it.distance == distance }.minByOrNull { it.elapsedTimeMs }
            }
        }

    override suspend fun saveSession(
        distance: SprintDistance,
        elapsedTimeMs: Long,
        timestampMs: Long,
        notes: String?,
        distanceMeters: Int,
        distanceCm: Long,
        targetMeters: Int,
        targetTimeSeconds: Int,
        avgPaceSecPerKm: Int,
        topSpeedKmh: Float,
        elevationGainMeters: Int,
        caloriesKcal: Int,
        cadenceSpm: Int,
        stepsCount: Int,
        routePoints: List<RoutePoint>
    ): Long {
        val id = nextId++
        val session = StopwatchSession(
            id = id,
            distance = distance,
            elapsedTimeMs = elapsedTimeMs.coerceAtLeast(1L),
            sessionDate = TimeFormatter.formatStorageDate(timestampMs),
            sessionTimestamp = timestampMs,
            notes = notes,
            createdAt = timestampMs,
            distanceMeters = distanceMeters,
            distanceCm = distanceCm,
            targetMeters = targetMeters,
            targetTimeSeconds = targetTimeSeconds,
            avgPaceSecPerKm = avgPaceSecPerKm,
            topSpeedKmh = topSpeedKmh,
            elevationGainMeters = elevationGainMeters,
            caloriesKcal = caloriesKcal,
            cadenceSpm = cadenceSpm,
            stepsCount = stepsCount,
            routePoints = routePoints
        )
        _sessions.value = listOf(session) + _sessions.value
        return id
    }

    override suspend fun updateSessionNotes(id: Long, notes: String?) {
        _sessions.value = _sessions.value.map { if (it.id == id) it.copy(notes = notes) else it }
    }

    override suspend fun deleteSession(id: Long) {
        _sessions.value = _sessions.value.filterNot { it.id == id }
    }

    override suspend fun clearAllHistory() {
        _sessions.value = emptyList()
    }

    override suspend fun getSessionCountOnce(): Int = _sessions.value.size

    override suspend fun getRouteSessionCountOnce(): Int =
        _sessions.value.count { it.routePoints.isNotEmpty() }

    override suspend fun getSessionsPage(limit: Int, offset: Int): List<StopwatchSession> {
        if (limit <= 0 || offset < 0) return emptyList()
        val sorted = _sessions.value.sortedWith(
            compareByDescending<StopwatchSession> { it.sessionTimestamp }
                .thenByDescending { it.id }
        )
        return sorted.drop(offset).take(limit)
    }

    override suspend fun importSessionsTransactionally(
        mode: RestoreMode,
        streamBatches: suspend (onBatch: suspend (List<StopwatchSession>) -> Unit) -> Unit
    ): BackupImportCounts {
        val snapshotBefore = _sessions.value
        val working = if (mode == RestoreMode.REPLACE) mutableListOf() else _sessions.value.toMutableList()
        val existingKeys = if (mode == RestoreMode.MERGE) {
            working.mapTo(HashSet()) { SessionMergeKey.fromSession(it) }
        } else {
            null
        }
        var imported = 0
        var skipped = 0
        try {
            streamBatches { batch ->
                batch.forEach { session ->
                    if (existingKeys == null || existingKeys.add(SessionMergeKey.fromSession(session))) {
                        val id = nextId++
                        working.add(
                            session.copy(
                                id = id,
                                createdAt = if (session.createdAt > 0L) session.createdAt else session.sessionTimestamp
                            )
                        )
                        imported++
                    } else {
                        skipped++
                    }
                }
            }
            _sessions.value = working.sortedWith(
                compareByDescending<StopwatchSession> { it.sessionTimestamp }
                    .thenByDescending { it.id }
            )
            return BackupImportCounts(importedCount = imported, skippedDuplicateCount = skipped)
        } catch (t: Throwable) {
            _sessions.value = snapshotBefore
            throw t
        }
    }
}

class FakeTickSoundPlayer : TickSoundPlayer {
    var startWhistleCount = 0
    var pauseToneCount = 0
    var finishFanfareCount = 0
    var sequenceMarksCount = 0
    var sequenceSetCount = 0
    var sequenceGoCount = 0
    val recordedSequenceVolumes = mutableListOf<Float>()

    override fun playTick(volume: Float) = Unit
    override fun playMilestoneChime(volume: Float) = Unit
    override fun playStartWhistle(volume: Float) { startWhistleCount++ }
    override fun playPauseTone(volume: Float) { pauseToneCount++ }
    override fun playFinishFanfare(volume: Float) { finishFanfareCount++ }
    override fun playPaceGoodCue(volume: Float) = Unit
    override fun playPaceSlowCue(volume: Float) = Unit
    override fun playStretchTransition(volume: Float) = Unit
    override fun playCountdownPip(volume: Float, urgent: Boolean) = Unit
    override fun playUiClick(volume: Float) = Unit
    override fun playStartSequenceMarks(volume: Float) {
        sequenceMarksCount++
        recordedSequenceVolumes.add(volume)
    }
    override fun playStartSequenceSet(volume: Float) {
        sequenceSetCount++
        recordedSequenceVolumes.add(volume)
    }
    override fun playStartSequenceGo(volume: Float) {
        sequenceGoCount++
        recordedSequenceVolumes.add(volume)
    }
    override fun stopAll() = Unit
    override fun release() = Unit
}

class FakeVoiceCoach : VoiceCoach {
    val spokenCues = mutableListOf<String>()
    val spokenSequenceCues = mutableListOf<Pair<String, Float>>()
    var ready: Boolean = true
    var prepareCount: Int = 0
    var shouldFailSequenceCue: Boolean = false

    override fun isReady(): Boolean = ready

    override fun prepare() {
        prepareCount++
    }

    override fun speakCue(text: String, flush: Boolean) {
        spokenCues.add(text)
    }

    override fun speakSequenceCue(text: String, volumeGain: Float, flush: Boolean): Boolean {
        if (!ready || shouldFailSequenceCue) return false
        spokenSequenceCues.add(text to volumeGain)
        return true
    }

    override fun speakCountdown(secondsLeft: Int) = Unit
    override fun stop() = Unit
    override fun release() = Unit
}

class FakeOfflineMapBackend : OfflineMapBackend {
    val storedRegions = mutableListOf<OfflineRegionSummary>()
    var lastRequestedStyleUrl: String? = null
    var lastRequestedBounds: GeoBoundingBox? = null
    var lastMinZoom: Double = 0.0
    var lastMaxZoom: Double = 0.0
    var completeImmediately: Boolean = true
    private var nextId = 1L

    override fun listRegions(onResult: (Result<List<OfflineRegionSummary>>) -> Unit) {
        onResult(Result.success(storedRegions.toList()))
    }

    override fun downloadRegion(
        styleUrl: String,
        bounds: GeoBoundingBox,
        minZoom: Double,
        maxZoom: Double,
        pixelRatio: Float,
        metadata: JSONObject,
        callbacks: OfflineMapBackend.DownloadCallbacks
    ) {
        lastRequestedStyleUrl = styleUrl
        lastRequestedBounds = bounds
        lastMinZoom = minZoom
        lastMaxZoom = maxZoom
        if (!completeImmediately) return

        val id = nextId++
        callbacks.onProgress(50L, 100L, 1024L * 512L, false)
        storedRegions.add(
            OfflineRegionSummary(
                id = id,
                name = metadata.optString("name", "Area"),
                centerLat = bounds.centerLat,
                centerLon = bounds.centerLon,
                radiusKm = metadata.optInt("radiusKm", 3),
                completedResourceCount = 100L,
                requiredResourceCount = 100L,
                sizeBytes = 2L * 1024L * 1024L,
                isComplete = true,
                createdAtMs = 1_000L
            )
        )
        callbacks.onProgress(100L, 100L, 2L * 1024L * 1024L, true)
    }

    override fun cancelActiveDownload() = Unit

    override fun deleteRegion(regionId: Long, onResult: (Result<Unit>) -> Unit) {
        storedRegions.removeAll { it.id == regionId }
        onResult(Result.success(Unit))
    }

    override fun clearAllRegions(onResult: (Result<Unit>) -> Unit) {
        storedRegions.clear()
        onResult(Result.success(Unit))
    }
}
