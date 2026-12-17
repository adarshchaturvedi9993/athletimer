package com.luckydev.deltarun.ads

import android.app.Application
import com.google.android.gms.ads.AdListener
import com.luckydev.deltarun.BuildConfig
import com.luckydev.deltarun.util.DeltaRunLog
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAdLoadCallback

internal interface AdSdkGateway {
    fun initialize(onComplete: () -> Unit)
    fun loadAppOpen(
        onLoaded: (AppOpenAd) -> Unit,
        onFailed: (code: Int, message: String) -> Unit
    )
    fun loadInterstitial(
        onLoaded: (InterstitialAd) -> Unit,
        onFailed: (code: Int, message: String) -> Unit
    )
    fun loadRewarded(
        onLoaded: (RewardedAd) -> Unit,
        onFailed: (code: Int, message: String) -> Unit
    )
    fun loadRewardedInterstitial(
        onLoaded: (RewardedInterstitialAd) -> Unit,
        onFailed: (code: Int, message: String) -> Unit
    )
    fun loadNative(
        onLoaded: (NativeAd) -> Unit,
        onFailed: (code: Int, message: String) -> Unit
    )
}

internal class MobileAdsSdkGateway(
    private val application: Application
) : AdSdkGateway {

    override fun initialize(onComplete: () -> Unit) {
        // Google Mobile Ads SDK MUST be initialized on the Main thread after UMP consent
        MobileAds.initialize(application) {
            onComplete()
        }
    }

    override fun loadAppOpen(
        onLoaded: (AppOpenAd) -> Unit,
        onFailed: (code: Int, message: String) -> Unit
    ) {
        AppOpenAd.load(
            application,
            AdUnitIds.APP_OPEN,
            AdRequest.Builder().build(),
            object : AppOpenAd.AppOpenAdLoadCallback() {
                override fun onAdLoaded(ad: AppOpenAd) = onLoaded(ad)
                override fun onAdFailedToLoad(loadAdError: LoadAdError) =
                    onFailed(loadAdError.code, loadAdError.message)
            }
        )
    }

    override fun loadInterstitial(
        onLoaded: (InterstitialAd) -> Unit,
        onFailed: (code: Int, message: String) -> Unit
    ) {
        InterstitialAd.load(
            application,
            AdUnitIds.INTERSTITIAL,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) = onLoaded(ad)
                override fun onAdFailedToLoad(loadAdError: LoadAdError) =
                    onFailed(loadAdError.code, loadAdError.message)
            }
        )
    }

    override fun loadRewarded(
        onLoaded: (RewardedAd) -> Unit,
        onFailed: (code: Int, message: String) -> Unit
    ) {
        RewardedAd.load(
            application,
            AdUnitIds.REWARDED,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) = onLoaded(ad)
                override fun onAdFailedToLoad(loadAdError: LoadAdError) =
                    onFailed(loadAdError.code, loadAdError.message)
            }
        )
    }

    override fun loadRewardedInterstitial(
        onLoaded: (RewardedInterstitialAd) -> Unit,
        onFailed: (code: Int, message: String) -> Unit
    ) {
        if (!BuildConfig.DEBUG && AdUnitIds.isSampleTestUnitId(AdUnitIds.REWARDED_INTERSTITIAL)) {
            DeltaRunLog.w("AdSdkGateway", "Blocked sample test rewarded interstitial unit ID in release build")
            onFailed(0, "Rewarded interstitial ad unit ID not configured for release")
            return
        }
        RewardedInterstitialAd.load(
            application,
            AdUnitIds.REWARDED_INTERSTITIAL,
            AdRequest.Builder().build(),
            object : RewardedInterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedInterstitialAd) = onLoaded(ad)
                override fun onAdFailedToLoad(loadAdError: LoadAdError) =
                    onFailed(loadAdError.code, loadAdError.message)
            }
        )
    }

    override fun loadNative(
        onLoaded: (NativeAd) -> Unit,
        onFailed: (code: Int, message: String) -> Unit
    ) {
        val loader = AdLoader.Builder(application, AdUnitIds.NATIVE)
            .forNativeAd { ad -> onLoaded(ad) }
            .withAdListener(object : AdListener() {
                override fun onAdFailedToLoad(loadAdError: LoadAdError) =
                    onFailed(loadAdError.code, loadAdError.message)
            })
            .withNativeAdOptions(
                NativeAdOptions.Builder()
                    .setAdChoicesPlacement(NativeAdOptions.ADCHOICES_TOP_RIGHT)
                    .build()
            )
            .build()
        loader.loadAd(AdRequest.Builder().build())
    }
}
