package com.example.ui.components

import android.graphics.Bitmap
import android.widget.Toast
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.map.TileLookupResult
import com.example.share.HighlightAspectRatio
import com.example.share.HighlightCardTheme
import com.example.share.HighlightShareConfig
import com.example.share.HighlightShareData
import com.example.share.RunHighlightBitmapRenderer
import com.example.share.ShareDispatchResult
import com.example.share.SocialShareDispatcher
import com.example.share.buildPromoShareCaption
import com.example.ui.theme.BebasNeueFontFamily
import com.example.ui.theme.LocalAthletimerColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ShareHighlightStudioDialog(
    data: HighlightShareData,
    showCentiseconds: Boolean,
    tileLookup: (Int, Int, Int) -> TileLookupResult?,
    onDismiss: () -> Unit
) {
    val colors = LocalAthletimerColors.current
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var selectedTheme by remember(data.sessionId) {
        mutableStateOf(
            if (data.hasGpsRoute) HighlightCardTheme.SATELLITE_CRIMSON else HighlightCardTheme.EDITORIAL_CREAM
        )
    }
    var selectedRatio by remember(data.sessionId) {
        mutableStateOf(HighlightAspectRatio.STORY_9_16)
    }
    var headlineInput by remember(data.sessionId) {
        mutableStateOf(data.defaultHeadline())
    }
    var showRouteProfile by remember(data.sessionId) { mutableStateOf(true) }
    var showSecondaryMetrics by remember(data.sessionId) { mutableStateOf(true) }
    var showPromoFooter by remember(data.sessionId) { mutableStateOf(true) }

    val config = HighlightShareConfig(
        theme = selectedTheme,
        aspectRatio = selectedRatio,
        headline = headlineInput,
        showRouteProfile = showRouteProfile,
        showSecondaryMetrics = showSecondaryMetrics,
        showPromoFooter = showPromoFooter
    )

    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isExporting by remember { mutableStateOf(false) }

    LaunchedEffect(data, config) {
        val rendered = withContext(Dispatchers.Default) {
            RunHighlightBitmapRenderer.render(
                context = context,
                data = data,
                config = config,
                tileLookup = tileLookup,
                scaleFactor = 0.52f
            )
        }
        previewBitmap = rendered
    }

    val chooserTitle = stringResource(R.string.share_chooser_title)
    val savedMsg = stringResource(R.string.share_saved_gallery_msg)
    val captionCopiedMsg = stringResource(R.string.share_caption_copied_msg)
    val igFallbackMsg = stringResource(R.string.share_ig_fallback_msg)
    val waFallbackMsg = stringResource(R.string.share_whatsapp_fallback_msg)
    val noAppMsg = stringResource(R.string.connect_open_error)

    val dispatchExport: (target: String) -> Unit = { target ->
        if (!isExporting) {
            isExporting = true
            coroutineScope.launch {
                val caption = buildPromoShareCaption(data, headlineInput, showCentiseconds)
                val fullBitmap = withContext(Dispatchers.Default) {
                    RunHighlightBitmapRenderer.render(
                        context = context,
                        data = data,
                        config = config,
                        tileLookup = tileLookup,
                        scaleFactor = 1f
                    )
                }
                val result = withContext(Dispatchers.IO) {
                    when (target) {
                        "save" -> SocialShareDispatcher.saveToGalleryZeroPermission(
                            context = context,
                            bitmap = fullBitmap,
                            fallbackCaption = caption,
                            chooserTitle = chooserTitle,
                            fileStem = "athletimer_${data.distance.code.lowercase()}"
                        )
                        else -> {
                            val uri = SocialShareDispatcher.writeBitmapToShareUri(
                                context = context,
                                bitmap = fullBitmap,
                                fileStem = "athletimer_${data.distance.code.lowercase()}"
                            )
                            withContext(Dispatchers.Main) {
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
                                            chooserTitle = chooserTitle
                                        )
                                        if (ok) ShareDispatchResult.OPENED_DIRECT else ShareDispatchResult.NO_TARGET_APP
                                    }
                                }
                            }
                        }
                    }
                }
                isExporting = false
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
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.share_studio_title),
                            style = TextStyle(
                                fontFamily = BebasNeueFontFamily,
                                fontSize = 26.sp,
                                letterSpacing = 1.5.sp,
                                color = colors.primaryText
                            )
                        )
                        Text(
                            text = stringResource(R.string.share_studio_subtitle),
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
                            .testTag("share_studio_close")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.action_cancel),
                            tint = colors.primaryText,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                // Scrollable Preview + Customization Area
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Poster Preview Frame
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
                                contentDescription = stringResource(R.string.share_studio_title),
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
                            Triple(HighlightCardTheme.SATELLITE_CRIMSON, stringResource(R.string.share_theme_satellite), Color(0xFF9F1239)),
                            Triple(HighlightCardTheme.DRONE_MONO, stringResource(R.string.share_theme_drone), Color(0xFF18181B)),
                            Triple(HighlightCardTheme.EDITORIAL_CREAM, stringResource(R.string.share_theme_editorial), Color(0xFFF3ECE1)),
                            Triple(HighlightCardTheme.TRANSPARENT_STICKER, stringResource(R.string.share_theme_sticker), Color(0xFFFB7185))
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
                                    .testTag("share_theme_${theme.id}")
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

                    // Aspect Ratio Selector + Copy Caption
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
                                    .testTag("share_ratio_${ratio.name.lowercase()}")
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
                            .testTag("share_headline_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val toggles = listOf(
                            Triple(showRouteProfile, stringResource(R.string.share_toggle_elevation)) {
                                showRouteProfile = !showRouteProfile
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
                                    val caption = buildPromoShareCaption(data, headlineInput, showCentiseconds)
                                    SocialShareDispatcher.copyCaption(context, caption)
                                    Toast.makeText(context, captionCopiedMsg, Toast.LENGTH_SHORT).show()
                                }
                                .testTag("share_copy_caption_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = null,
                                    tint = colors.secondaryAccent,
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

                // Bottom Pro Social Share Dock
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.cardBackground,
                    border = BorderStroke(1.dp, colors.divider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Instagram Story Direct Button
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(Color(0xFFC13584), Color(0xFFE1306C), Color(0xFFF77737))
                                        )
                                    )
                                    .clickable(enabled = !isExporting) { dispatchExport("ig_story") }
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
                                }
                            }

                            // WhatsApp Direct Button
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(Color(0xFF1E9E52))
                                    .clickable(enabled = !isExporting) { dispatchExport("whatsapp") }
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
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { dispatchExport("save") },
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
                                    imageVector = Icons.Filled.Download,
                                    contentDescription = null,
                                    tint = colors.primaryText,
                                    modifier = Modifier.size(18.dp)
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
                                onClick = { dispatchExport("chooser") },
                                enabled = !isExporting,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.accent,
                                    contentColor = if (colors.isDark) colors.background else Color.White
                                ),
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
                                        color = if (colors.isDark) colors.background else Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.Share,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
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
        }
    }
}

@Composable
private fun CheckerboardBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cell = 14.dp.toPx().coerceAtLeast(12f)
        val cols = (size.width / cell).toInt() + 1
        val rows = (size.height / cell).toInt() + 1
        val light = Color(0xFF2B2528)
        val dark = Color(0xFF1D181B)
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
