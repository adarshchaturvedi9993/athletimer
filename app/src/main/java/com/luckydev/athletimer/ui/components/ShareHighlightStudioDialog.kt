package com.luckydev.athletimer.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.location.Address
import android.location.Geocoder
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.luckydev.athletimer.R
import com.luckydev.athletimer.ads.AdLoadStatus
import com.luckydev.athletimer.map.TileLookupResult
import com.luckydev.athletimer.share.HighlightAspectRatio
import com.luckydev.athletimer.share.HighlightCardTheme
import com.luckydev.athletimer.share.HighlightShareConfig
import com.luckydev.athletimer.share.HighlightShareData
import com.luckydev.athletimer.share.HighlightTemplateStyle
import com.luckydev.athletimer.share.RunHighlightBitmapRenderer
import com.luckydev.athletimer.share.ShareDispatchResult
import com.luckydev.athletimer.share.SocialShareDispatcher
import com.luckydev.athletimer.share.buildPromoShareCaption
import com.luckydev.athletimer.util.AthletimerLog
import com.luckydev.athletimer.ui.theme.BebasNeueFontFamily
import com.luckydev.athletimer.ui.theme.InstagramStudioGrad1
import com.luckydev.athletimer.ui.theme.InstagramStudioGrad2
import com.luckydev.athletimer.ui.theme.InstagramStudioGrad3
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors
import com.luckydev.athletimer.ui.theme.StudioCheckerDarkDarkTheme
import com.luckydev.athletimer.ui.theme.StudioCheckerLightDarkTheme
import com.luckydev.athletimer.ui.theme.WhatsAppGradStart
import com.luckydev.athletimer.ui.theme.WhatsAppStudioEnd
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

@Composable
fun ShareHighlightStudioDialog(
    data: HighlightShareData,
    showCentiseconds: Boolean,
    tileLookup: (Int, Int, Int) -> TileLookupResult?,
    isShareUnlocked: Boolean = true,
    rewardedAdStatus: AdLoadStatus = AdLoadStatus.IDLE,
    isNetworkConnected: Boolean = true,
    onWatchRewardedAd: (onUnlocked: () -> Unit) -> Unit = { it() },
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var selectedStyle by remember(data.sessionId) {
        mutableStateOf(
            if (data.hasGpsRoute) {
                HighlightTemplateStyle.LIGHT_MAP_POSTER
            } else {
                HighlightTemplateStyle.STAMP_TICKET
            }
        )
    }
    var selectedRatio by remember(data.sessionId) {
        mutableStateOf(HighlightAspectRatio.STORY_9_16)
    }
    var headlineInput by remember(data.sessionId) {
        mutableStateOf(data.defaultHeadline())
    }
    var showPromoFooter by remember(data.sessionId) { mutableStateOf(true) }
    var showCustomizePanel by remember(data.sessionId) { mutableStateOf(false) }

    var resolvedLocationTitle by remember(data.sessionId) { mutableStateOf("") }
    var resolvedLocationSubtitle by remember(data.sessionId) { mutableStateOf("") }

    // Async reverse-geocoding for GPS runs so Location Tag & Satellite cards display real place names
    LaunchedEffect(data.sessionId) {
        val anchor = data.routePoints.firstOrNull()
        if (anchor != null) {
            val pair = withTimeoutOrNull(2_500L) {
                resolveLocationLabels(context, anchor.latitude, anchor.longitude)
            }
            if (pair != null) {
                resolvedLocationTitle = pair.first
                resolvedLocationSubtitle = pair.second
            }
        }
    }

    val activeConfig = remember(
        selectedStyle,
        selectedRatio,
        headlineInput,
        showPromoFooter,
        resolvedLocationTitle,
        resolvedLocationSubtitle
    ) {
        HighlightShareConfig(
            theme = if (selectedStyle.isTransparent) {
                HighlightCardTheme.TRANSPARENT_STICKER
            } else {
                HighlightCardTheme.SATELLITE_CRIMSON
            },
            aspectRatio = selectedRatio,
            headline = headlineInput,
            showRouteProfile = true,
            showSecondaryMetrics = true,
            showPromoFooter = showPromoFooter,
            templateStyle = selectedStyle,
            locationTitle = resolvedLocationTitle,
            locationSubtitle = resolvedLocationSubtitle
        )
    }

    val thumbnailCache = remember { mutableStateMapOf<String, Bitmap>() }
    DisposableEffect(Unit) {
        onDispose {
            thumbnailCache.values.forEach { bmp ->
                if (!bmp.isRecycled) bmp.recycle()
            }
            thumbnailCache.clear()
        }
    }

    var isExporting by remember { mutableStateOf(false) }

    val chooserTitle = stringResource(R.string.share_chooser_title)
    val savedMsg = stringResource(R.string.share_saved_gallery_msg)
    val captionCopiedMsg = stringResource(R.string.share_caption_copied_msg)
    val stickerCopiedMsg = stringResource(R.string.share_sticker_copied_msg)
    val igFallbackMsg = stringResource(R.string.share_ig_fallback_msg)
    val waFallbackMsg = stringResource(R.string.share_whatsapp_fallback_msg)
    val noAppMsg = stringResource(R.string.connect_open_error)

    val executeCaptionCopy: () -> Unit = {
        val caption = buildPromoShareCaption(data, headlineInput, showCentiseconds)
        SocialShareDispatcher.copyCaption(context, caption)
        Toast.makeText(context, captionCopiedMsg, Toast.LENGTH_SHORT).show()
    }

    val executeExport: (target: String) -> Unit = { target ->
        if (target == "copy_caption") {
            executeCaptionCopy()
        } else if (!isExporting) {
            isExporting = true
            coroutineScope.launch {
                var fullBitmap: Bitmap? = null
                try {
                    val caption = buildPromoShareCaption(data, headlineInput, showCentiseconds)
                    val renderedBitmap = withContext(Dispatchers.Default) {
                        RunHighlightBitmapRenderer.render(
                            context = context,
                            data = data,
                            config = activeConfig,
                            tileLookup = tileLookup,
                            scaleFactor = 1f
                        )
                    }
                    fullBitmap = renderedBitmap
                    val stem = "athletimer_${selectedStyle.id}_${data.distance.code.lowercase()}"
                    when (target) {
                        "save" -> {
                            val result = withContext(Dispatchers.IO) {
                                SocialShareDispatcher.saveToGalleryZeroPermission(
                                    context = context,
                                    bitmap = renderedBitmap,
                                    fallbackCaption = caption,
                                    chooserTitle = chooserTitle,
                                    fileStem = stem
                                )
                            }
                            when (result) {
                                ShareDispatchResult.SAVED_TO_GALLERY ->
                                    Toast.makeText(context, savedMsg, Toast.LENGTH_SHORT).show()
                                ShareDispatchResult.NO_TARGET_APP ->
                                    Toast.makeText(context, noAppMsg, Toast.LENGTH_SHORT).show()
                                else -> Unit
                            }
                        }
                        "clipboard" -> {
                            val uri = withContext(Dispatchers.IO) {
                                SocialShareDispatcher.writeBitmapToShareUri(
                                    context = context,
                                    bitmap = renderedBitmap,
                                    fileStem = stem
                                )
                            }
                            val copied = SocialShareDispatcher.copyStickerUriToClipboard(
                                context = context,
                                imageUri = uri,
                                label = "Athletimer ${selectedStyle.displayName}"
                            )
                            Toast.makeText(
                                context,
                                if (copied) stickerCopiedMsg else noAppMsg,
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        else -> {
                            val uri = withContext(Dispatchers.IO) {
                                SocialShareDispatcher.writeBitmapToShareUri(
                                    context = context,
                                    bitmap = renderedBitmap,
                                    fileStem = stem
                                )
                            }
                            val result = when (target) {
                                "ig_story" -> SocialShareDispatcher.shareToInstagramStory(
                                    context = context,
                                    imageUri = uri,
                                    isTransparentSticker = selectedStyle.isTransparent,
                                    fallbackCaption = caption,
                                    chooserTitle = chooserTitle
                                )
                                "whatsapp" -> SocialShareDispatcher.shareToWhatsApp(
                                    context = context,
                                    imageUri = uri,
                                    caption = caption,
                                    chooserTitle = chooserTitle
                                )
                                else -> {
                                    val ok = SocialShareDispatcher.launchSystemChooser(
                                        context = context,
                                        imageUri = uri,
                                        caption = caption,
                                        chooserTitle = chooserTitle,
                                        subject = "Athletimer Run Highlight"
                                    )
                                    if (ok) ShareDispatchResult.OPENED_DIRECT else ShareDispatchResult.NO_TARGET_APP
                                }
                            }
                            when (result) {
                                ShareDispatchResult.OPENED_SYSTEM_CHOOSER_FALLBACK -> {
                                    val msg = when (target) {
                                        "ig_story" -> igFallbackMsg
                                        "whatsapp" -> waFallbackMsg
                                        else -> null
                                    }
                                    if (msg != null) Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                }
                                ShareDispatchResult.NO_TARGET_APP ->
                                    Toast.makeText(context, noAppMsg, Toast.LENGTH_SHORT).show()
                                else -> Unit
                            }
                        }
                    }
                } catch (t: Throwable) {
                    AthletimerLog.w("ShareHighlightStudioDialog", "Failed exporting highlight share image target=$target", t)
                    Toast.makeText(context, noAppMsg, Toast.LENGTH_SHORT).show()
                } finally {
                    isExporting = false
                    fullBitmap?.recycle()
                }
            }
        }
    }

    val dispatchExport: (target: String) -> Unit = { target ->
        if (!isExporting) {
            if (isShareUnlocked) {
                executeExport(target)
            } else {
                onWatchRewardedAd {
                    executeExport(target)
                }
            }
        }
    }

    val colors = LocalAthletimerColors.current
    val onBrandContent = Color.White

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = colors.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                // Athletimer Share Studio Top App Bar: X  [AthletimerMark] SHARE ACTIVITY  [Customize]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onDismiss)
                                .testTag("share_studio_close"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.action_close),
                                tint = colors.primaryText,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        AthletimerMark(
                            accentColor = colors.brandAccent,
                            secondaryColor = colors.accent,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = stringResource(R.string.share_templates_title),
                            style = TextStyle(
                                fontFamily = BebasNeueFontFamily,
                                fontSize = 23.sp,
                                letterSpacing = 1.4.sp,
                                color = colors.primaryText
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (showCustomizePanel) colors.brandAccent.copy(alpha = 0.16f) else colors.cardBackground,
                        border = BorderStroke(
                            1.dp,
                            if (showCustomizePanel) colors.brandAccent else colors.divider
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .clickable { showCustomizePanel = !showCustomizePanel }
                            .testTag("share_customize_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = stringResource(R.string.share_customize_cta),
                                tint = if (showCustomizePanel) colors.brandAccent else colors.primaryText,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.share_customize_cta),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = if (showCustomizePanel) colors.brandAccent else colors.primaryText,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                    }
                }

                // Expandable Customization Drawer (Title, Ratio, Brand Toggle)
                AnimatedVisibility(
                    visible = showCustomizePanel,
                    enter = expandVertically(),
                    exit = shrinkVertically()
                ) {
                    CustomizeTemplateDrawer(
                        data = data,
                        headlineInput = headlineInput,
                        selectedRatio = selectedRatio,
                        showPromoFooter = showPromoFooter,
                        onHeadlineChange = { headlineInput = it },
                        onRatioSelect = { selectedRatio = it },
                        onTogglePromoFooter = { showPromoFooter = !showPromoFooter }
                    )
                }

                // 2-Column Vertical Template Gallery
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = HighlightTemplateStyle.entries,
                        key = { it.id }
                    ) { style ->
                        val isSelected = style == selectedStyle
                        val cacheKey = remember(
                            style.id,
                            selectedRatio.name,
                            headlineInput,
                            showPromoFooter,
                            resolvedLocationTitle,
                            resolvedLocationSubtitle,
                            data.sessionId,
                            data.elapsedTimeMs,
                            data.effectiveDistanceCm,
                            data.routePoints.size
                        ) {
                            "${style.id}_${selectedRatio.name}_${headlineInput.hashCode()}_${showPromoFooter}_${resolvedLocationTitle.hashCode()}_${resolvedLocationSubtitle.hashCode()}_${data.sessionId}_${data.elapsedTimeMs}_${data.effectiveDistanceCm}_${data.routePoints.size}"
                        }

                        var thumbBitmap by remember(cacheKey) {
                            mutableStateOf(thumbnailCache[cacheKey])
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
                                        tileLookup = tileLookup,
                                        scaleFactor = 0.28f
                                    )
                                }
                                thumbnailCache[cacheKey] = rendered
                                thumbBitmap = rendered
                            }
                        }

                        TemplateGalleryTile(
                            style = style,
                            aspectRatio = selectedRatio.ratio,
                            thumbnail = thumbBitmap,
                            isSelected = isSelected,
                            isLocked = !isShareUnlocked,
                            onClick = { selectedStyle = style }
                        )
                    }
                }

                if (isExporting) {
                    LinearProgressIndicator(
                        color = colors.brandAccent,
                        trackColor = colors.divider,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                    )
                } else {
                    HorizontalDivider(color = colors.divider, thickness = 1.dp)
                }

                // Bottom Action Area
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.secondaryBackground)
                        .padding(top = 10.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!isShareUnlocked) {
                        RewardUnlockInlineBar(
                            isExporting = isExporting,
                            rewardedAdStatus = rewardedAdStatus,
                            isNetworkConnected = isNetworkConnected,
                            onWatchAdClick = { onWatchRewardedAd {} }
                        )
                    }

                    AthletimerTemplateBottomDock(
                        isExporting = isExporting,
                        onAction = dispatchExport
                    )
                }
            }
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
private fun CustomizeTemplateDrawer(
    data: HighlightShareData,
    headlineInput: String,
    selectedRatio: HighlightAspectRatio,
    showPromoFooter: Boolean,
    onHeadlineChange: (String) -> Unit,
    onRatioSelect: (HighlightAspectRatio) -> Unit,
    onTogglePromoFooter: () -> Unit
) {
    val colors = LocalAthletimerColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.secondaryBackground)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val ratios = listOf(
                HighlightAspectRatio.STORY_9_16 to stringResource(R.string.share_ratio_story),
                HighlightAspectRatio.FEED_4_5 to stringResource(R.string.share_ratio_feed),
                HighlightAspectRatio.SQUARE_1_1 to stringResource(R.string.share_ratio_square)
            )
            ratios.forEach { (ratio, label) ->
                val active = selectedRatio == ratio
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) colors.brandAccent.copy(alpha = 0.16f) else colors.cardBackground,
                    border = BorderStroke(1.dp, if (active) colors.brandAccent else colors.divider),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onRatioSelect(ratio) }
                        .testTag("share_ratio_${ratio.name.lowercase()}")
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (active) colors.brandAccent else colors.secondaryText,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = headlineInput,
                onValueChange = { if (it.length <= 36) onHeadlineChange(it) },
                label = { Text(stringResource(R.string.share_headline_label)) },
                placeholder = { Text(stringResource(R.string.share_headline_placeholder)) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.brandAccent,
                    unfocusedBorderColor = colors.divider,
                    focusedLabelColor = colors.brandAccent,
                    unfocusedLabelColor = colors.secondaryText,
                    focusedTextColor = colors.primaryText,
                    unfocusedTextColor = colors.primaryText
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("share_headline_input")
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (showPromoFooter) colors.brandAccent.copy(alpha = 0.16f) else colors.cardBackground,
                border = BorderStroke(1.dp, if (showPromoFooter) colors.brandAccent else colors.divider),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onTogglePromoFooter)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (showPromoFooter) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = colors.brandAccent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.share_toggle_brand),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.primaryText,
                            fontWeight = FontWeight.SemiBold
                        ),
                        maxLines = 1
                    )
                }
            }
        }

        val morningRunPreset = stringResource(R.string.share_preset_morning_run)
        val tempoPushPreset = stringResource(R.string.share_preset_tempo_push)
        val eveningMilesPreset = stringResource(R.string.share_preset_evening_miles)
        val raceReadyPreset = stringResource(R.string.share_preset_race_ready)
        val trackSessionPreset = stringResource(R.string.share_preset_track_session)
        val speedWorkPreset = stringResource(R.string.share_preset_speed_work)
        val presets = remember(
            data.hasGpsRoute,
            data.isPersonalBest,
            morningRunPreset,
            tempoPushPreset,
            eveningMilesPreset,
            raceReadyPreset,
            trackSessionPreset,
            speedWorkPreset
        ) {
            buildList {
                add(data.defaultHeadline())
                if (data.hasGpsRoute) {
                    add(morningRunPreset)
                    add(tempoPushPreset)
                    add(eveningMilesPreset)
                    add(raceReadyPreset)
                } else {
                    add(trackSessionPreset)
                    add(speedWorkPreset)
                    add(raceReadyPreset)
                }
            }.distinct()
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            presets.forEach { preset ->
                val isActive = headlineInput.equals(preset, ignoreCase = true)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isActive) colors.brandAccent.copy(alpha = 0.16f) else colors.cardBackground,
                    border = BorderStroke(1.dp, if (isActive) colors.brandAccent else colors.divider),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onHeadlineChange(preset) }
                ) {
                    Text(
                        text = preset,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (isActive) colors.brandAccent else colors.secondaryText,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp
                        ),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RewardUnlockInlineBar(
    isExporting: Boolean,
    rewardedAdStatus: AdLoadStatus,
    isNetworkConnected: Boolean,
    onWatchAdClick: () -> Unit
) {
    val colors = LocalAthletimerColors.current
    val unlockLabel = when {
        !isNetworkConnected -> stringResource(R.string.ad_status_offline)
        rewardedAdStatus == AdLoadStatus.LOADING -> stringResource(R.string.ad_status_loading)
        rewardedAdStatus == AdLoadStatus.UNAVAILABLE -> stringResource(R.string.ad_status_retry)
        else -> stringResource(R.string.share_reward_unlock_cta)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.cardBackground)
            .border(1.dp, colors.brandAccent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.Lock,
            contentDescription = null,
            tint = colors.brandAccent,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = stringResource(R.string.share_reward_gate_banner),
            style = MaterialTheme.typography.labelSmall.copy(
                color = colors.primaryText,
                fontSize = 11.sp
            ),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Button(
            onClick = onWatchAdClick,
            enabled = !isExporting,
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.brandAccent,
                contentColor = Color.White
            ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .height(40.dp)
                .testTag("share_unlock_rewarded_button")
        ) {
            if (rewardedAdStatus == AdLoadStatus.LOADING && isNetworkConnected) {
                CircularProgressIndicator(
                    strokeWidth = 2.dp,
                    color = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.PlayCircleFilled,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
            }
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = unlockLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AthletimerTemplateBottomDock(
    isExporting: Boolean,
    onAction: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        DockCircleVectorButton(
            label = stringResource(R.string.share_dock_copy_caption),
            icon = Icons.Filled.Link,
            enabled = !isExporting,
            testTag = "share_copy_caption_button",
            onClick = { onAction("copy_caption") }
        )
        DockCircleVectorButton(
            label = stringResource(R.string.share_dock_save),
            icon = Icons.Filled.Download,
            enabled = !isExporting,
            testTag = "share_save_png_button",
            onClick = { onAction("save") }
        )
        DockCircleVectorButton(
            label = stringResource(R.string.share_dock_copy_clipboard),
            icon = Icons.Filled.ContentCopy,
            enabled = !isExporting,
            testTag = "share_copy_clipboard_button",
            onClick = { onAction("clipboard") }
        )
        DockCircleDrawableButton(
            label = stringResource(R.string.share_dock_stories),
            drawableRes = R.drawable.ic_instagram_logo,
            bgBrush = Brush.linearGradient(
                listOf(InstagramStudioGrad1, InstagramStudioGrad2, InstagramStudioGrad3)
            ),
            enabled = !isExporting,
            testTag = "share_ig_story_button",
            onClick = { onAction("ig_story") }
        )
        DockCircleDrawableButton(
            label = stringResource(R.string.share_dock_whatsapp),
            drawableRes = R.drawable.ic_whatsapp_logo,
            bgBrush = Brush.linearGradient(listOf(WhatsAppGradStart, WhatsAppStudioEnd)),
            enabled = !isExporting,
            testTag = "share_whatsapp_button",
            onClick = { onAction("whatsapp") }
        )
        DockCircleVectorButton(
            label = stringResource(R.string.share_dock_more),
            icon = Icons.Filled.Share,
            enabled = !isExporting,
            testTag = "share_more_apps_button",
            onClick = { onAction("chooser") }
        )
    }
}

@Composable
private fun DockCircleVectorButton(
    label: String,
    icon: ImageVector,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val colors = LocalAthletimerColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .width(66.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 2.dp)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(54.dp)
                .clip(CircleShape)
                .background(colors.cardBackground)
                .border(1.dp, colors.divider, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label.replace("\n", " "),
                tint = colors.primaryText,
                modifier = Modifier.size(23.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = colors.primaryText.copy(alpha = 0.88f),
                fontSize = 11.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.Medium
            ),
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DockCircleDrawableButton(
    label: String,
    drawableRes: Int,
    bgBrush: Brush,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val colors = LocalAthletimerColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .width(66.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 2.dp)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(54.dp)
                .clip(CircleShape)
                .background(bgBrush),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(drawableRes),
                contentDescription = label.replace("\n", " "),
                tint = Color.Unspecified,
                modifier = Modifier.size(26.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = colors.primaryText.copy(alpha = 0.88f),
                fontSize = 11.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.Medium
            ),
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Suppress("DEPRECATION")
private suspend fun resolveLocationLabels(
    context: Context,
    lat: Double,
    lon: Double
): Pair<String, String>? {
    return try {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, Locale.getDefault())
        val address: Address? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { cont ->
                try {
                    geocoder.getFromLocation(lat, lon, 1) { addresses ->
                        if (cont.isActive) cont.resume(addresses.firstOrNull())
                    }
                } catch (t: Throwable) {
                    AthletimerLog.w("ShareHighlightStudioDialog", "Async Geocoder lookup failed", t)
                    if (cont.isActive) cont.resume(null)
                }
            }
        } else {
            withContext(Dispatchers.IO) {
                geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()
            }
        }
        if (address != null) {
            val city = listOfNotNull(
                address.locality,
                address.subAdminArea,
                address.featureName
            ).firstOrNull { it.isNotBlank() } ?: return null
            val region = listOfNotNull(
                address.adminArea,
                address.countryName
            ).firstOrNull { it.isNotBlank() }?.uppercase(Locale.getDefault()) ?: "OUTDOOR ROUTE"
            city to region
        } else {
            null
        }
    } catch (t: Throwable) {
        AthletimerLog.w("ShareHighlightStudioDialog", "Failed resolving route location labels", t)
        null
    }
}

@Composable
internal fun HighlightShareActionDock(
    isExporting: Boolean,
    isShareUnlocked: Boolean = true,
    rewardedAdStatus: AdLoadStatus = AdLoadStatus.IDLE,
    isNetworkConnected: Boolean = true,
    onWatchAdClick: () -> Unit = {},
    onExportTarget: (String) -> Unit
) {
    val colors = LocalAthletimerColors.current
    val primaryContentColor = if (colors.isDark) colors.background else Color.White
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, if (!isShareUnlocked) colors.accent.copy(alpha = 0.5f) else colors.divider),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!isShareUnlocked) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.accent.copy(alpha = 0.12f))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = stringResource(R.string.share_reward_gate_banner),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.primaryText,
                            fontWeight = FontWeight.SemiBold
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }

                val unlockLabel = when {
                    !isNetworkConnected -> stringResource(R.string.ad_status_offline)
                    rewardedAdStatus == AdLoadStatus.LOADING -> stringResource(R.string.ad_status_loading)
                    rewardedAdStatus == AdLoadStatus.UNAVAILABLE -> stringResource(R.string.ad_status_retry)
                    else -> stringResource(R.string.share_reward_unlock_cta)
                }
                Button(
                    onClick = onWatchAdClick,
                    enabled = !isExporting,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = primaryContentColor
                    ),
                    shape = RoundedCornerShape(13.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("share_unlock_rewarded_button")
                ) {
                    if (rewardedAdStatus == AdLoadStatus.LOADING && isNetworkConnected) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = primaryContentColor,
                            modifier = Modifier.size(17.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.PlayCircleFilled,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = unlockLabel,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(InstagramStudioGrad1, InstagramStudioGrad2, InstagramStudioGrad3)
                            ),
                            alpha = if (isShareUnlocked) 1f else 0.72f
                        )
                        .clickable(enabled = !isExporting) { onExportTarget("ig_story") }
                        .testTag("share_ig_story_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_instagram_logo),
                            contentDescription = null,
                            tint = Color.Unspecified,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.share_btn_ig_story),
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                        if (!isShareUnlocked) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(WhatsAppStudioEnd.copy(alpha = if (isShareUnlocked) 1f else 0.72f))
                        .clickable(enabled = !isExporting) { onExportTarget("whatsapp") }
                        .testTag("share_whatsapp_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_whatsapp_logo),
                            contentDescription = null,
                            tint = Color.Unspecified,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.share_btn_whatsapp),
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                        if (!isShareUnlocked) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onExportTarget("save") },
                    enabled = !isExporting,
                    border = BorderStroke(1.dp, colors.divider),
                    shape = RoundedCornerShape(13.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(0.92f)
                        .height(48.dp)
                        .testTag("share_save_png_button")
                ) {
                    Icon(
                        imageVector = if (isShareUnlocked) Icons.Filled.Download else Icons.Filled.Lock,
                        contentDescription = null,
                        tint = colors.primaryText,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.share_btn_save),
                        color = colors.primaryText,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                Button(
                    onClick = { onExportTarget("chooser") },
                    enabled = !isExporting,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isShareUnlocked) colors.accent else colors.secondaryBackground,
                        contentColor = if (isShareUnlocked) primaryContentColor else colors.primaryText
                    ),
                    border = if (isShareUnlocked) null else BorderStroke(1.dp, colors.divider),
                    shape = RoundedCornerShape(13.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .weight(1.25f)
                        .height(48.dp)
                        .testTag("share_more_apps_button")
                ) {
                    if (isExporting) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = if (isShareUnlocked) primaryContentColor else colors.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(
                            imageVector = if (isShareUnlocked) Icons.Filled.Share else Icons.Filled.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.share_btn_more),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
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
