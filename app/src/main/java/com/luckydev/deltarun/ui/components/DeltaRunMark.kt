package com.luckydev.deltarun.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.luckydev.deltarun.R

@Composable
fun DeltaRunMark(
    accentColor: Color,
    @Suppress("UNUSED_PARAMETER") secondaryColor: Color,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") sweepDegrees: Float = 265f,
    isActive: Boolean = false,
    animationsEnabled: Boolean = true
) {
    val pulseAlpha = if (isActive && animationsEnabled) {
        val infiniteTransition = rememberInfiniteTransition(label = "brand_mark_pulse")
        val animAlpha by infiniteTransition.animateFloat(
            initialValue = 0.14f,
            targetValue = 0.42f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "brand_mark_alpha"
        )
        animAlpha
    } else {
        0f
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        if (pulseAlpha > 0f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = pulseAlpha),
                            accentColor.copy(alpha = 0f)
                        )
                    ),
                    radius = size.minDimension * 0.64f
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .shadow(elevation = if (isActive) 6.dp else 3.dp, shape = CircleShape, clip = false)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (isActive) 0.55f else 0.35f),
                            accentColor.copy(alpha = if (isActive) 0.35f else 0.14f)
                        )
                    )
                )
                .padding(1.5.dp)
                .clip(CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.deltarun_brand_logo_round),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("deltarun_brand_mark_image")
            )
        }
    }
}
