package com.luckydev.deltarun.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.luckydev.deltarun.R

@Composable
fun DeltaRunMark(
    @Suppress("UNUSED_PARAMETER") accentColor: Color,
    @Suppress("UNUSED_PARAMETER") secondaryColor: Color,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") sweepDegrees: Float = 265f
) {
    Box(
        modifier = modifier
            .shadow(elevation = 2.dp, shape = CircleShape, clip = false)
            .clip(CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.deltarun_brand_logo_round),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .testTag("deltarun_brand_mark_image")
        )
    }
}
