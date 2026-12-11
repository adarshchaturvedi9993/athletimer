package com.luckydev.athletimer.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.athletimer.R
import com.luckydev.athletimer.ui.components.AthletimerMark
import com.luckydev.athletimer.ui.theme.BebasNeueFontFamily
import com.luckydev.athletimer.ui.theme.BurgundyBg
import com.luckydev.athletimer.ui.theme.BurgundyRoseAccent
import com.luckydev.athletimer.ui.theme.CreamAccent
import com.luckydev.athletimer.ui.theme.CreamPrimaryText
import com.luckydev.athletimer.ui.theme.CreamSecondaryText
import com.luckydev.athletimer.ui.theme.InterFontFamily
import com.luckydev.athletimer.ui.theme.MaroonPrimary
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    isAppReady: Boolean,
    onFinished: () -> Unit
) {
    val contentAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.86f) }
    val ringProgress = remember { Animatable(0f) }

    val infiniteTransition = rememberInfiniteTransition(label = "splash_glow")
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.55f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse"
    )

    LaunchedEffect(Unit) {
        contentAlpha.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
        )
    }

    LaunchedEffect(Unit) {
        logoScale.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing)
        )
    }

    LaunchedEffect(Unit) {
        ringProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 760, easing = LinearEasing)
        )
    }

    LaunchedEffect(isAppReady) {
        if (isAppReady) {
            delay(850L)
            contentAlpha.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
            )
            onFinished()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(MaroonPrimary.copy(alpha = 0.42f), BurgundyBg)
                )
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .alpha(contentAlpha.value)
                .scale(logoScale.value)
        ) {
            Box(
                modifier = Modifier.size(172.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 3.5.dp.toPx()
                    val pad = stroke / 2f
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val outerRadius = size.minDimension / 2f
                    drawCircle(
                        color = BurgundyRoseAccent.copy(alpha = glowPulse * 0.28f),
                        radius = outerRadius + 7.dp.toPx(),
                        center = center,
                        style = Stroke(width = 6.dp.toPx())
                    )
                    // Subtle precision bezel tick marks around splash ring
                    for (i in 0 until 24) {
                        val angleRad = (i * 15.0 - 90.0) * (kotlin.math.PI / 180.0)
                        val r0 = outerRadius - if (i % 6 == 0) 8.dp.toPx() else 4.dp.toPx()
                        val r1 = outerRadius - 1.dp.toPx()
                        drawLine(
                            color = CreamAccent.copy(alpha = if (i % 6 == 0) 0.42f else 0.18f),
                            start = Offset(
                                center.x + (r0 * kotlin.math.cos(angleRad)).toFloat(),
                                center.y + (r0 * kotlin.math.sin(angleRad)).toFloat()
                            ),
                            end = Offset(
                                center.x + (r1 * kotlin.math.cos(angleRad)).toFloat(),
                                center.y + (r1 * kotlin.math.sin(angleRad)).toFloat()
                            ),
                            strokeWidth = if (i % 6 == 0) 2.dp.toPx() else 1.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                    drawCircle(
                        color = BurgundyRoseAccent.copy(alpha = 0.24f),
                        radius = (size.minDimension - stroke) / 2f,
                        center = center,
                        style = Stroke(width = stroke)
                    )
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(CreamAccent, BurgundyRoseAccent, CreamAccent),
                            center = center
                        ),
                        startAngle = -90f,
                        sweepAngle = 360f * ringProgress.value,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }

                AthletimerMark(
                    accentColor = CreamAccent,
                    secondaryColor = BurgundyRoseAccent,
                    sweepDegrees = 120f + 200f * ringProgress.value,
                    modifier = Modifier.size(94.dp)
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text = stringResource(R.string.app_name).uppercase(),
                style = TextStyle(
                    fontFamily = BebasNeueFontFamily,
                    fontSize = 48.sp,
                    letterSpacing = 6.sp,
                    color = CreamPrimaryText
                ),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.brand_tagline),
                style = TextStyle(
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    letterSpacing = 2.6.sp,
                    color = CreamAccent
                ),
                textAlign = TextAlign.Center
            )
        }

        Text(
            text = stringResource(R.string.developer_brand).uppercase(),
            style = TextStyle(
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                letterSpacing = 2.sp,
                color = CreamSecondaryText.copy(alpha = 0.78f)
            ),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 28.dp)
                .alpha(contentAlpha.value)
        )
    }
}
