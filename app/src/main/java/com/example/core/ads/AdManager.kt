package com.example.core.ads

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import com.google.ads.mediation.admob.AdMobAdapter
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Official Google AdMob + User Messaging Platform (UMP) Manager.
 * - Initializes asynchronously so gameplay framerate is never blocked.
 * - Strictly uses Google's official TEST unit IDs (`AdConfig`).
 * - Zero reward is ever granted inside `onAdClicked()`; only `OnUserEarnedRewardListener` passes.
 */
class AdManager(private val appContext: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())

    private var initialized = false
    private var interstitialAd: InterstitialAd? = null
    private var rewardedAd: RewardedAd? = null
    private var isInterstitialLoading = false
    private var isRewardedLoading = false

    private val _isRewardedReady = MutableStateFlow(false)
    val isRewardedReady: StateFlow<Boolean> = _isRewardedReady.asStateFlow()

    private val _isInterstitialReady = MutableStateFlow(false)
    val isInterstitialReady: StateFlow<Boolean> = _isInterstitialReady.asStateFlow()

    private val _privacyOptionsRequired = MutableStateFlow(false)
    val privacyOptionsRequired: StateFlow<Boolean> = _privacyOptionsRequired.asStateFlow()

    private val _canRequestAds = MutableStateFlow(true)
    val canRequestAds: StateFlow<Boolean> = _canRequestAds.asStateFlow()

    @Volatile
    var nonPersonalizedAds: Boolean = false

    fun buildAdRequest(): AdRequest {
        val builder = AdRequest.Builder()
        if (nonPersonalizedAds) {
            val extras = Bundle().apply { putString("npa", "1") }
            builder.addNetworkExtrasBundle(AdMobAdapter::class.java, extras)
        }
        return builder.build()
    }

    /**
     * Requests UMP consent status, shows form if required in EEA/UK/applicable regions,
     * then initializes MobileAds safely on a background thread.
     */
    fun initializeAndRequestConsent(activity: Activity, onReady: () -> Unit = {}) {
        try {
            val consentInfo = UserMessagingPlatform.getConsentInformation(activity)
            val params = ConsentRequestParameters.Builder().build()
            consentInfo.requestConsentInfoUpdate(
                activity,
                params,
                {
                    UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) {
                        _privacyOptionsRequired.value =
                            consentInfo.privacyOptionsRequirementStatus ==
                                ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
                        _canRequestAds.value = consentInfo.canRequestAds()
                        if (consentInfo.canRequestAds()) {
                            initMobileAds(onReady)
                        }
                    }
                },
                {
                    // On offline/network failure, keep non-personalized test ads safe without crashing
                    _canRequestAds.value = consentInfo.canRequestAds() || AdConfig.IS_TEST_MODE
                    initMobileAds(onReady)
                }
            )
        } catch (_: Exception) {
            initMobileAds(onReady)
        }
    }

    fun showPrivacyOptionsForm(activity: Activity, onDismiss: (String?) -> Unit = {}) {
        try {
            UserMessagingPlatform.showPrivacyOptionsForm(activity) { formError ->
                val consentInfo = UserMessagingPlatform.getConsentInformation(activity)
                _canRequestAds.value = consentInfo.canRequestAds()
                onDismiss(formError?.message)
            }
        } catch (e: Exception) {
            onDismiss(e.localizedMessage)
        }
    }

    fun initMobileAds(onReady: () -> Unit = {}) {
        if (initialized) {
            onReady()
            return
        }
        initialized = true
        scope.launch {
            try {
                MobileAds.initialize(appContext) {
                    preloadInterstitial()
                    preloadRewarded()
                    onReady()
                }
            } catch (_: Exception) {
                // Safe no-op in headless unit test environments
            }
        }
    }

    fun preloadInterstitial() {
        if (!initialized || !_canRequestAds.value || isInterstitialLoading || interstitialAd != null) return
        isInterstitialLoading = true
        mainHandler.post {
            try {
                InterstitialAd.load(
                    appContext,
                    AdConfig.TEST_INTERSTITIAL_ID,
                    buildAdRequest(),
                    object : InterstitialAdLoadCallback() {
                        override fun onAdLoaded(ad: InterstitialAd) {
                            interstitialAd = ad
                            isInterstitialLoading = false
                            _isInterstitialReady.value = true
                        }

                        override fun onAdFailedToLoad(error: LoadAdError) {
                            interstitialAd = null
                            isInterstitialLoading = false
                            _isInterstitialReady.value = false
                        }
                    }
                )
            } catch (_: Exception) {
                isInterstitialLoading = false
                _isInterstitialReady.value = false
            }
        }
    }

    fun preloadRewarded() {
        if (!initialized || !_canRequestAds.value || isRewardedLoading || rewardedAd != null) return
        isRewardedLoading = true
        mainHandler.post {
            try {
                RewardedAd.load(
                    appContext,
                    AdConfig.TEST_REWARDED_ID,
                    buildAdRequest(),
                    object : RewardedAdLoadCallback() {
                        override fun onAdLoaded(ad: RewardedAd) {
                            rewardedAd = ad
                            isRewardedLoading = false
                            _isRewardedReady.value = true
                        }

                        override fun onAdFailedToLoad(error: LoadAdError) {
                            rewardedAd = null
                            isRewardedLoading = false
                            _isRewardedReady.value = false
                        }
                    }
                )
            } catch (_: Exception) {
                isRewardedLoading = false
                _isRewardedReady.value = false
            }
        }
    }

    fun showInterstitial(
        activity: Activity,
        onImpression: () -> Unit,
        onClick: () -> Unit,
        onDismiss: () -> Unit
    ): Boolean {
        val ad = interstitialAd ?: run {
            preloadInterstitial()
            return false
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                onImpression()
            }

            override fun onAdClicked() {
                // Strictly analytics only — never grants currency
                onClick()
            }

            override fun onAdDismissedFullScreenContent() {
                interstitialAd = null
                _isInterstitialReady.value = false
                preloadInterstitial()
                onDismiss()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                interstitialAd = null
                _isInterstitialReady.value = false
                preloadInterstitial()
                onDismiss()
            }
        }
        return try {
            ad.show(activity)
            true
        } catch (_: Exception) {
            interstitialAd = null
            _isInterstitialReady.value = false
            false
        }
    }

    fun showRewarded(
        activity: Activity,
        onImpression: () -> Unit,
        onClick: () -> Unit,
        onUserEarnedReward: () -> Unit,
        onDismiss: (earned: Boolean) -> Unit
    ): Boolean {
        val ad = rewardedAd ?: run {
            preloadRewarded()
            return false
        }
        var earned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                onImpression()
            }

            override fun onAdClicked() {
                // Strictly analytics only — NEVER grants coins on click!
                onClick()
            }

            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                _isRewardedReady.value = false
                preloadRewarded()
                onDismiss(earned)
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                rewardedAd = null
                _isRewardedReady.value = false
                preloadRewarded()
                onDismiss(false)
            }
        }
        return try {
            ad.show(activity) {
                earned = true
                onUserEarnedReward()
            }
            true
        } catch (_: Exception) {
            rewardedAd = null
            _isRewardedReady.value = false
            false
        }
    }
}
