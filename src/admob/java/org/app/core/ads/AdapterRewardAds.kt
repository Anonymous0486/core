package org.app.core.ads

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.util.Log
import com.facebook.appevents.AppEventsConstants.EVENT_NAME_AD_IMPRESSION
import com.facebook.appevents.AppEventsConstants.EVENT_PARAM_CURRENCY
import com.google.android.gms.ads.*
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import org.app.core.ads.openads.AdapterOpenAppManager
import org.app.core.ads.base.RewardAds
import timber.log.Timber

class AdapterRewardAds(context: Context, adId: String, private val eventId: String) :
    RewardAds<RewardedAd?>(context, adId) {

    override fun loadAds() {
        super.loadAds()
        val adRequest = AdRequest.Builder().build()
        RewardedAd.load(
            context,
            adId,
            adRequest,
            object : RewardedAdLoadCallback() {
            override fun onAdLoaded(rewardedAd: RewardedAd) {
                Log.d(TAG, "RewardAdmob onAdLoaded. Adapter class name: ${rewardedAd.responseInfo.mediationAdapterClassName}")
                rewardedAd.fullScreenContentCallback = mListener
                rewardedAd.onPaidEventListener = onPaidEventListener
                ads = rewardedAd
                onLoadSuccess()
            }

            override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                Log.d(TAG, "RewardAdmob onAdLoadFailed: ${loadAdError.message}")
                onLoadFailed(loadAdError.message)
            }
        })
    }

    override fun showAds(activity: Activity) {

        if (activity.isFinishing || activity.isDestroyed) {
            onShowError("Activity is not valid")
            return
        }
        ads?.show(activity){
            Log.d(TAG, "RewardAdmob onUserRewarded: amount=${it.amount}, type=${it.type}")
            onUserRewarded(it.amount, it.type)
        }
    }

    override fun destroyAds() {
        super.destroyAds()
        ads = null
    }

    private var mListener: AdmobRewardCallback? = null
        get() {
            if (field == null) {
                field = AdmobRewardCallback()
            }
            return field
        }

    private var onPaidEventListener: AdmobPaidEventCallback? = null
        get() {
            if (field == null) {
                field = AdmobPaidEventCallback()
            }
            return field
        }

    private inner class AdmobRewardCallback : FullScreenContentCallback() {
        override fun onAdFailedToShowFullScreenContent(adError: AdError) {
            Log.d(TAG, "RewardAdmob onAdFailedToShowFullScreenContent: ${adError.message}")
            onShowError(adError.message)
        }

        override fun onAdDismissedFullScreenContent() {
            Log.d(TAG, "RewardAdmob onAdDismissedFullScreenContent")
            AdapterOpenAppManager.isAdOtherShowFullScreen = false
            CoreAds.instance.lastFullAdsTime = System.currentTimeMillis()
            onClosed()
        }

        override fun onAdShowedFullScreenContent() {
            Log.d(TAG, "RewardAdmob onAdShowedFullScreenContent")
            AdapterOpenAppManager.isAdOtherShowFullScreen = true
            onShowSuccess()
        }

        override fun onAdClicked() {
            Log.d(TAG, "RewardAdmob onAdClicked")
    
            val param = Bundle().apply {
                this.putString("eventType", "Clicked")
            }
            CoreAds.instance.logFirebaseEvent(eventId, param)
        }

        override fun onAdImpression() {
            Log.d(TAG, "RewardAdmob onAdImpression")
        }
    }

    private inner class AdmobPaidEventCallback : OnPaidEventListener {
        override fun onPaidEvent(adValue: AdValue) {
            val value = (adValue.valueMicros / 1000000.0)
            Timber.tag(TAG).i("AdapterRewardAds onPaidEvent -> ${adValue.valueMicros} - $value - ${adValue.currencyCode}")

            val params = Bundle()
            params.putString(EVENT_PARAM_CURRENCY, adValue.currencyCode)
            CoreAds.instance.logFbEvent(EVENT_NAME_AD_IMPRESSION, value, params)

            val loadedAdapterResponseInfo= ads?.responseInfo?.loadedAdapterResponseInfo
            CoreAds.instance.dispatchAdPaid(adValue, loadedAdapterResponseInfo?.adSourceName ?: "")
        }
    }
}