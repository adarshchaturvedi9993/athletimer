package com.example.ads

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.RatingBar
import android.widget.TextView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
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

@Composable
fun AthletimerBannerAd(
    isFocusModeActive: Boolean,
    modifier: Modifier = Modifier
) {
    if (isFocusModeActive) return

    val colors = LocalAthletimerColors.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isAdLoaded by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.secondaryBackground)
            .testTag("admob_banner_container"),
        contentAlignment = Alignment.Center
    ) {
        val adWidthDp = maxWidth.value.toInt().coerceAtLeast(320)
        val adView = remember(adWidthDp) {
            AdView(context).apply {
                adUnitId = AdUnitIds.BANNER
                val adaptiveSize = try {
                    AdSize.getLargeAnchoredAdaptiveBannerAdSize(context, adWidthDp)
                } catch (_: Throwable) {
                    AdSize.BANNER
                }
                setAdSize(adaptiveSize)
                adListener = object : AdListener() {
                    override fun onAdLoaded() {
                        isAdLoaded = true
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        isAdLoaded = false
                    }
                }
                try {
                    loadAd(AdRequest.Builder().build())
                } catch (_: Throwable) {
                    // Safe fallback in test environments
                }
            }
        }

        DisposableEffect(lifecycleOwner, adView) {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> adView.resume()
                    Lifecycle.Event.ON_PAUSE -> adView.pause()
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                adView.destroy()
            }
        }

        AnimatedVisibility(
            visible = isAdLoaded,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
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

@Composable
fun AthletimerNativeAdCard(
    isFocusModeActive: Boolean,
    modifier: Modifier = Modifier
) {
    if (isFocusModeActive) return

    val context = LocalContext.current
    val colors = LocalAthletimerColors.current
    var loadedNativeAd by remember { mutableStateOf<NativeAd?>(null) }

    DisposableEffect(context) {
        var disposed = false
        try {
            val adLoader = AdLoader.Builder(context, AdUnitIds.NATIVE)
                .forNativeAd { nativeAd ->
                    if (disposed) {
                        nativeAd.destroy()
                    } else {
                        loadedNativeAd?.destroy()
                        loadedNativeAd = nativeAd
                    }
                }
                .withNativeAdOptions(
                    NativeAdOptions.Builder()
                        .setAdChoicesPlacement(NativeAdOptions.ADCHOICES_TOP_RIGHT)
                        .build()
                )
                .build()
            adLoader.loadAd(AdRequest.Builder().build())
        } catch (_: Throwable) {
            // Safe fallback in test environments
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

                badgeView.backgroundTintList = ColorStateList.valueOf(accentArgb)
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
                    ctaView.backgroundTintList = ColorStateList.valueOf(accentArgb)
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
                if (mediaContent != null && mediaContent.hasVideoContent()) {
                    mediaView.visibility = View.VISIBLE
                    mediaView.mediaContent = mediaContent
                } else if (mediaContent != null && nativeAd.images.isNotEmpty()) {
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
