package com.luckydev.athletimer.ui.components

import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.luckydev.athletimer.R
import com.luckydev.athletimer.ads.AdLoadStatus
import com.luckydev.athletimer.share.FitnessStatsHighlightRenderer
import com.luckydev.athletimer.share.FitnessStatsShareData
import com.luckydev.athletimer.share.HighlightAspectRatio
import com.luckydev.athletimer.share.HighlightCardTheme
import com.luckydev.athletimer.share.HighlightShareConfig
import com.luckydev.athletimer.share.ShareDispatchResult
import com.luckydev.athletimer.share.SocialShareDispatcher
import com.luckydev.athletimer.share.buildFitnessStatsShareCaption
import com.luckydev.athletimer.ui.theme.BebasNeueFontFamily
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors
import com.luckydev.athletimer.ui.theme.ShareSwatchDrone
import com.luckydev.athletimer.ui.theme.ShareSwatchEditorial
import com.luckydev.athletimer.ui.theme.ShareSwatchSatellite
import com.luckydev.athletimer.ui.theme.ShareSwatchSticker
import com.luckydev.athletimer.util.AthletimerLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ShareStatsStudioDialog(
    data: FitnessStatsShareData,
    isShareUnlocked: Boolean = true,
    rewardedAdStatus: AdLoadStatus = AdLoadStatus.IDLE,
    isNetworkConnected: Boolean = true,
    onWatchRewardedAd: (onUnlocked: () -> Unit) -> Unit = { it() },
    onDismiss: () -> Unit
) {
    val colors = LocalAthletimerColors.current
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var selectedTheme by remember(data.timeframe) {
        mutableStateOf(HighlightCardTheme.SATELLITE_CRIMSON)
    }
    var selectedRatio by remember(data.timeframe) {
        mutableStateOf(HighlightAspectRatio.STORY_9_16)
    }
    var headlineInput by remember(data.timeframe) {
        mutableStateOf(data.defaultHeadline())
    }
    var showVisualStage by remember(data.timeframe) { mutableStateOf(true) }
    var showSecondaryMetrics by remember(data.timeframe) { mutableStateOf(true) }
    var showPromoFooter by remember(data.timeframe) { mutableStateOf(true) }

    val config = HighlightShareConfig(
        theme = selectedTheme,
        aspectRatio = selectedRatio,
        headline = headlineInput,
        showRouteProfile = showVisualStage,
        showSecondaryMetrics = showSecondaryMetrics,
        showPromoFooter = showPromoFooter
    )

    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isExporting by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            previewBitmap?.recycle()
            previewBitmap = null
        }
    }

    LaunchedEffect(data, config) {
        val rendered = withContext(Dispatchers.Default) {
            FitnessStatsHighlightRenderer.render(
                context = context,
                data = data,
                config = config,
                scaleFactor = 0.52f
            )
        }
        val old = previewBitmap
        previewBitmap = rendered
        if (old != null && old !== rendered) {
            old.recycle()
        }
    }

    val chooserTitle = stringResource(R.string.share_chooser_title)
    val savedMsg = stringResource(R.string.share_saved_gallery_msg)
    val captionCopiedMsg = stringResource(R.string.share_caption_copied_msg)
    val igFallbackMsg = stringResource(R.string.share_ig_fallback_msg)
    val waFallbackMsg = stringResource(R.string.share_whatsapp_fallback_msg)
    val noAppMsg = stringResource(R.string.connect_open_error)

    val executeExport: (target: String) -> Unit = { target ->
        if (!isExporting) {
            isExporting = true
            coroutineScope.launch {
                var fullBitmap: Bitmap? = null
                try {
                    val caption = buildFitnessStatsShareCaption(data, headlineInput)
                    val renderedBitmap = withContext(Dispatchers.Default) {
                        FitnessStatsHighlightRenderer.render(
                            context = context,
                            data = data,
                            config = config,
                            scaleFactor = 1f
                        )
                    }
                    fullBitmap = renderedBitmap
                    val stem = "athletimer_stats_${data.timeframe.name.lowercase()}"
                    val result = when (target) {
                        "save" -> withContext(Dispatchers.IO) {
                            SocialShareDispatcher.saveToGalleryZeroPermission(
                                context = context,
                                bitmap = renderedBitmap,
                                fallbackCaption = caption,
                                chooserTitle = chooserTitle,
                                fileStem = stem
                            )
                        }
                        else -> {
                            val uri = withContext(Dispatchers.IO) {
                                SocialShareDispatcher.writeBitmapToShareUri(
                                    context = context,
                                    bitmap = renderedBitmap,
                                    fileStem = stem
                                )
                            }
                            when (target) {
                                "ig_story" -> SocialShareDispatcher.shareToInstagramStory(
                                    context = context,
                                    imageUri = uri,
                                    isTransparentSticker = selectedTheme == HighlightCardTheme.TRANSPARENT_STICKER,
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
                                        subject = "Athletimer Fitness Summary"
                                    )
                                    if (ok) ShareDispatchResult.OPENED_DIRECT else ShareDispatchResult.NO_TARGET_APP
                                }
                            }
                        }
                    }
                    when (result) {
                        ShareDispatchResult.SAVED_TO_GALLERY ->
                            Toast.makeText(context, savedMsg, Toast.LENGTH_SHORT).show()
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
                        ShareDispatchResult.OPENED_DIRECT -> Unit
                    }
                } catch (t: Throwable) {
                    AthletimerLog.w("ShareStatsStudioDialog", "Failed exporting fitness stats share image target=$target", t)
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
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.share_stats_studio_title),
                            style = TextStyle(
                                fontFamily = BebasNeueFontFamily,
                                fontSize = 26.sp,
                                letterSpacing = 1.5.sp,
                                color = colors.primaryText
                            )
                        )
                        Text(
                            text = stringResource(R.string.share_stats_studio_subtitle),
                            style = MaterialTheme.typography.bodySmall.copy(color = colors.secondaryText),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Surface(
                        color = colors.cardBackground,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, colors.divider),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(onClick = onDismiss)
                            .testTag("share_stats_studio_close")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.action_close),
                            tint = colors.primaryText,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 310.dp)
                            .heightIn(max = 395.dp)
                            .aspectRatio(selectedRatio.ratio)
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

                    // Theme Swatch Pills
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val themeItems = listOf(
                            Triple(HighlightCardTheme.SATELLITE_CRIMSON, stringResource(R.string.share_theme_satellite), ShareSwatchSatellite),
                            Triple(HighlightCardTheme.DRONE_MONO, stringResource(R.string.share_theme_drone), ShareSwatchDrone),
                            Triple(HighlightCardTheme.EDITORIAL_CREAM, stringResource(R.string.share_theme_editorial), ShareSwatchEditorial),
                            Triple(HighlightCardTheme.TRANSPARENT_STICKER, stringResource(R.string.share_theme_sticker), ShareSwatchSticker)
                        )
                        themeItems.forEach { (theme, label, dotColor) ->
                            val isSelected = selectedTheme == theme
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) colors.accent else colors.cardBackground,
                                border = BorderStroke(
                                    1.2.dp,
                                    if (isSelected) colors.accent else colors.divider
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { selectedTheme = theme }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                            .border(1.dp, Color.White.copy(alpha = 0.65f), CircleShape)
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = if (isSelected) {
                                                if (colors.isDark) colors.background else Color.White
                                            } else {
                                                colors.primaryText
                                            },
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // Aspect Ratio Selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val ratios = listOf(
                            HighlightAspectRatio.STORY_9_16 to stringResource(R.string.share_ratio_story),
                            HighlightAspectRatio.FEED_4_5 to stringResource(R.string.share_ratio_feed),
                            HighlightAspectRatio.SQUARE_1_1 to stringResource(R.string.share_ratio_square)
                        )
                        ratios.forEach { (ratio, label) ->
                            val isSelected = selectedRatio == ratio
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) colors.accent.copy(alpha = 0.16f) else colors.cardBackground,
                                border = BorderStroke(1.dp, if (isSelected) colors.accent else colors.divider),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { selectedRatio = ratio }
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = if (isSelected) colors.accent else colors.secondaryText,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Headline Editor + Preset Chips
                    OutlinedTextField(
                        value = headlineInput,
                        onValueChange = { if (it.length <= 36) headlineInput = it },
                        label = { Text(stringResource(R.string.share_headline_label)) },
                        placeholder = { Text(stringResource(R.string.share_headline_placeholder)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.accent,
                            unfocusedBorderColor = colors.divider,
                            focusedLabelColor = colors.accent,
                            unfocusedLabelColor = colors.secondaryText,
                            focusedTextColor = colors.primaryText,
                            unfocusedTextColor = colors.primaryText
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("share_stats_headline_input")
                    )

                    val presetWeeklyGrit = stringResource(R.string.share_stats_preset_weekly_grit)
                    val presetStreakMode = stringResource(R.string.share_stats_preset_streak_mode)
                    val presetAthleteForm = stringResource(R.string.share_stats_preset_athlete_form)
                    val presetMileagePush = stringResource(R.string.share_stats_preset_mileage_push)
                    val presets = remember(
                        data.timeframe,
                        presetWeeklyGrit,
                        presetStreakMode,
                        presetAthleteForm,
                        presetMileagePush
                    ) {
                        listOf(
                            data.defaultHeadline(),
                            presetWeeklyGrit,
                            presetStreakMode,
                            presetAthleteForm,
                            presetMileagePush
                        ).distinct()
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presets.forEach { preset ->
                            val isActivePreset = headlineInput.equals(preset, ignoreCase = true)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isActivePreset) colors.accent.copy(alpha = 0.16f) else colors.secondaryBackground,
                                border = BorderStroke(1.dp, if (isActivePreset) colors.accent else colors.divider),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { headlineInput = preset }
                            ) {
                                Text(
                                    text = preset,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (isActivePreset) colors.accent else colors.secondaryText,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    ),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val toggles = listOf(
                            Triple(showVisualStage, stringResource(R.string.share_toggle_rings)) {
                                showVisualStage = !showVisualStage
                            },
                            Triple(showSecondaryMetrics, stringResource(R.string.share_toggle_metrics)) {
                                showSecondaryMetrics = !showSecondaryMetrics
                            },
                            Triple(showPromoFooter, stringResource(R.string.share_toggle_brand)) {
                                showPromoFooter = !showPromoFooter
                            }
                        )
                        toggles.forEach { (active, label, onToggle) ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (active) colors.accent.copy(alpha = 0.16f) else colors.cardBackground,
                                border = BorderStroke(1.dp, if (active) colors.accent else colors.divider),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable(onClick = onToggle)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    if (active) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            tint = colors.accent,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = if (active) colors.primaryText else colors.secondaryText,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = colors.cardBackground,
                            border = BorderStroke(1.dp, colors.divider),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    val performCopy = {
                                        val caption = buildFitnessStatsShareCaption(data, headlineInput)
                                        SocialShareDispatcher.copyCaption(context, caption)
                                        Toast.makeText(context, captionCopiedMsg, Toast.LENGTH_SHORT).show()
                                    }
                                    if (isShareUnlocked) {
                                        performCopy()
                                    } else {
                                        onWatchRewardedAd(performCopy)
                                    }
                                }
                                .testTag("share_stats_copy_caption_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (isShareUnlocked) Icons.Filled.ContentCopy else Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = if (isShareUnlocked) colors.secondaryAccent else colors.accent,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = stringResource(R.string.share_btn_copy_caption),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = colors.primaryText,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                        }
                    }
                }

                HighlightShareActionDock(
                    isExporting = isExporting,
                    isShareUnlocked = isShareUnlocked,
                    rewardedAdStatus = rewardedAdStatus,
                    isNetworkConnected = isNetworkConnected,
                    onWatchAdClick = { onWatchRewardedAd {} },
                    onExportTarget = dispatchExport
                )
            }
        }
    }
}
