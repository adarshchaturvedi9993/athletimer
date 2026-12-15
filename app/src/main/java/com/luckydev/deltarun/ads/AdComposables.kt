package com.luckydev.deltarun.ads

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.RatingBar
import android.widget.TextView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.ViewCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.luckydev.deltarun.R
import com.luckydev.deltarun.config.LocalFeatureFlagsProvider
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors
import com.luckydev.deltarun.util.DeltaRunLog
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
    IDLE,
    LOADING,
    LOADED,
    FAILED
}

@Composable
fun DeltaRunBannerAd(
    isFocusModeActive: Boolean,
    isTimerRunning: Boolean = false,
    isNetworkConnected: Boolean = true,
    isSdkInitialized: Boolean = false,
    isDialogOpen: Boolean = false,
    modifier: Modifier = Modifier
) {
    val featureFlags = LocalFeatureFlagsProvider.current
    if (!featureFlags.enableBannerAds || isFocusModeActive || isTimerRunning || isDialogOpen) return

    val colors = LocalDeltaRunColors.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.secondaryBackground)
            .testTag("admob_banner_container"),
        contentAlignment = Alignment.Center
    ) {
        val adWidthDp = maxWidth.value.toInt().coerceIn(320, 600)
        val adaptiveSize = remember(adWidthDp) {
            try {
                AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, adWidthDp)
            } catch (t: Throwable) {
                DeltaRunLog.w("AdComposables", "Adaptive banner size lookup failed; falling back to BANNER", t)
                AdSize.BANNER
            }
        }
        val bannerHeightDp = remember(adaptiveSize) {
            adaptiveSize.getHeight().coerceAtLeast(50).dp
        }
        val adView = remember(adWidthDp, adaptiveSize) {
            AdView(context).apply {
                adUnitId = AdUnitIds.BANNER
                setAdSize(adaptiveSize)
            }
        }
        var adState by remember(adView) { mutableStateOf(InlineAdState.IDLE) }
        var retryAttempts by remember(adView) { mutableIntStateOf(0) }
        var loadTrigger by remember(adView) { mutableIntStateOf(0) }

        DisposableEffect(adView) {
            adView.adListener = object : AdListener() {
                override fun onAdLoaded() {
                    adState = InlineAdState.LOADED
                    retryAttempts = 0
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    adState = InlineAdState.FAILED
                    loadTrigger += 1
                }
            }
            onDispose { }
        }

        // Single coordinated loader & exponential backoff retry loop (never self-cancels mid-load)
        LaunchedEffect(adView, isSdkInitialized, isNetworkConnected, loadTrigger) {
            if (!isSdkInitialized || !isNetworkConnected) return@LaunchedEffect
            if (adState == InlineAdState.LOADED || adState == InlineAdState.LOADING) return@LaunchedEffect

            if (adState == InlineAdState.FAILED) {
                val delayMs = if (retryAttempts < 6) {
                    (4_000L * (1 shl retryAttempts.coerceIn(0, 3))).coerceAtMost(32_000L)
                } else {
                    60_000L
                }
                delay(delayMs)
                retryAttempts += 1
            } else {
                // Allow initial layout pass so AdView has non-zero bounds before loadAd
                delay(60L)
            }

            if (adState == InlineAdState.LOADED || adState == InlineAdState.LOADING) return@LaunchedEffect
            adState = InlineAdState.LOADING
            try {
                adView.loadAd(AdRequest.Builder().build())
            } catch (t: Throwable) {
                DeltaRunLog.w("AdComposables", "Banner loadAd failed", t)
                adState = InlineAdState.FAILED
                loadTrigger += 1
            }
        }

        DisposableEffect(lifecycleOwner, adView, isSdkInitialized, isNetworkConnected) {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> {
                        try {
                            adView.resume()
                            if (isSdkInitialized && isNetworkConnected &&
                                (adState == InlineAdState.IDLE || adState == InlineAdState.FAILED)
                            ) {
                                retryAttempts = 0
                                adState = InlineAdState.LOADING
                                adView.loadAd(AdRequest.Builder().build())
                            }
                        } catch (t: Throwable) {
                            DeltaRunLog.w("AdComposables", "Banner resume/load failed", t)
                            adState = InlineAdState.FAILED
                        }
                    }
                    Lifecycle.Event.ON_PAUSE -> {
                        try {
                            adView.pause()
                        } catch (t: Throwable) {
                            DeltaRunLog.w("AdComposables", "Banner pause failed", t)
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
                } catch (t: Throwable) {
                    DeltaRunLog.w("AdComposables", "Banner destroy failed", t)
                }
            }
        }

        val showBannerContainer = isNetworkConnected || adState == InlineAdState.LOADED
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (showBannerContainer) {
                HorizontalDivider(color = colors.divider.copy(alpha = 0.65f), thickness = 1.dp)
            }
            Box(
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth()
                    .height(if (showBannerContainer) bannerHeightDp else 0.dp)
                    .padding(vertical = if (showBannerContainer) 2.dp else 0.dp),
                contentAlignment = Alignment.Center
            ) {
                key(adView) {
                    AndroidView(
                        factory = { adView },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
fun DeltaRunNativeAdCard(
    isFocusModeActive: Boolean,
    isNetworkConnected: Boolean = true,
    isSdkInitialized: Boolean = false,
    cachedNativeAd: NativeAd? = null,
    onRequestNativeLoad: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val featureFlags = LocalFeatureFlagsProvider.current
    if (!featureFlags.enableNativeAds || isFocusModeActive) return

    val context = LocalContext.current
    val colors = LocalDeltaRunColors.current

    // If caller provides a cached NativeAd from DeltaRunAdManager, trigger load when needed and render it directly
    var standaloneAd by remember { mutableStateOf<NativeAd?>(null) }
    var standaloneFailed by remember { mutableStateOf(false) }
    var standaloneRetryTick by remember { mutableIntStateOf(0) }

    if (onRequestNativeLoad != null) {
        LaunchedEffect(isSdkInitialized, isNetworkConnected, cachedNativeAd) {
            if (isSdkInitialized && isNetworkConnected && cachedNativeAd == null) {
                onRequestNativeLoad()
            }
        }
    } else if (cachedNativeAd == null) {
        LaunchedEffect(standaloneFailed, standaloneRetryTick, isSdkInitialized, isNetworkConnected) {
            if (standaloneFailed && isSdkInitialized && isNetworkConnected) {
                delay(8_000L)
                standaloneFailed = false
                standaloneRetryTick += 1
            }
        }
        DisposableEffect(context, isSdkInitialized, isNetworkConnected, standaloneRetryTick) {
            var disposed = false
            if (isSdkInitialized && isNetworkConnected && standaloneAd == null) {
                try {
                    val adLoader = AdLoader.Builder(context, AdUnitIds.NATIVE)
                        .forNativeAd { nativeAd ->
                            if (disposed) {
                                nativeAd.destroy()
                            } else {
                                standaloneAd?.destroy()
                                standaloneAd = nativeAd
                                standaloneFailed = false
                            }
                        }
                        .withAdListener(object : AdListener() {
                            override fun onAdFailedToLoad(error: LoadAdError) {
                                if (!disposed) standaloneFailed = true
                            }
                        })
                        .withNativeAdOptions(
                            NativeAdOptions.Builder()
                                .setAdChoicesPlacement(NativeAdOptions.ADCHOICES_TOP_RIGHT)
                                .build()
                        )
                        .build()
                    adLoader.loadAd(AdRequest.Builder().build())
                } catch (t: Throwable) {
                    DeltaRunLog.w("AdComposables", "Native ad loadAd failed", t)
                    standaloneFailed = true
                }
            }
            onDispose {
                disposed = true
                standaloneAd?.destroy()
                standaloneAd = null
            }
        }
    }

    val nativeAd = cachedNativeAd ?: standaloneAd ?: return

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("admob_native_card"),
        shape = RoundedCornerShape(18.dp),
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
                    .inflate(R.layout.native_ad_deltarun, android.widget.FrameLayout(ctx), false) as NativeAdView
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

                val isNewAdBinding = adView.tag !== nativeAd
                val mediaContent = nativeAd.mediaContent
                if (mediaContent != null && (mediaContent.hasVideoContent() || nativeAd.images.isNotEmpty())) {
                    mediaView.visibility = View.VISIBLE
                    if (isNewAdBinding) {
                        mediaView.mediaContent = mediaContent
                    }
                } else {
                    mediaView.visibility = View.GONE
                }

                if (isNewAdBinding) {
                    adView.tag = nativeAd
                    adView.setNativeAd(nativeAd)
                }
            }
        )
    }
}
