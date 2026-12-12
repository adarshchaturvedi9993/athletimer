package com.luckydev.athletimer.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.location.Address
import android.location.Geocoder
import android.os.Build
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.luckydev.athletimer.R
import com.luckydev.athletimer.share.HighlightAspectRatio
import com.luckydev.athletimer.share.HighlightCardTheme
import com.luckydev.athletimer.share.HighlightShareConfig
import com.luckydev.athletimer.share.HighlightShareData
import com.luckydev.athletimer.share.HighlightTemplateStyle
import com.luckydev.athletimer.share.MapSnapshotHelper
import com.luckydev.athletimer.share.RouteMapSnapshots
import com.luckydev.athletimer.share.RunHighlightBitmapRenderer
import com.luckydev.athletimer.share.ShareDispatchResult
import com.luckydev.athletimer.share.SocialShareDispatcher
import com.luckydev.athletimer.share.buildPromoShareCaption
import com.luckydev.athletimer.util.AthletimerLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

@Stable
internal class ShareHighlightStudioState(
    val data: HighlightShareData,
    private val showCentiseconds: Boolean,
    private val context: Context,
    private val coroutineScope: CoroutineScope,
    private val chooserTitle: String,
    private val savedMsg: String,
    private val captionCopiedMsg: String,
    private val stickerCopiedMsg: String,
    private val igFallbackMsg: String,
    private val waFallbackMsg: String,
    private val noAppMsg: String,
    private val unlockedTemplateIdsProvider: () -> Set<String>,
    private val onWatchAdToUnlockTemplateProvider: (HighlightTemplateStyle, () -> Unit) -> Unit
) {
    var selectedStyle by mutableStateOf(
        if (data.hasGpsRoute) {
            HighlightTemplateStyle.LIGHT_MAP_POSTER
        } else {
            HighlightTemplateStyle.STICKER_HUD_3COL
        }
    )
    var selectedRatio by mutableStateOf(HighlightAspectRatio.STORY_9_16)
    var headlineInput by mutableStateOf(data.defaultHeadline(context))
    var showPromoFooter by mutableStateOf(true)
    var showCustomizePanel by mutableStateOf(false)
    var resolvedLocationTitle by mutableStateOf("")
    var resolvedLocationSubtitle by mutableStateOf("")
    var routeMapSnapshots by mutableStateOf(RouteMapSnapshots())
    var isExporting by mutableStateOf(false)

    val thumbnailCache: SnapshotStateMap<String, Bitmap> = mutableStateMapOf()

    val activeConfig: HighlightShareConfig
        get() = HighlightShareConfig(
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

    fun copyCaption() {
        val caption = buildPromoShareCaption(data, headlineInput, showCentiseconds)
        SocialShareDispatcher.copyCaption(context, caption)
        Toast.makeText(context, captionCopiedMsg, Toast.LENGTH_SHORT).show()
    }

    fun dispatchExport(target: String) {
        if (isExporting) return
        val currentStyle = selectedStyle
        if (HighlightTemplateStyle.isTemplateUnlocked(currentStyle, unlockedTemplateIdsProvider())) {
            executeExport(target)
        } else {
            onWatchAdToUnlockTemplateProvider(currentStyle) {
                executeExport(target)
            }
        }
    }

    private fun executeExport(target: String) {
        if (target == "copy_caption") {
            copyCaption()
            return
        }
        if (isExporting) return
        isExporting = true
        val snapshotConfig = activeConfig
        val styleSnapshot = selectedStyle
        val ratioSnapshot = selectedRatio
        val headlineSnapshot = headlineInput
        val cachedMapSnapshots = routeMapSnapshots

        coroutineScope.launch {
            var fullBitmap: Bitmap? = null
            var tempSnapshots: RouteMapSnapshots? = null
            try {
                val caption = buildPromoShareCaption(data, headlineSnapshot, showCentiseconds)
                val activeSnapshots = if (cachedMapSnapshots.hasAny || !data.hasGpsRoute) {
                    cachedMapSnapshots
                } else {
                    MapSnapshotHelper.captureRouteSnapshots(
                        context = context,
                        routePoints = data.routePoints,
                        aspectRatio = ratioSnapshot
                    ).also { tempSnapshots = it }
                }
                val renderedBitmap = withContext(Dispatchers.Default) {
                    RunHighlightBitmapRenderer.render(
                        context = context,
                        data = data,
                        config = snapshotConfig,
                        mapSnapshots = activeSnapshots,
                        scaleFactor = 1f
                    )
                }
                fullBitmap = renderedBitmap
                val stem = "athletimer_${styleSnapshot.id}_${data.distance.code.lowercase()}"
                dispatchTarget(target, renderedBitmap, caption, stem, styleSnapshot)
            } catch (t: Throwable) {
                AthletimerLog.w("ShareHighlightStudioDialog", "Failed exporting highlight share image target=$target", t)
                Toast.makeText(context, noAppMsg, Toast.LENGTH_SHORT).show()
            } finally {
                isExporting = false
                fullBitmap?.recycle()
                tempSnapshots?.recycle()
            }
        }
    }

    private suspend fun dispatchTarget(
        target: String,
        renderedBitmap: Bitmap,
        caption: String,
        stem: String,
        style: HighlightTemplateStyle
    ) {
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
                    label = "Athletimer ${style.displayName}"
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
                        isTransparentSticker = style.isTransparent,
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
    }
}

@Composable
internal fun rememberShareHighlightStudioState(
    data: HighlightShareData,
    showCentiseconds: Boolean,
    unlockedTemplateIds: Set<String>,
    onWatchAdToUnlockTemplate: (HighlightTemplateStyle, onUnlocked: () -> Unit) -> Unit
): ShareHighlightStudioState {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val unlockedIdsState = rememberUpdatedState(unlockedTemplateIds)
    val watchAdState = rememberUpdatedState(onWatchAdToUnlockTemplate)

    val chooserTitle = stringResource(R.string.share_chooser_title)
    val savedMsg = stringResource(R.string.share_saved_gallery_msg)
    val captionCopiedMsg = stringResource(R.string.share_caption_copied_msg)
    val stickerCopiedMsg = stringResource(R.string.share_sticker_copied_msg)
    val igFallbackMsg = stringResource(R.string.share_ig_fallback_msg)
    val waFallbackMsg = stringResource(R.string.share_whatsapp_fallback_msg)
    val noAppMsg = stringResource(R.string.connect_open_error)

    val state = remember(data.sessionId) {
        ShareHighlightStudioState(
            data = data,
            showCentiseconds = showCentiseconds,
            context = context,
            coroutineScope = coroutineScope,
            chooserTitle = chooserTitle,
            savedMsg = savedMsg,
            captionCopiedMsg = captionCopiedMsg,
            stickerCopiedMsg = stickerCopiedMsg,
            igFallbackMsg = igFallbackMsg,
            waFallbackMsg = waFallbackMsg,
            noAppMsg = noAppMsg,
            unlockedTemplateIdsProvider = { unlockedIdsState.value },
            onWatchAdToUnlockTemplateProvider = { style, cb -> watchAdState.value(style, cb) }
        )
    }

    DisposableEffect(data.sessionId, state.selectedRatio) {
        onDispose {
            state.routeMapSnapshots.recycle()
        }
    }
    LaunchedEffect(data.sessionId, state.selectedRatio) {
        if (data.hasGpsRoute) {
            val captured = MapSnapshotHelper.captureRouteSnapshots(
                context = context,
                routePoints = data.routePoints,
                aspectRatio = state.selectedRatio
            )
            state.routeMapSnapshots = captured
        }
    }

    // Async reverse-geocoding for GPS runs so Location Tag & Map cards display real place names
    LaunchedEffect(data.sessionId) {
        val anchor = data.routePoints.firstOrNull()
        if (anchor != null) {
            val pair = withTimeoutOrNull(2_500L) {
                resolveLocationLabels(context, anchor.latitude, anchor.longitude)
            }
            if (pair != null) {
                state.resolvedLocationTitle = pair.first
                state.resolvedLocationSubtitle = pair.second
            }
        }
    }

    DisposableEffect(state) {
        onDispose {
            state.thumbnailCache.values.forEach { bmp ->
                if (!bmp.isRecycled) bmp.recycle()
            }
            state.thumbnailCache.clear()
        }
    }

    return state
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
            ).firstOrNull { it.isNotBlank() }?.uppercase(Locale.getDefault())
                ?: context.getString(R.string.share_img_outdoor_route)
            city to region
        } else {
            null
        }
    } catch (t: Throwable) {
        AthletimerLog.w("ShareHighlightStudioDialog", "Failed resolving route location labels", t)
        null
    }
}
