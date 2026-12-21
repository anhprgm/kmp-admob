package com.teh.software.tehkmpadmob

import com.teh.software.tehkmpadmob.consent.ConsentForm
import com.teh.software.tehkmpadmob.consent.ConsentManager
import com.teh.software.tehkmpadmob.consent.ConsentRequestParameters
import com.teh.software.tehkmpadmob.consent.FormError
import com.teh.software.tehkmpadmob.fullscreen.AppOpenAd
import com.teh.software.tehkmpadmob.fullscreen.FullScreenAd
import com.teh.software.tehkmpadmob.fullscreen.FullScreenContentCallback
import com.teh.software.tehkmpadmob.fullscreen.InterstitialAd
import com.teh.software.tehkmpadmob.fullscreen.OnUserEarnedRewardListener
import com.teh.software.tehkmpadmob.fullscreen.RewardItem
import com.teh.software.tehkmpadmob.fullscreen.RewardedAd
import com.teh.software.tehkmpadmob.fullscreen.RewardedFullScreenAd
import com.teh.software.tehkmpadmob.fullscreen.RewardedInterstitialAd
import com.teh.software.tehkmpadmob.nativead.NativeAd
import com.teh.software.tehkmpadmob.nativead.NativeAdListener
import com.teh.software.tehkmpadmob.nativead.NativeAdOptions
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

// Suspending versions of the callback APIs. Call on the main dispatcher.

// ---------------------------------------------------------------------------
// SDK
// ---------------------------------------------------------------------------

suspend fun AdMobSdk.awaitInitialization(): InitializationStatus =
    suspendCancellableCoroutine { cont -> initialize { cont.resumeIfActive(it) } }

// ---------------------------------------------------------------------------
// Load full screen
// ---------------------------------------------------------------------------

suspend fun AdMobSdk.loadInterstitialAd(
    adUnitId: String,
    request: AdRequest = AdRequest(),
): AdLoadResult<InterstitialAd> = awaitLoad { loadInterstitialAd(adUnitId, request, it) }

suspend fun AdMobSdk.loadRewardedAd(
    adUnitId: String,
    request: AdRequest = AdRequest(),
): AdLoadResult<RewardedAd> = awaitLoad { loadRewardedAd(adUnitId, request, it) }

suspend fun AdMobSdk.loadRewardedInterstitialAd(
    adUnitId: String,
    request: AdRequest = AdRequest(),
): AdLoadResult<RewardedInterstitialAd> = awaitLoad { loadRewardedInterstitialAd(adUnitId, request, it) }

suspend fun AdMobSdk.loadAppOpenAd(
    adUnitId: String,
    request: AdRequest = AdRequest(),
): AdLoadResult<AppOpenAd> = awaitLoad { loadAppOpenAd(adUnitId, request, it) }

private suspend fun <T> awaitLoad(load: (AdLoadCallback<T>) -> Unit): AdLoadResult<T> =
    suspendCancellableCoroutine { cont ->
        load(object : AdLoadCallback<T>() {
            override fun onAdLoaded(ad: T) = cont.resumeIfActive(AdLoadResult.Success(ad))
            override fun onAdFailedToLoad(error: LoadAdError) = cont.resumeIfActive(AdLoadResult.Failure(error))
        })
    }

// ---------------------------------------------------------------------------
// Load native
// ---------------------------------------------------------------------------

/**
 * Loads one native ad. Click/impression/etc. events are forwarded to [adListener].
 * If the coroutine is cancelled before the ad arrives, the ad is destroyed.
 */
suspend fun AdMobSdk.loadNativeAd(
    adUnitId: String,
    request: AdRequest = AdRequest(),
    options: NativeAdOptions = NativeAdOptions(),
    adListener: AdListener? = null,
    activity: PlatformActivity? = null,
): AdLoadResult<NativeAd> = suspendCancellableCoroutine { cont ->
    val listener = object : NativeAdListener() {
        override fun onNativeAdLoaded(nativeAd: NativeAd) {
            if (cont.isActive) {
                // The coroutine can still be cancelled after resume, before it continues: the caller never receives the ad → destroy it here.
                cont.resume(AdLoadResult.Success(nativeAd)) { _, _, _ -> nativeAd.destroy() }
            } else {
                nativeAd.destroy()
            }
        }

        override fun onAdFailedToLoad(error: LoadAdError) {
            adListener?.onAdFailedToLoad(error)
            cont.resumeIfActive(AdLoadResult.Failure(error))
        }

        override fun onAdImpression() { adListener?.onAdImpression() }
        override fun onAdClicked() { adListener?.onAdClicked() }
        override fun onAdOpened() { adListener?.onAdOpened() }
        override fun onAdClosed() { adListener?.onAdClosed() }
        override fun onAdSwipeGestureClicked() { adListener?.onAdSwipeGestureClicked() }
    }
    createNativeAdLoader(adUnitId, listener, options, activity).loadAd(request)
}

// ---------------------------------------------------------------------------
// Show full screen
// ---------------------------------------------------------------------------

/**
 * Shows the ad and waits until the user closes it (or the show fails). The original callback is still invoked.
 *
 * If the app is in the background, returns [AdShowResult.Failed] immediately with [AdErrorReason.APP_NOT_FOREGROUND]; the ad can be shown later.
 */
suspend fun InterstitialAd.showAndAwait(activity: PlatformActivity? = null): AdShowResult =
    awaitShow { show(activity) }

suspend fun AppOpenAd.showAndAwait(activity: PlatformActivity? = null): AdShowResult =
    awaitShow { show(activity) }

/** Shows a rewarded / rewarded interstitial ad; [AdShowResult.Dismissed.reward] is non-`null` if the user earned the reward. */
suspend fun RewardedFullScreenAd.showAndAwait(
    activity: PlatformActivity? = null,
    onUserEarnedReward: OnUserEarnedRewardListener? = null,
): AdShowResult = awaitShow { earn ->
    show(activity) { reward ->
        earn(reward)
        onUserEarnedReward?.invoke(reward)
    }
}

private suspend fun FullScreenAd.awaitShow(present: (earn: (RewardItem) -> Unit) -> Unit): AdShowResult =
    suspendCancellableCoroutine { cont ->
        val original = fullScreenContentCallback
        var reward: RewardItem? = null

        fun finish(result: AdShowResult) {
            fullScreenContentCallback = original
            cont.resumeIfActive(result)
        }

        fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() { original?.onAdShowedFullScreenContent() }
            override fun onAdImpression() { original?.onAdImpression() }
            override fun onAdClicked() { original?.onAdClicked() }
            override fun onAdWillDismissFullScreenContent() { original?.onAdWillDismissFullScreenContent() }

            override fun onAdDismissedFullScreenContent() {
                original?.onAdDismissedFullScreenContent()
                finish(AdShowResult.Dismissed(reward))
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                original?.onAdFailedToShowFullScreenContent(error)
                finish(AdShowResult.Failed(error))
            }
        }
        present { reward = it }
    }

// ---------------------------------------------------------------------------
// Consent
// ---------------------------------------------------------------------------

/** Returns `null` on success. */
suspend fun ConsentManager.requestConsentInfoUpdate(
    parameters: ConsentRequestParameters = ConsentRequestParameters(),
    activity: PlatformActivity? = null,
): FormError? = suspendCancellableCoroutine { cont ->
    requestConsentInfoUpdate(
        parameters = parameters,
        activity = activity,
        onSuccess = { cont.resumeIfActive(null) },
        onFailure = { cont.resumeIfActive(it) },
    )
}

/** Returns `null` on success or when no form needs to be shown. */
suspend fun ConsentManager.loadAndShowConsentFormIfRequired(activity: PlatformActivity? = null): FormError? =
    suspendCancellableCoroutine { cont ->
        loadAndShowConsentFormIfRequired(activity) { cont.resumeIfActive(it) }
    }

/** Returns `null` on success. */
suspend fun ConsentManager.showPrivacyOptionsForm(activity: PlatformActivity? = null): FormError? =
    suspendCancellableCoroutine { cont ->
        showPrivacyOptionsForm(activity) { cont.resumeIfActive(it) }
    }

/** Returns `null` on success. */
suspend fun ConsentForm.show(activity: PlatformActivity? = null): FormError? =
    suspendCancellableCoroutine { cont ->
        show(activity) { cont.resumeIfActive(it) }
    }

/**
 * Google's recommended flow: update consent info → load and show the form if required.
 * Then check [ConsentManager.canRequestAds] before initializing / loading ads.
 *
 * @return the first error encountered, or `null` if there was none.
 */
suspend fun ConsentManager.gatherConsent(
    parameters: ConsentRequestParameters = ConsentRequestParameters(),
    activity: PlatformActivity? = null,
): FormError? {
    requestConsentInfoUpdate(parameters, activity)?.let { return it }
    return loadAndShowConsentFormIfRequired(activity)
}

// ---------------------------------------------------------------------------

private fun <T> CancellableContinuation<T>.resumeIfActive(value: T) {
    if (isActive) resume(value)
}
