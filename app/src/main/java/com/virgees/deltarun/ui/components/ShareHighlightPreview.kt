package com.virgees.deltarun.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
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
import com.virgees.deltarun.R
import com.virgees.deltarun.share.HighlightCardTheme
import com.virgees.deltarun.share.HighlightTemplateStyle
import com.virgees.deltarun.share.RunHighlightBitmapRenderer
import com.virgees.deltarun.ui.theme.EmeraldBadge
import com.virgees.deltarun.ui.theme.EmeraldMintText
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.ui.theme.StudioCheckerDarkDarkTheme
import com.virgees.deltarun.ui.theme.StudioCheckerLightDarkTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun ShareHighlightTemplateGrid(
    state: ShareHighlightStudioState,
    unlockedTemplateIds: Set<String>,
    onLockedTemplateClick: (HighlightTemplateStyle) -> Unit,
    modifier: Modifier = Modifier
) {
    val freeTemplates = HighlightTemplateStyle.freeTemplates
    val proTemplates = HighlightTemplateStyle.proTemplates
    val unlockedProCount = proTemplates.count { unlockedTemplateIds.contains(it.id) }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 156.dp),
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "header_free", span = { GridItemSpan(maxLineSpan) }) {
            StudioGroupHeader(
                title = stringResource(R.string.share_templates_free_group),
                trailingBadge = stringResource(R.string.share_template_free_badge)
            )
        }

        items(
            items = freeTemplates,
            key = { it.id }
        ) { style ->
            TemplateGridTileItem(
                state = state,
                style = style,
                isLocked = false,
                isProUnlocked = false,
                onClick = { state.selectedStyle = style }
            )
        }

        item(key = "header_pro", span = { GridItemSpan(maxLineSpan) }) {
            Box(modifier = Modifier.padding(top = 8.dp)) {
                StudioGroupHeader(
                    title = stringResource(R.string.share_templates_pro_group),
                    trailingBadge = "$unlockedProCount/${proTemplates.size}"
                )
            }
        }

        items(
            items = proTemplates,
            key = { it.id }
        ) { style ->
            val isUnlocked = HighlightTemplateStyle.isTemplateUnlocked(style, unlockedTemplateIds)
            TemplateGridTileItem(
                state = state,
                style = style,
                isLocked = !isUnlocked,
                isProUnlocked = isUnlocked,
                onClick = {
                    if (isUnlocked) {
                        state.selectedStyle = style
                    } else {
                        onLockedTemplateClick(style)
                    }
                }
            )
        }
    }
}

@Composable
private fun TemplateGridTileItem(
    state: ShareHighlightStudioState,
    style: HighlightTemplateStyle,
    isLocked: Boolean,
    isProUnlocked: Boolean,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val data = state.data
    val activeConfig = state.activeConfig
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
                runCatching {
                    RunHighlightBitmapRenderer.render(
                        context = context,
                        data = data,
                        config = styleConfig,
                        mapSnapshots = state.routeMapSnapshots,
                        scaleFactor = 0.28f
                    )
                }.getOrNull()
            }
            if (rendered != null) {
                state.thumbnailCache[cacheKey] = rendered
                thumbBitmap = rendered
            }
        }
    }

    TemplateGalleryTile(
        style = style,
        aspectRatio = state.selectedRatio.ratio,
        thumbnail = thumbBitmap,
        isSelected = isSelected,
        isLocked = isLocked,
        isProUnlocked = isProUnlocked,
        onClick = onClick
    )
}

@Composable
private fun TemplateGalleryTile(
    style: HighlightTemplateStyle,
    aspectRatio: Float,
    thumbnail: Bitmap?,
    isSelected: Boolean,
    isLocked: Boolean,
    isProUnlocked: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val shape = RoundedCornerShape(20.dp)
    val selectedBorderColor = if (colors.isDark) ReferencePrimaryBtnBorderDark else colors.accent
    val defaultBorderColor = if (colors.isDark) ReferenceModalBorderDark else colors.hairline
    val tileFill = if (colors.isDark) ReferenceModalFillDark else colors.cardBackground
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .clip(shape)
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) selectedBorderColor else defaultBorderColor,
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
                    .background(tileFill)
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

        // Top-Left Badges ("WATCH AD" amber pill, "UNLOCKED" emerald pill, or "NEW" crimson pill)
        when {
            isLocked -> {
                Surface(
                    shape = CircleShape,
                    color = ReferenceAmberSolid,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .testTag("share_template_${style.id}_locked")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = stringResource(R.string.share_template_watch_ad_badge),
                            tint = ReferenceAmberInk,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = stringResource(R.string.share_template_watch_ad_badge),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = ReferenceAmberInk,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 9.5.sp,
                                letterSpacing = 0.5.sp
                            )
                        )
                    }
                }
            }
            isProUnlocked -> {
                Surface(
                    shape = CircleShape,
                    color = if (colors.isDark) ReferenceEmeraldBgDark else EmeraldBadge.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, (if (colors.isDark) ReferenceEmeraldBright else colors.success).copy(alpha = 0.8f)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = stringResource(R.string.share_template_unlocked_badge),
                            tint = if (colors.isDark) ReferenceEmeraldBright else colors.success,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = stringResource(R.string.share_template_unlocked_badge),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (colors.isDark) ReferenceEmeraldBright else EmeraldMintText,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 9.5.sp,
                                letterSpacing = 0.5.sp
                            )
                        )
                    }
                }
            }
            style.isFeaturedNew -> {
                Surface(
                    shape = CircleShape,
                    color = if (colors.isDark) ReferencePrimaryBtnTopDark else colors.accent,
                    border = BorderStroke(0.75.dp, if (colors.isDark) ReferencePrimaryBtnBorderDark else Color.Transparent),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.share_badge_new),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 9.5.sp,
                            letterSpacing = 0.6.sp
                        ),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Top-Right Selection Check Circle
        if (isSelected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(if (colors.isDark) ReferencePrimaryBtnTopDark else colors.accent)
                    .border(1.dp, if (colors.isDark) ReferencePrimaryBtnBorderDark else Color.White, CircleShape),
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
