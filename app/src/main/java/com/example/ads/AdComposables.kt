package com.example.ads

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.RatingBar
import android.widget.TextView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.ViewCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.theme.LocalAthletimerColors
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.nativead.MediaView
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.nativead.NativeAdView
import kotlinx.coroutines.delay

private enum class InlineAdState {
    LOADING,
    LOADED,
    FAILED
}

@Composable
fun AthletimerBannerAd(
    isFocusModeActive: Boolean,
    isTimerRunning: Boolean = false,
    isNetworkConnected: Boolean = true,
    isDialogOpen: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (isFocusModeActive || isTimerRunning || isDialogOpen) return

    val colors = LocalAthletimerColors.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var adState by remember { mutableStateOf(InlineAdState.LOADING) }
    var retryAttempts by remember { mutableIntStateOf(0) }
    var pendingRetry by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.secondaryBackground)
            .testTag("admob_banner_container"),
        contentAlignment = Alignment.Center
    ) {
        val adWidthDp = maxWidth.value.toInt().coerceIn(320, 600)
        val adView = remember(adWidthDp) {
            AdView(context).apply {
                adUnitId = AdUnitIds.BANNER
                val adaptiveSize = try {
                    AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, adWidthDp)
                } catch (_: Throwable) {
                    AdSize.BANNER
                }
                setAdSize(adaptiveSize)
                adListener = object : AdListener() {
                    override fun onAdLoaded() {
                        adState = InlineAdState.LOADED
                        pendingRetry = false
                        retryAttempts = 0
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        adState = InlineAdState.FAILED
                        if (retryAttempts < 3) {
                            pendingRetry = true
                        }
                    }
                }
                try {
                    loadAd(AdRequest.Builder().build())
                } catch (_: Throwable) {
                    adState = InlineAdState.FAILED
                }
            }
        }

        // Exponential retry while online, plus instant retry when connectivity comes back
        LaunchedEffect(pendingRetry, isNetworkConnected, adView) {
            if (isNetworkConnected && pendingRetry && retryAttempts < 3) {
                val delayMs = 15_000L * (retryAttempts + 1)
                delay(delayMs)
                retryAttempts += 1
                pendingRetry = false
                adState = InlineAdState.LOADING
                try {
                    adView.loadAd(AdRequest.Builder().build())
                } catch (_: Throwable) {
                    adState = InlineAdState.FAILED
                }
            } else if (isNetworkConnected && adState == InlineAdState.FAILED && !pendingRetry) {
                retryAttempts = 0
                adState = InlineAdState.LOADING
                try {
                    adView.loadAd(AdRequest.Builder().build())
                } catch (_: Throwable) {
                    adState = InlineAdState.FAILED
                }
            }
        }

        DisposableEffect(lifecycleOwner, adView) {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> {
                        try {
                            adView.resume()
                            if (adState == InlineAdState.FAILED && isNetworkConnected) {
                                adView.loadAd(AdRequest.Builder().build())
                            }
                        } catch (_: Throwable) {
                        }
                    }
                    Lifecycle.Event.ON_PAUSE -> {
                        try {
                            adView.pause()
                        } catch (_: Throwable) {
                        }
                    }
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                try {
                    adView.destroy()
                } catch (_: Throwable) {
                }
            }
        }

        AnimatedVisibility(
            visible = adState == InlineAdState.LOADED,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                HorizontalDivider(color = colors.divider.copy(alpha = 0.65f), thickness = 1.dp)
                Box(
                    modifier = Modifier
                        .widthIn(max = 620.dp)
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AndroidView(
                        factory = { adView },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
fun AthletimerNativeAdCard(
    isFocusModeActive: Boolean,
    isNetworkConnected: Boolean = true,
    modifier: Modifier = Modifier
) {
    if (isFocusModeActive) return

    val context = LocalContext.current
    val colors = LocalAthletimerColors.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var loadedNativeAd by remember { mutableStateOf<NativeAd?>(null) }
    var nativeState by remember { mutableStateOf(InlineAdState.LOADING) }
    var retryCount by remember { mutableIntStateOf(0) }
    var scheduleRetry by remember { mutableStateOf(false) }

    LaunchedEffect(scheduleRetry, isNetworkConnected) {
        if (isNetworkConnected && scheduleRetry && retryCount < 3) {
            delay(15_000L * (retryCount + 1))
            retryCount += 1
            scheduleRetry = false
        } else if (isNetworkConnected && nativeState == InlineAdState.FAILED && !scheduleRetry) {
            retryCount += 1
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && nativeState == InlineAdState.FAILED && isNetworkConnected) {
                retryCount += 1
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(context, retryCount) {
        var disposed = false
        nativeState = InlineAdState.LOADING
        try {
            val adLoader = AdLoader.Builder(context, AdUnitIds.NATIVE)
                .forNativeAd { nativeAd ->
                    if (disposed) {
                        nativeAd.destroy()
                    } else {
                        loadedNativeAd?.destroy()
                        loadedNativeAd = nativeAd
                        nativeState = InlineAdState.LOADED
                    }
                }
                .withAdListener(object : AdListener() {
                    override fun onAdFailedToLoad(error: LoadAdError) {
                        if (!disposed) {
                            nativeState = InlineAdState.FAILED
                            if (retryCount < 3) {
                                scheduleRetry = true
                            }
                        }
                    }
                })
                .withNativeAdOptions(
                    NativeAdOptions.Builder()
                        .setAdChoicesPlacement(NativeAdOptions.ADCHOICES_TOP_RIGHT)
                        .build()
                )
                .build()
            adLoader.loadAd(AdRequest.Builder().build())
        } catch (_: Throwable) {
            nativeState = InlineAdState.FAILED
        }
        onDispose {
            disposed = true
            loadedNativeAd?.destroy()
            loadedNativeAd = null
        }
    }

    val nativeAd = loadedNativeAd ?: return

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("admob_native_card"),
        shape = RoundedCornerShape(16.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.divider)
    ) {
        val primaryTextArgb = colors.primaryText.toArgb()
        val secondaryTextArgb = colors.secondaryText.toArgb()
        val accentArgb = colors.accent.toArgb()
        val ctaTextArgb = if (colors.isDark) colors.background.toArgb() else Color.White.toArgb()
        val badgeTextArgb = if (colors.isDark) colors.background.toArgb() else Color.White.toArgb()

        AndroidView(
            modifier = Modifier.fillMaxWidth(),
            factory = { ctx ->
                LayoutInflater.from(ctx)
                    .inflate(R.layout.native_ad_athletimer, null, false) as NativeAdView
            },
            update = { adView ->
                val headlineView = adView.findViewById<TextView>(R.id.ad_headline)
                val bodyView = adView.findViewById<TextView>(R.id.ad_body)
                val ctaView = adView.findViewById<Button>(R.id.ad_call_to_action)
                val iconView = adView.findViewById<ImageView>(R.id.ad_app_icon)
                val advertiserView = adView.findViewById<TextView>(R.id.ad_advertiser)
                val starsView = adView.findViewById<RatingBar>(R.id.ad_stars)
                val mediaView = adView.findViewById<MediaView>(R.id.ad_media)
                val badgeView = adView.findViewById<TextView>(R.id.ad_badge)

                adView.headlineView = headlineView
                adView.bodyView = bodyView
                adView.callToActionView = ctaView
                adView.iconView = iconView
                adView.advertiserView = advertiserView
                adView.starRatingView = starsView
                adView.mediaView = mediaView

                headlineView.text = nativeAd.headline
                headlineView.setTextColor(primaryTextArgb)

                ViewCompat.setBackgroundTintList(badgeView, ColorStateList.valueOf(accentArgb))
                badgeView.setTextColor(badgeTextArgb)

                if (nativeAd.body.isNullOrBlank()) {
                    bodyView.visibility = View.GONE
                } else {
                    bodyView.visibility = View.VISIBLE
                    bodyView.text = nativeAd.body
                    bodyView.setTextColor(secondaryTextArgb)
                }

                if (nativeAd.callToAction.isNullOrBlank()) {
                    ctaView.visibility = View.GONE
                } else {
                    ctaView.visibility = View.VISIBLE
                    ctaView.text = nativeAd.callToAction
                    ViewCompat.setBackgroundTintList(ctaView, ColorStateList.valueOf(accentArgb))
                    ctaView.setTextColor(ctaTextArgb)
                }

                val icon = nativeAd.icon
                if (icon == null) {
                    iconView.visibility = View.GONE
                } else {
                    iconView.visibility = View.VISIBLE
                    iconView.setImageDrawable(icon.drawable)
                }

                if (nativeAd.advertiser.isNullOrBlank()) {
                    advertiserView.visibility = View.GONE
                } else {
                    advertiserView.visibility = View.VISIBLE
                    advertiserView.text = nativeAd.advertiser
                    advertiserView.setTextColor(secondaryTextArgb)
                }

                val rating = nativeAd.starRating
                if (rating == null) {
                    starsView.visibility = View.GONE
                } else {
                    starsView.visibility = View.VISIBLE
                    starsView.rating = rating.toFloat()
                }

                val mediaContent = nativeAd.mediaContent
                if (mediaContent != null && (mediaContent.hasVideoContent() || nativeAd.images.isNotEmpty())) {
                    mediaView.visibility = View.VISIBLE
                    mediaView.mediaContent = mediaContent
                } else {
                    mediaView.visibility = View.GONE
                }

                adView.setNativeAd(nativeAd)
            }
        )
    }
}
