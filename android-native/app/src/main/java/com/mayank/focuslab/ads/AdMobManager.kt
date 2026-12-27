package com.mayank.focuslab.ads

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.mayank.focuslab.BuildConfig
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Google Mobile Ads SDK manager matching exact FocusLab ad rules:
 * - Banner shown ONLY on outer tabs (never inside active Arena).
 * - Interstitial every 3rd completed drill after drill #1, with 3.5s safety timeout.
 * - Rewarded ad grants +1 free Streak Freeze.
 * - Debug builds automatically use Google test ad units via `BuildConfig.FORCE_TEST_ADS`.
 */
class AdMobManager(private val appContext: Context) {

    @Volatile
    var useTestAds: Boolean = BuildConfig.FORCE_TEST_ADS

    private val mainHandler = Handler(Looper.getMainLooper())
    private var initialized = false
    private var interstitialAd: InterstitialAd? = null
    private var rewardedAd: RewardedAd? = null
    private var loadingInterstitial = false
    private var loadingRewarded = false

    val bannerAdUnitId: String
        get() = if (useTestAds) TEST_BANNER_ID else PROD_BANNER_ID

    private val interstitialAdUnitId: String
        get() = if (useTestAds) TEST_INTERSTITIAL_ID else PROD_INTERSTITIAL_ID

    private val rewardedAdUnitId: String
        get() = if (useTestAds) TEST_REWARDED_ID else PROD_REWARDED_ID

    fun initialize(testAdsOverride: String? = null) {
        useTestAds = when (testAdsOverride) {
            "1" -> true
            "0" -> false
            else -> BuildConfig.FORCE_TEST_ADS
        }
        if (initialized) return
        initialized = true
        runCatching {
            MobileAds.initialize(appContext) {
                preloadInterstitial()
                preloadRewarded()
            }
        }
    }

    fun preloadInterstitial() {
        if (loadingInterstitial || interstitialAd != null) return
        loadingInterstitial = true
        val req = AdRequest.Builder().build()
        InterstitialAd.load(
            appContext,
            interstitialAdUnitId,
            req,
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    loadingInterstitial = false
                    interstitialAd = ad
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    loadingInterstitial = false
                    interstitialAd = null
                }
            },
        )
    }

    fun preloadRewarded() {
        if (loadingRewarded || rewardedAd != null) return
        loadingRewarded = true
        val req = AdRequest.Builder().build()
        RewardedAd.load(
            appContext,
            rewardedAdUnitId,
            req,
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    loadingRewarded = false
                    rewardedAd = ad
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    loadingRewarded = false
                    rewardedAd = null
                }
            },
        )
    }

    /**
     * Exact pacing rule: show interstitial on every 3rd completed drill after drill #1
     * (completedCount > 1 && completedCount % 3 == 0). Always invokes [onDone] exactly once,
     * protected by a 3.5s safety timeout so the Result modal never stalls.
     */
    fun maybeShowInterstitial(
        activity: Activity,
        completedCount: Int,
        onDone: () -> Unit,
    ) {
        val shouldShow = completedCount > 1 && completedCount % 3 == 0
        val ready = interstitialAd
        if (!shouldShow || ready == null) {
            preloadInterstitial()
            onDone()
            return
        }

        val finished = AtomicBoolean(false)
        val finishOnce: () -> Unit = {
            if (finished.compareAndSet(false, true)) {
                mainHandler.post { onDone() }
            }
        }

        val timeout = Runnable { finishOnce() }
        mainHandler.postDelayed(timeout, INTERSTITIAL_TIMEOUT_MS)

        interstitialAd = null
        ready.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                mainHandler.removeCallbacks(timeout)
                preloadInterstitial()
                finishOnce()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                mainHandler.removeCallbacks(timeout)
                preloadInterstitial()
                finishOnce()
            }
        }
        runCatching {
            ready.show(activity)
        }.onFailure {
            mainHandler.removeCallbacks(timeout)
            preloadInterstitial()
            finishOnce()
        }
    }

    fun showRewardedForFreeze(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onUnavailable: (String) -> Unit,
    ) {
        val cached = rewardedAd
        if (cached != null) {
            presentRewarded(activity, cached, onRewardEarned, onUnavailable)
            return
        }

        val req = AdRequest.Builder().build()
        RewardedAd.load(
            activity,
            rewardedAdUnitId,
            req,
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    presentRewarded(activity, ad, onRewardEarned, onUnavailable)
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    rewardedAd = null
                    onUnavailable("Rewarded ad unavailable right now. Try again shortly.")
                }
            },
        )
    }

    private fun presentRewarded(
        activity: Activity,
        ad: RewardedAd,
        onRewardEarned: () -> Unit,
        onUnavailable: (String) -> Unit,
    ) {
        rewardedAd = null
        var rewarded = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                preloadRewarded()
                if (rewarded) {
                    onRewardEarned()
                }
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                preloadRewarded()
                onUnavailable("Could not display ad. Please try again.")
            }
        }
        runCatching {
            ad.show(activity) {
                rewarded = true
            }
        }.onFailure {
            preloadRewarded()
            onUnavailable("Ad display failed. Please try again.")
        }
    }

    companion object {
        const val PROD_BANNER_ID = "ca-app-pub-5819250339610214/3641227373"
        const val PROD_INTERSTITIAL_ID = "ca-app-pub-5819250339610214/4275972994"
        const val PROD_REWARDED_ID = "ca-app-pub-5819250339610214/5001364329"

        const val TEST_BANNER_ID = "ca-app-pub-3940256099942544/6300978111"
        const val TEST_INTERSTITIAL_ID = "ca-app-pub-3940256099942544/1033173712"
        const val TEST_REWARDED_ID = "ca-app-pub-3940256099942544/5224354917"

        private const val INTERSTITIAL_TIMEOUT_MS = 3500L
    }
}

@Composable
fun AdMobBannerBar(
    adUnitId: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        AndroidView(
            modifier = Modifier.fillMaxWidth(),
            factory = { ctx ->
                AdView(ctx).apply {
                    setAdSize(AdSize.BANNER)
                    this.adUnitId = adUnitId
                    loadAd(AdRequest.Builder().build())
                }
            },
        )
    }
}
