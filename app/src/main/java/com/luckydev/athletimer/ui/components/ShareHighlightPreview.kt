package com.luckydev.athletimer.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.athletimer.R
import com.luckydev.athletimer.share.HighlightCardTheme
import com.luckydev.athletimer.share.HighlightTemplateStyle
import com.luckydev.athletimer.share.RunHighlightBitmapRenderer
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors
import com.luckydev.athletimer.ui.theme.StudioCheckerDarkDarkTheme
import com.luckydev.athletimer.ui.theme.StudioCheckerLightDarkTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun ShareHighlightTemplateGrid(
    state: ShareHighlightStudioState,
    isShareUnlocked: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val data = state.data
    val activeConfig = state.activeConfig

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(
            items = HighlightTemplateStyle.entries,
            key = { it.id }
        ) { style ->
            val isSelected = style == state.selectedStyle
            val cacheKey = remember(
                style.id,
                state.selectedRatio.name,
                state.headlineInput,
                state.showPromoFooter,
                state.resolvedLocationTitle,
                state.resolvedLocationSubtitle,
                data.sessionId,
                data.elapsedTimeMs,
                data.effectiveDistanceCm,
                data.routePoints.size,
                state.routeMapSnapshots.cacheToken
            ) {
                "${style.id}_${state.selectedRatio.name}_${state.headlineInput.hashCode()}_${state.showPromoFooter}_${state.resolvedLocationTitle.hashCode()}_${state.resolvedLocationSubtitle.hashCode()}_${data.sessionId}_${data.elapsedTimeMs}_${data.effectiveDistanceCm}_${data.routePoints.size}_${state.routeMapSnapshots.cacheToken}"
            }

            var thumbBitmap by remember(cacheKey) {
                mutableStateOf(state.thumbnailCache[cacheKey])
            }

            LaunchedEffect(cacheKey) {
                if (thumbBitmap == null) {
                    val styleConfig = activeConfig.copy(
                        theme = if (style.isTransparent) {
                            HighlightCardTheme.TRANSPARENT_STICKER
                        } else {
                            HighlightCardTheme.SATELLITE_CRIMSON
                        },
                        templateStyle = style
                    )
                    val rendered = withContext(Dispatchers.Default) {
                        RunHighlightBitmapRenderer.render(
                            context = context,
                            data = data,
                            config = styleConfig,
                            mapSnapshots = state.routeMapSnapshots,
                            scaleFactor = 0.28f
                        )
                    }
                    state.thumbnailCache[cacheKey] = rendered
                    thumbBitmap = rendered
                }
            }

            TemplateGalleryTile(
                style = style,
                aspectRatio = state.selectedRatio.ratio,
                thumbnail = thumbBitmap,
                isSelected = isSelected,
                isLocked = !isShareUnlocked,
                onClick = { state.selectedStyle = style }
            )
        }
    }
}

@Composable
private fun TemplateGalleryTile(
    style: HighlightTemplateStyle,
    aspectRatio: Float,
    thumbnail: Bitmap?,
    isSelected: Boolean,
    isLocked: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalAthletimerColors.current
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .clip(shape)
            .border(
                width = if (isSelected) 2.5.dp else 1.dp,
                color = if (isSelected) colors.brandAccent else colors.divider,
                shape = shape
            )
            .clickable(onClick = onClick)
            .testTag("share_template_${style.id}")
    ) {
        if (style.isTransparent) {
            CheckerboardBackdrop(modifier = Modifier.fillMaxSize())
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.cardBackground)
            )
        }

        if (thumbnail != null && !thumbnail.isRecycled) {
            Image(
                bitmap = thumbnail.asImageBitmap(),
                contentDescription = style.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = style.displayName,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (style.isTransparent) Color.White.copy(alpha = 0.68f) else colors.secondaryText,
                        fontWeight = FontWeight.SemiBold
                    ),
                    textAlign = TextAlign.Center
                )
            }
        }

        // Top-Left Badges ("NEW" pill or small Lock indicator)
        if (style.isFeaturedNew) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = colors.brandAccent,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.share_badge_new),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 10.sp,
                        letterSpacing = 0.6.sp
                    ),
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }
        } else if (isLocked) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.size(13.dp)
                )
            }
        }

        // Top-Right Selection Check Circle
        if (isSelected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(colors.brandAccent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = style.displayName,
                    tint = Color.White,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
internal fun CheckerboardBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cell = 13.dp.toPx().coerceAtLeast(12f)
        val cols = (size.width / cell).toInt() + 1
        val rows = (size.height / cell).toInt() + 1
        val light = StudioCheckerLightDarkTheme
        val dark = StudioCheckerDarkDarkTheme
        for (r in 0..rows) {
            for (c in 0..cols) {
                drawRect(
                    color = if ((r + c) % 2 == 0) light else dark,
                    topLeft = Offset(c * cell, r * cell),
                    size = Size(cell, cell)
                )
            }
        }
    }
}
