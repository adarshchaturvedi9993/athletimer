package com.luckydev.deltarun.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.deltarun.R
import com.luckydev.deltarun.ui.theme.BebasNeueFontFamily
import com.luckydev.deltarun.ui.theme.InterFontFamily
import com.luckydev.deltarun.ui.theme.SplashCrimsonMist
import com.luckydev.deltarun.ui.theme.SplashInkPrimary
import com.luckydev.deltarun.ui.theme.SplashInkSecondary
import com.luckydev.deltarun.ui.theme.SplashSwooshGold
import com.luckydev.deltarun.ui.theme.SplashTrackCrimson
import com.luckydev.deltarun.ui.theme.SplashTrackDeep
import com.luckydev.deltarun.ui.theme.SplashWarmMist
import com.luckydev.deltarun.ui.theme.SplashWhiteCanvas
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val SPLASH_MINIMUM_DURATION_MS = 4_000L

@Composable
fun SplashScreen(
    isAppReady: Boolean,
    onFinished: () -> Unit
) {
    val exitAlpha = remember { Animatable(1f) }
    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.58f) }
    val logoReveal = remember { Animatable(0.08f) }
    val sheenSweep = remember { Animatable(-0.6f) }
    val ringProgress = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }
    val textSlide = remember { Animatable(18f) }
    val footerAlpha = remember { Animatable(0f) }
    val footerSlide = remember { Animatable(12f) }
    var minDurationElapsed by remember { mutableStateOf(false) }

    val infiniteTransition = rememberInfiniteTransition(label = "splash_motion")
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse"
    )
    val orbitalAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbital_angle"
    )

    LaunchedEffect(Unit) {
        launch {
            ringProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing)
            )
        }
        launch {
            delay(180L)
            launch {
                logoAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing)
                )
            }
            launch {
                logoScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = 0.62f,
                        stiffness = 230f
                    )
                )
            }
            launch {
                logoReveal.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 980, easing = FastOutSlowInEasing)
                )
            }
        }
        launch {
            delay(1150L)
            sheenSweep.animateTo(
                targetValue = 1.6f,
                animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing)
            )
        }
        launch {
            delay(1050L)
            launch {
                textAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
                )
            }
            launch {
                textSlide.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing)
                )
            }
        }
        launch {
            delay(1450L)
            launch {
                footerAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
                )
            }
            launch {
                footerSlide.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing)
                )
            }
        }
        launch {
            delay(SPLASH_MINIMUM_DURATION_MS)
            minDurationElapsed = true
        }
    }

    LaunchedEffect(isAppReady, minDurationElapsed) {
        if (isAppReady && minDurationElapsed) {
            exitAlpha.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
            )
            onFinished()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        SplashWhiteCanvas,
                        SplashWarmMist,
                        SplashCrimsonMist
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 24.dp)
            .alpha(exitAlpha.value),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(214.dp)
                    .alpha(logoAlpha.value)
                    .scale(logoScale.value)
                    .testTag("splash_logo_container"),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 3.dp.toPx()
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val outerRadius = size.minDimension / 2f

                    // Crimson-gold radial spotlight glow behind the rounded emblem
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                SplashTrackCrimson.copy(alpha = 0.16f * glowPulse),
                                SplashSwooshGold.copy(alpha = 0.09f * glowPulse),
                                SplashWhiteCanvas.copy(alpha = 0f)
                            ),
                            center = center,
                            radius = outerRadius
                        ),
                        radius = outerRadius,
                        center = center
                    )

                    // Precision stopwatch bezel tick marks
                    for (i in 0 until 24) {
                        val angleRad = (i * 15.0 - 90.0) * (PI / 180.0)
                        val isQuarter = i % 6 == 0
                        val r0 = outerRadius - if (isQuarter) 9.dp.toPx() else 5.dp.toPx()
                        val r1 = outerRadius - 2.dp.toPx()
                        drawLine(
                            color = if (isQuarter) {
                                SplashTrackCrimson.copy(alpha = 0.58f)
                            } else {
                                SplashInkSecondary.copy(alpha = 0.20f)
                            },
                            start = Offset(
                                center.x + (r0 * cos(angleRad)).toFloat(),
                                center.y + (r0 * sin(angleRad)).toFloat()
                            ),
                            end = Offset(
                                center.x + (r1 * cos(angleRad)).toFloat(),
                                center.y + (r1 * sin(angleRad)).toFloat()
                            ),
                            strokeWidth = if (isQuarter) 2.dp.toPx() else 1.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    // Sweeping crimson-gold track arc
                    val ringInset = 12.dp.toPx()
                    val ringArcSize = Size(size.width - ringInset * 2f, size.height - ringInset * 2f)
                    drawCircle(
                        color = SplashTrackCrimson.copy(alpha = 0.12f),
                        radius = (size.minDimension - ringInset * 2f) / 2f,
                        center = center,
                        style = Stroke(width = stroke)
                    )
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                SplashTrackDeep,
                                SplashTrackCrimson,
                                SplashSwooshGold,
                                SplashTrackCrimson,
                                SplashTrackDeep
                            ),
                            center = center
                        ),
                        startAngle = -90f,
                        sweepAngle = 360f * ringProgress.value,
                        useCenter = false,
                        topLeft = Offset(ringInset, ringInset),
                        size = ringArcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )

                    // Continuous orbiting gold velocity spark
                    rotate(degrees = orbitalAngle, pivot = center) {
                        drawArc(
                            color = SplashSwooshGold.copy(alpha = 0.85f * ringProgress.value),
                            startAngle = -95f,
                            sweepAngle = 32f,
                            useCenter = false,
                            topLeft = Offset(ringInset, ringInset),
                            size = ringArcSize,
                            style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }

                // Rounded logo with animated radial circular reveal + diagonal kinetic sheen sweep
                Box(
                    modifier = Modifier
                        .size(164.dp)
                        .clip(CircleShape)
                        .drawWithContent {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val revealRadius = (size.minDimension / 2f) * logoReveal.value
                            val revealPath = Path().apply {
                                addOval(
                                    androidx.compose.ui.geometry.Rect(
                                        left = cx - revealRadius,
                                        top = cy - revealRadius,
                                        right = cx + revealRadius,
                                        bottom = cy + revealRadius
                                    )
                                )
                            }
                            clipPath(revealPath) {
                                this@drawWithContent.drawContent()
                                if (sheenSweep.value in -0.5f..1.5f) {
                                    val bandCenter = sheenSweep.value * size.width
                                    val bandWidth = size.width * 0.36f
                                    drawRect(
                                        brush = Brush.linearGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                SplashWhiteCanvas.copy(alpha = 0.42f),
                                                SplashSwooshGold.copy(alpha = 0.18f),
                                                Color.Transparent
                                            ),
                                            start = Offset(bandCenter - bandWidth, 0f),
                                            end = Offset(bandCenter + bandWidth, size.height)
                                        )
                                    )
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.deltarun_brand_logo_round),
                        contentDescription = stringResource(R.string.app_name),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("splash_logo_image")
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .alpha(textAlpha.value)
                    .offset { IntOffset(0, textSlide.value.dp.roundToPx()) }
            ) {
                Text(
                    text = stringResource(R.string.app_name).uppercase(),
                    style = TextStyle(
                        fontFamily = BebasNeueFontFamily,
                        fontSize = 46.sp,
                        letterSpacing = 5.sp,
                        color = SplashInkPrimary
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Box(
                    modifier = Modifier
                        .width((64f * ringProgress.value).dp)
                        .height(3.dp)
                        .background(
                            brush = Brush.horizontalGradient(
                                colors = listOf(SplashTrackDeep, SplashTrackCrimson, SplashSwooshGold)
                            ),
                            shape = RoundedCornerShape(50)
                        )
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = stringResource(R.string.brand_tagline),
                    style = TextStyle(
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        letterSpacing = 2.4.sp,
                        color = SplashInkSecondary
                    ),
                    textAlign = TextAlign.Center
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(50),
            color = SplashWhiteCanvas.copy(alpha = 0.90f),
            border = BorderStroke(1.dp, SplashTrackCrimson.copy(alpha = 0.18f)),
            shadowElevation = 2.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp)
                .alpha(footerAlpha.value)
                .offset { IntOffset(0, footerSlide.value.dp.roundToPx()) }
                .testTag("splash_branding_footer")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(SplashTrackCrimson, SplashSwooshGold)
                            ),
                            shape = CircleShape
                        )
                )
                Text(
                    text = stringResource(
                        R.string.splash_by_developer,
                        stringResource(R.string.developer_brand)
                    ),
                    style = TextStyle(
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        letterSpacing = 0.9.sp,
                        color = SplashInkPrimary.copy(alpha = 0.88f)
                    )
                )
            }
        }
    }
}
