package com.virgees.deltarun.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Contrast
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
import androidx.compose.ui.geometry.Rect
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
import com.virgees.deltarun.BuildConfig
import com.virgees.deltarun.R
import com.virgees.deltarun.ui.components.ReferenceAmberSolid
import com.virgees.deltarun.ui.components.ReferenceBodyMutedDark
import com.virgees.deltarun.ui.components.ReferenceCircularIconButton
import com.virgees.deltarun.ui.components.ReferenceModalBorderDark
import com.virgees.deltarun.ui.components.ReferencePrimaryBtnBorderDark
import com.virgees.deltarun.ui.theme.CreamBg
import com.virgees.deltarun.ui.theme.CreamCardBg
import com.virgees.deltarun.ui.theme.CreamDivider
import com.virgees.deltarun.ui.theme.CreamSecondaryBg
import com.virgees.deltarun.ui.theme.DeltaRunTrackAccentLight
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.ui.theme.MaroonAccent
import com.virgees.deltarun.ui.theme.MaroonPrimaryText
import com.virgees.deltarun.ui.theme.MaroonSecondaryText
import com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily
import com.virgees.deltarun.ui.theme.SplashSwooshGold
import com.virgees.deltarun.ui.theme.SplashTrackCrimson
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val SPLASH_MINIMUM_DURATION_MS = 4_000L
private val SplashDarkCore = Color(0xFF3A101C)
private val SplashDarkMid = Color(0xFF1A070D)
private val SplashDarkEdge = Color(0xFF110408)
private val SplashCrimsonRing = Color(0xFFDC354A)

@Composable
fun SplashScreen(
    isAppReady: Boolean,
    onFinished: () -> Unit,
    onToggleTheme: (() -> Unit)? = null
) {
    val colors = LocalDeltaRunColors.current
    val isDark = colors.isDark

    val exitAlpha = remember { Animatable(1f) }
    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.58f) }
    val logoReveal = remember { Animatable(0.08f) }
    val sheenSweep = remember { Animatable(-0.6f) }
    val ringProgress = remember { Animatable(0f) }
    val bootProgress = remember { Animatable(0.08f) }
    val textAlpha = remember { Animatable(0f) }
    val textSlide = remember { Animatable(18f) }
    val footerAlpha = remember { Animatable(0f) }
    val footerSlide = remember { Animatable(10f) }
    var minDurationElapsed by remember { mutableStateOf(false) }

    val infiniteTransition = rememberInfiniteTransition(label = "splash_motion")
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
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
            bootProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = (SPLASH_MINIMUM_DURATION_MS - 300L).toInt(),
                    easing = FastOutSlowInEasing
                )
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
                        dampingRatio = 0.65f,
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
            delay(950L)
            launch {
                textAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing)
                )
            }
            launch {
                textSlide.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 540, easing = FastOutSlowInEasing)
                )
            }
        }
        launch {
            delay(1250L)
            launch {
                footerAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing)
                )
            }
            launch {
                footerSlide.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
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
                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
            )
            onFinished()
        }
    }

    val backgroundBrush = if (isDark) {
        Brush.radialGradient(
            colors = listOf(SplashDarkCore, SplashDarkMid, SplashDarkEdge)
        )
    } else {
        Brush.radialGradient(
            colors = listOf(CreamCardBg, CreamBg, CreamSecondaryBg)
        )
    }
    val primaryInk = if (isDark) Color(0xFFF6ECE8) else MaroonPrimaryText
    val mutedInk = if (isDark) ReferenceBodyMutedDark else MaroonSecondaryText
    val trackBg = if (isDark) ReferenceModalBorderDark else CreamDivider.copy(alpha = 0.8f)
    val arcPrimary = if (isDark) SplashCrimsonRing else SplashTrackCrimson
    val arcGold = if (isDark) ReferenceAmberSolid else SplashSwooshGold
    val shortVersion = remember {
        BuildConfig.VERSION_NAME.substringBefore("-").split(".").take(2).joinToString(".")
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 24.dp)
            .alpha(exitAlpha.value)
    ) {
        // Top metadata row: CHRONO // GPS left, V x.y + theme toggle right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.splash_chrono_gps),
                style = TextStyle(
                    fontFamily = RobotoCondensedFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp,
                    letterSpacing = 1.4.sp,
                    color = mutedInk
                )
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.splash_version_format, shortVersion),
                    style = TextStyle(
                        fontFamily = RobotoCondensedFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        letterSpacing = 1.1.sp,
                        color = mutedInk,
                        fontFeatureSettings = "tnum"
                    )
                )
                if (onToggleTheme != null) {
                    ReferenceCircularIconButton(
                        icon = Icons.Outlined.Contrast,
                        contentDescription = stringResource(R.string.cooldown_toggle_theme_desc),
                        onClick = onToggleTheme,
                        visualSize = 40.dp,
                        modifier = Modifier.testTag("splash_theme_toggle")
                    )
                }
            }
        }

        // Center emblem + crimson/gold sweeping arcs + wordmark
        Column(
            modifier = Modifier.align(Alignment.Center),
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
                    val stroke = 3.5.dp.toPx()
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val outerRadius = size.minDimension / 2f

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                arcPrimary.copy(alpha = (if (isDark) 0.24f else 0.14f) * glowPulse),
                                MaroonAccent.copy(alpha = (if (isDark) 0.12f else 0.06f) * glowPulse),
                                Color.Transparent
                            ),
                            center = center,
                            radius = outerRadius
                        ),
                        radius = outerRadius,
                        center = center
                    )

                    // Subtle bezel ticks
                    for (i in 0 until 24) {
                        val angleRad = (i * 15.0 - 90.0) * (PI / 180.0)
                        val isQuarter = i % 6 == 0
                        val r0 = outerRadius - if (isQuarter) 8.dp.toPx() else 4.dp.toPx()
                        val r1 = outerRadius - 2.dp.toPx()
                        drawLine(
                            color = if (isQuarter) {
                                (if (isDark) ReferencePrimaryBtnBorderDark else DeltaRunTrackAccentLight).copy(alpha = 0.7f)
                            } else {
                                mutedInk.copy(alpha = if (isDark) 0.18f else 0.22f)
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

                    val ringInset = 12.dp.toPx()
                    val ringArcSize = Size(size.width - ringInset * 2f, size.height - ringInset * 2f)
                    drawCircle(
                        color = trackBg.copy(alpha = if (isDark) 0.65f else 0.72f),
                        radius = (size.minDimension - ringInset * 2f) / 2f,
                        center = center,
                        style = Stroke(width = stroke)
                    )

                    rotate(degrees = orbitalAngle, pivot = center) {
                        // Primary sweeping crimson arc
                        drawArc(
                            color = arcPrimary,
                            startAngle = -85f,
                            sweepAngle = 250f * ringProgress.value,
                            useCenter = false,
                            topLeft = Offset(ringInset, ringInset),
                            size = ringArcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }

                    // Counter-sweeping inner gold accent arc
                    val innerInset = 24.dp.toPx()
                    val innerSize = Size(size.width - innerInset * 2f, size.height - innerInset * 2f)
                    rotate(degrees = -orbitalAngle * 0.5f, pivot = center) {
                        drawArc(
                            color = arcGold.copy(alpha = 0.92f),
                            startAngle = 35f,
                            sweepAngle = 110f * ringProgress.value,
                            useCenter = false,
                            topLeft = Offset(innerInset, innerInset),
                            size = innerSize,
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }

                // Official circular DeltaRun emblem with frosted bezel & reveal sheen
                Box(
                    modifier = Modifier
                        .size(152.dp)
                        .clip(CircleShape)
                        .background(
                            if (isDark) {
                                Brush.linearGradient(
                                    listOf(
                                        Color(0xFF281118),
                                        Color(0xFF471521)
                                    )
                                )
                            } else {
                                Brush.linearGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.94f),
                                        SplashTrackCrimson.copy(alpha = 0.22f)
                                    )
                                )
                            }
                        )
                        .padding(3.dp)
                        .clip(CircleShape)
                        .drawWithContent {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val revealRadius = (size.minDimension / 2f) * logoReveal.value
                            val revealPath = Path().apply {
                                addOval(
                                    Rect(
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
                                                Color.White.copy(alpha = if (isDark) 0.28f else 0.48f),
                                                arcGold.copy(alpha = 0.16f),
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
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("splash_logo_image")
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .alpha(textAlpha.value)
                    .offset { IntOffset(0, textSlide.value.dp.roundToPx()) }
            ) {
                Text(
                    text = stringResource(R.string.app_name).uppercase(),
                    style = TextStyle(
                        fontFamily = RobotoCondensedFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 42.sp,
                        letterSpacing = 3.2.sp,
                        color = primaryInk
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = stringResource(R.string.brand_tagline).uppercase(),
                    style = TextStyle(
                        fontFamily = RobotoCondensedFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        letterSpacing = 2.0.sp,
                        color = mutedInk
                    ),
                    textAlign = TextAlign.Center
                )
            }
        }

        // Bottom boot progress line + BY LUCKYDEV caption
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 26.dp)
                .alpha(footerAlpha.value)
                .offset { IntOffset(0, footerSlide.value.dp.roundToPx()) }
                .testTag("splash_branding_footer")
        ) {
            Box(
                modifier = Modifier
                    .width(156.dp)
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(trackBg)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(bootProgress.value.coerceIn(0.05f, 1f))
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(arcPrimary, arcPrimary.copy(alpha = 0.85f), arcGold)
                            )
                        )
                )
            }

            Text(
                text = stringResource(
                    R.string.splash_by_developer,
                    stringResource(R.string.developer_brand)
                ).uppercase(),
                style = TextStyle(
                    fontFamily = RobotoCondensedFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    letterSpacing = 1.6.sp,
                    color = mutedInk
                )
            )
        }
    }
}
