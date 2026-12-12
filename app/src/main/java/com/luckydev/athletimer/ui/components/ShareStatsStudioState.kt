package com.luckydev.athletimer.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.luckydev.athletimer.R
import com.luckydev.athletimer.share.FitnessStatsHighlightRenderer
import com.luckydev.athletimer.share.FitnessStatsShareData
import com.luckydev.athletimer.share.HighlightAspectRatio
import com.luckydev.athletimer.share.HighlightCardTheme
import com.luckydev.athletimer.share.HighlightShareConfig
import com.luckydev.athletimer.share.ShareDispatchResult
import com.luckydev.athletimer.share.SocialShareDispatcher
import com.luckydev.athletimer.share.buildFitnessStatsShareCaption
import com.luckydev.athletimer.util.AthletimerLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Stable
internal class ShareStatsStudioState(
    val data: FitnessStatsShareData,
    private val context: Context,
    private val coroutineScope: CoroutineScope,
    private val chooserTitle: String,
    private val savedMsg: String,
    private val captionCopiedMsg: String,
    private val igFallbackMsg: String,
    private val waFallbackMsg: String,
    private val noAppMsg: String,
    private val isShareUnlockedProvider: () -> Boolean,
    private val onWatchRewardedAdProvider: ((() -> Unit) -> Unit)
) {
    var selectedTheme by mutableStateOf(HighlightCardTheme.SATELLITE_CRIMSON)
    var selectedRatio by mutableStateOf(HighlightAspectRatio.STORY_9_16)
    var headlineInput by mutableStateOf(data.defaultHeadline(context))
    var showVisualStage by mutableStateOf(true)
    var showSecondaryMetrics by mutableStateOf(true)
    var showPromoFooter by mutableStateOf(true)
    var previewBitmap by mutableStateOf<Bitmap?>(null)
    var isExporting by mutableStateOf(false)

    val config: HighlightShareConfig
        get() = HighlightShareConfig(
            theme = selectedTheme,
            aspectRatio = selectedRatio,
            headline = headlineInput,
            showRouteProfile = showVisualStage,
            showSecondaryMetrics = showSecondaryMetrics,
            showPromoFooter = showPromoFooter
        )

    fun copyCaption() {
        val performCopy = {
            val caption = buildFitnessStatsShareCaption(data, headlineInput)
            SocialShareDispatcher.copyCaption(context, caption)
            Toast.makeText(context, captionCopiedMsg, Toast.LENGTH_SHORT).show()
        }
        if (isShareUnlockedProvider()) {
            performCopy()
        } else {
            onWatchRewardedAdProvider(performCopy)
        }
    }

    fun dispatchExport(target: String) {
        if (isExporting) return
        if (isShareUnlockedProvider()) {
            executeExport(target)
        } else {
            onWatchRewardedAdProvider {
                executeExport(target)
            }
        }
    }

    private fun executeExport(target: String) {
        if (isExporting) return
        isExporting = true
        val snapshotConfig = config
        val headlineSnapshot = headlineInput
        val themeSnapshot = selectedTheme

        coroutineScope.launch {
            var fullBitmap: Bitmap? = null
            try {
                val caption = buildFitnessStatsShareCaption(data, headlineSnapshot)
                val renderedBitmap = withContext(Dispatchers.Default) {
                    FitnessStatsHighlightRenderer.render(
                        context = context,
                        data = data,
                        config = snapshotConfig,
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
                                isTransparentSticker = themeSnapshot == HighlightCardTheme.TRANSPARENT_STICKER,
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

@Composable
internal fun rememberShareStatsStudioState(
    data: FitnessStatsShareData,
    isShareUnlocked: Boolean,
    onWatchRewardedAd: (onUnlocked: () -> Unit) -> Unit
): ShareStatsStudioState {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val unlockedState = rememberUpdatedState(isShareUnlocked)
    val watchAdState = rememberUpdatedState(onWatchRewardedAd)

    val chooserTitle = stringResource(R.string.share_chooser_title)
    val savedMsg = stringResource(R.string.share_saved_gallery_msg)
    val captionCopiedMsg = stringResource(R.string.share_caption_copied_msg)
    val igFallbackMsg = stringResource(R.string.share_ig_fallback_msg)
    val waFallbackMsg = stringResource(R.string.share_whatsapp_fallback_msg)
    val noAppMsg = stringResource(R.string.connect_open_error)

    val state = remember(data.timeframe) {
        ShareStatsStudioState(
            data = data,
            context = context,
            coroutineScope = coroutineScope,
            chooserTitle = chooserTitle,
            savedMsg = savedMsg,
            captionCopiedMsg = captionCopiedMsg,
            igFallbackMsg = igFallbackMsg,
            waFallbackMsg = waFallbackMsg,
            noAppMsg = noAppMsg,
            isShareUnlockedProvider = { unlockedState.value },
            onWatchRewardedAdProvider = { cb -> watchAdState.value(cb) }
        )
    }

    DisposableEffect(state) {
        onDispose {
            state.previewBitmap?.recycle()
            state.previewBitmap = null
        }
    }

    val activeConfig = state.config
    LaunchedEffect(data, activeConfig) {
        val rendered = withContext(Dispatchers.Default) {
            FitnessStatsHighlightRenderer.render(
                context = context,
                data = data,
                config = activeConfig,
                scaleFactor = 0.52f
            )
        }
        val old = state.previewBitmap
        state.previewBitmap = rendered
        if (old != null && old !== rendered) {
            old.recycle()
        }
    }

    return state
}
