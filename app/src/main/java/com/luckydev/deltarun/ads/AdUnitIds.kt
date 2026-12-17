package com.luckydev.deltarun.ads

object AdUnitIds {
    const val APP_ID = "ca-app-pub-3093045675277628~1335015272"
    const val APP_OPEN = "ca-app-pub-3093045675277628/8296135757"
    const val BANNER = "ca-app-pub-3093045675277628/9035723541"
    const val INTERSTITIAL = "ca-app-pub-3093045675277628/4488752682"
    const val NATIVE = "ca-app-pub-3093045675277628/4161449620"
    const val REWARDED = "ca-app-pub-3093045675277628/3565894110"
    // Replace with your production AdMob Rewarded Interstitial unit ID before enabling in Play/OPPO release
    const val REWARDED_INTERSTITIAL = "ca-app-pub-3940256099942544/5354046379"

    private const val SAMPLE_TEST_PREFIX = "ca-app-pub-3940256099942544/"

    fun isSampleTestUnitId(adUnitId: String): Boolean =
        adUnitId.startsWith(SAMPLE_TEST_PREFIX)
}
