package com.luckydev.deltarun

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.luckydev.deltarun.domain.model.AppSettings
import com.luckydev.deltarun.domain.model.GpsRunTelemetry
import com.luckydev.deltarun.domain.model.RoutePoint
import com.luckydev.deltarun.domain.model.SprintDistance
import com.luckydev.deltarun.domain.model.StopwatchStatus
import com.luckydev.deltarun.location.MotionSensorClient
import com.luckydev.deltarun.ui.StopwatchUiState
import com.luckydev.deltarun.ui.components.ActiveSide
import com.luckydev.deltarun.ui.components.ExerciseAnimType
import com.luckydev.deltarun.ui.components.KineticExerciseCanvas
import com.luckydev.deltarun.ui.components.RealisticRunnerCanvas
import com.luckydev.deltarun.ui.components.RouteTraceCanvas
import com.luckydev.deltarun.ui.screens.HomeScreen
import com.luckydev.deltarun.ui.theme.DeltaRunTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RunFlowCrashRegressionTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `kinetic exercise canvas safely handles zero tiny and standard bounds across all exercises`() {
        var currentType by mutableStateOf(ExerciseAnimType.LEG_SWINGS)
        var currentSizeDp by mutableStateOf(0.dp)
        var showBadges by mutableStateOf(true)

        composeRule.setContent {
            DeltaRunTheme(darkTheme = true) {
                KineticExerciseCanvas(
                    type = currentType,
                    phase = 0.85f,
                    activeSide = ActiveSide.RIGHT,
                    isCoolDown = false,
                    bodyColor = Color.White,
                    accentColor = Color(0xFF00E5FF),
                    secondaryColor = Color(0xFFFF8A65),
                    guideColor = Color(0xFF90A4AE),
                    showCalloutBadges = showBadges,
                    modifier = Modifier.size(currentSizeDp)
                )
            }
        }
        composeRule.waitForIdle()

        val testSizes = listOf(0.dp, 10.dp, 48.dp, 280.dp)
        for (sizeDp in testSizes) {
            currentSizeDp = sizeDp
            for (exercise in ExerciseAnimType.entries) {
                currentType = exercise
                showBadges = true
                composeRule.waitForIdle()
            }
        }
        showBadges = false
        currentSizeDp = 240.dp
        composeRule.waitForIdle()
    }

    @Test
    fun `realistic runner canvas safely handles zero tiny and active stride sizes`() {
        var sizeDp by mutableStateOf(0.dp)
        var running by mutableStateOf(false)
        var speed by mutableStateOf(0f)

        composeRule.setContent {
            DeltaRunTheme(darkTheme = true) {
                RealisticRunnerCanvas(
                    isRunning = running,
                    isAutoPaused = false,
                    speedMps = speed,
                    cadenceSpm = if (running) 172 else 0,
                    animationsEnabled = false,
                    accentColor = Color(0xFF00E5FF),
                    secondaryColor = Color(0xFFFF8A65),
                    guideColor = Color(0xFF90A4AE),
                    modifier = Modifier.size(sizeDp)
                )
            }
        }
        composeRule.waitForIdle()

        for (targetSize in listOf(0.dp, 8.dp, 260.dp)) {
            sizeDp = targetSize
            running = false
            speed = 0f
            composeRule.waitForIdle()

            running = true
            speed = 3.8f
            composeRule.waitForIdle()
        }
    }

    @Test
    fun `route trace canvas safely filters non-finite coordinates and tiny bounds`() {
        var sizeDp by mutableStateOf(0.dp)
        var points by mutableStateOf<List<RoutePoint>>(emptyList())

        composeRule.setContent {
            DeltaRunTheme(darkTheme = false) {
                RouteTraceCanvas(
                    points = points,
                    isActive = true,
                    animationsEnabled = false,
                    modifier = Modifier.size(sizeDp)
                )
            }
        }
        composeRule.waitForIdle()

        val candidatePointLists = listOf(
            emptyList(),
            listOf(RoutePoint(latitude = Double.NaN, longitude = Double.POSITIVE_INFINITY)),
            listOf(RoutePoint(latitude = 28.6139, longitude = 77.2090)),
            listOf(
                RoutePoint(latitude = 28.6139, longitude = 77.2090),
                RoutePoint(latitude = Double.NaN, longitude = 77.2095),
                RoutePoint(latitude = 28.6145, longitude = 77.2102)
            )
        )

        for (targetSize in listOf(0.dp, 8.dp, 220.dp)) {
            sizeDp = targetSize
            for (list in candidatePointLists) {
                points = list
                composeRule.waitForIdle()
            }
        }
    }

    @Test
    fun `home screen renders long run and custom target run without transient live map view`() {
        var uiState by mutableStateOf(
            StopwatchUiState(
                selectedDistance = SprintDistance.D100M,
                status = StopwatchStatus.READY
            )
        )
        var showLiveMapPreview by mutableStateOf(false)

        composeRule.setContent {
            DeltaRunTheme(darkTheme = true) {
                Box(modifier = Modifier.fillMaxSize()) {
                    HomeScreen(
                        uiState = uiState,
                        gpsTelemetry = GpsRunTelemetry(),
                        settings = AppSettings(animationsEnabled = false),
                        onSelectDistance = { _, _ -> },
                        onSelectCustomRun = { _, _, _, _ -> },
                        onLocationPermissionResult = {},
                        onStartOrResume = {},
                        onPause = {},
                        onStop = {},
                        onNewRun = {},
                        onConfirmStop = {},
                        onDismissStopConfirmation = {},
                        onConfirmDiscard = {},
                        onDismissDiscard = {},
                        onSaveInterrupted = {},
                        onResumeInterrupted = {},
                        onDiscardInterrupted = {},
                        onNavigateToSettings = {},
                        showLiveMapPreview = showLiveMapPreview
                    )
                }
            }
        }
        composeRule.waitForIdle()

        // Tap Long Run -> switches deck without mounting transient MapView when preview is disabled
        uiState = uiState.copy(selectedDistance = SprintDistance.LONG_RUN)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("long_run_telemetry_deck").assertIsDisplayed()

        // Switch to Custom Target Run (GPS enabled) and start running
        uiState = uiState.copy(
            selectedDistance = SprintDistance.CUSTOM,
            customTargetMeters = 1000,
            customGpsEnabled = true,
            status = StopwatchStatus.RUNNING
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("long_run_telemetry_deck").assertIsDisplayed()
    }

    @Test
    fun `motion sensor client safely ignores short or malformed sensor events`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        var motionCallbacks = 0
        var compassCallbacks = 0
        val client = MotionSensorClient(
            context = context,
            onMotionSample = { _, _, _ -> motionCallbacks++ },
            onCompassHeading = { compassCallbacks++ }
        )

        val listenerField = MotionSensorClient::class.java.getDeclaredField("listener").apply {
            isAccessible = true
        }
        val compassField = MotionSensorClient::class.java.getDeclaredField("compassListener").apply {
            isAccessible = true
        }
        val motionListener = listenerField.get(client) as android.hardware.SensorEventListener
        val compassListener = compassField.get(client) as android.hardware.SensorEventListener

        val ctor = SensorEvent::class.java.getDeclaredConstructor(Int::class.javaPrimitiveType).apply {
            isAccessible = true
        }
        val sensorField = SensorEvent::class.java.getField("sensor")
        val valuesField = SensorEvent::class.java.getField("values")

        // Construct a 1-element SensorEvent and pass through both listeners safely without crashing
        val shortEvent = ctor.newInstance(1)
        val sensorCtor = Sensor::class.java.getDeclaredConstructor().apply { isAccessible = true }
        val accelSensor = sensorCtor.newInstance()
        val typeField = Sensor::class.java.getDeclaredField("mType").apply { isAccessible = true }
        typeField.setInt(accelSensor, Sensor.TYPE_LINEAR_ACCELERATION)
        sensorField.set(shortEvent, accelSensor)
        valuesField.set(shortEvent, floatArrayOf(1.2f))
        motionListener.onSensorChanged(shortEvent)

        val rotSensor = sensorCtor.newInstance()
        typeField.setInt(rotSensor, Sensor.TYPE_ROTATION_VECTOR)
        sensorField.set(shortEvent, rotSensor)
        shortEvent.accuracy = android.hardware.SensorManager.SENSOR_STATUS_ACCURACY_HIGH
        compassListener.onSensorChanged(shortEvent)

        // Neither listener should emit or throw for malformed <3-element arrays
        assertTrue(motionCallbacks == 0 && compassCallbacks == 0)
        client.stop()
        client.stopCompass()
    }
}
