package org.app.core.ads.openads

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.util.Log
import com.facebook.appevents.AppEventsConstants.EVENT_NAME_AD_IMPRESSION
import com.facebook.appevents.AppEventsConstants.EVENT_PARAM_CURRENCY
import com.google.android.gms.ads.*
import com.google.android.gms.ads.appopen.AppOpenAd
import org.app.core.ads.CoreAds
import org.app.core.ads.base.OpenAds
import timber.log.Timber

class AdapterOpenAds(context: Context,
                     adId: String,
                     private val eventId: String,
                     private var tag: String = "AppOpenAdmob") :
    OpenAds<AppOpenAd?>(context, adId) {

    override fun loadAds() {
        super.loadAds()
        val adRequest = AdRequest.Builder().build()
        AppOpenAd.load(
            context,
            adId,
            adRequest,
            object : AppOpenAd.AppOpenAdLoadCallback() {
                override fun onAdLoaded(ad: AppOpenAd) {
                    Log.d(TAG, "$tag onAdLoaded. Adapter class name: ${ad.responseInfo.mediationAdapterClassName}")
                    ad.fullScreenContentCallback = mListener
                    ad.onPaidEventListener = onPaidEventListener
                    ads = ad
                    onLoadSuccess()
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    Log.d(TAG, "$tag onAdFailedToLoad: ${loadAdError.code}")
                    Log.d(TAG, "$tag onAdFailedToLoad: ${loadAdError.message}")
                    Log.d(TAG, "$tag onAdFailedToLoad: ${loadAdError.responseInfo}")
                    onLoadFailed(loadAdError.message)
                }
            })
    }

    override fun showAds(activity: Activity) {
        super.showAds(activity)
        super.showAds(activity)

        if (activity.isFinishing || activity.isDestroyed) {
            onShowError("Activity is not valid")
            return
        }

        ads?.show(activity)
    }

    override fun destroyAds() {
        super.destroyAds()
        ads = null
    }

    private var mListener: AdmobOpenAdsCallback? = null
        get() {
            if (field == null) {
                field = AdmobOpenAdsCallback()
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

    private inner class AdmobOpenAdsCallback : FullScreenContentCallback() {
        override fun onAdFailedToShowFullScreenContent(adError: AdError) {
            Log.d(TAG, "$tag onAdFailedToShowFullScreenContent: ${adError.message}")
            onShowError(adError.message)
        }

        override fun onAdDismissedFullScreenContent() {
            Log.d(TAG, "$tag onAdDismissedFullScreenContent")
            AdapterOpenAppManager.isAdOtherShowFullScreen = false
            CoreAds.instance.lastFullAdsTime = System.currentTimeMillis()
            onClosed()
        }

        override fun onAdShowedFullScreenContent() {
            Log.d(TAG, "$tag onAdShowedFullScreenContent")
            AdapterOpenAppManager.isAdOtherShowFullScreen = true
            onShowSuccess()
        }

        override fun onAdClicked() {
            Log.d(TAG, "$tag onAdClicked")
            val param = Bundle().apply {
                this.putString("eventType", "Clicked")
            }
    
            CoreAds.instance.logFirebaseEvent(eventId, param)
        }

        override fun onAdImpression() {
            Log.d(TAG, "$tag onAdImpression")
        }
    }

    private inner class AdmobPaidEventCallback : OnPaidEventListener {
        override fun onPaidEvent(adValue: AdValue) {
            val value = (adValue.valueMicros / 1000000.0)
            Timber.tag(tag).i("$adId onPaidEvent -> ${adValue.valueMicros} - $value - ${adValue.currencyCode}")
            val params = Bundle()
            params.putString(EVENT_PARAM_CURRENCY, adValue.currencyCode)
            CoreAds.instance.logFbEvent(EVENT_NAME_AD_IMPRESSION, value, params)

            val loadedAdapterResponseInfo= ads?.responseInfo?.loadedAdapterResponseInfo
            CoreAds.instance.dispatchAdPaid(adValue, loadedAdapterResponseInfo?.adSourceName ?: "")
        }
    }
}