package com.luckydev.athletimer.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.luckydev.athletimer.R
import com.luckydev.athletimer.share.HighlightCardTheme
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors

@Composable
internal fun ShareStatsPreviewCard(
    previewBitmap: Bitmap?,
    selectedTheme: HighlightCardTheme,
    aspectRatio: Float
) {
    val colors = LocalAthletimerColors.current
    Box(
        modifier = Modifier
            .widthIn(max = 310.dp)
            .heightIn(max = 395.dp)
            .aspectRatio(aspectRatio)
            .clip(RoundedCornerShape(22.dp))
            .border(1.5.dp, colors.divider, RoundedCornerShape(22.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (selectedTheme == HighlightCardTheme.TRANSPARENT_STICKER) {
            CheckerboardBackdrop(modifier = Modifier.fillMaxSize())
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.secondaryBackground)
            )
        }

        previewBitmap?.let { bmp ->
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = stringResource(R.string.share_stats_studio_title),
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        } ?: CircularProgressIndicator(
            color = colors.accent,
            modifier = Modifier.size(32.dp)
        )
    }
}
