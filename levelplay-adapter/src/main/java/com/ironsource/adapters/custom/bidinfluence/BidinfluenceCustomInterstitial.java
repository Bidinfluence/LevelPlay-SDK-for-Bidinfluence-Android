package com.ironsource.adapters.custom.bidinfluence;

import android.app.Activity;
import android.content.Context;

import com.bidinfluence.sdk.BidinfluenceSDK;
import com.bidinfluence.sdk.interfaces.AdCallback;
import com.ironsource.mediationsdk.adunit.adapter.BaseInterstitial;
import com.ironsource.mediationsdk.adunit.adapter.listener.InterstitialAdListener;
import com.ironsource.mediationsdk.adunit.adapter.utility.AdData;
import com.ironsource.mediationsdk.adunit.adapter.utility.AdapterErrorType;
import com.ironsource.mediationsdk.adunit.adapter.utility.AdapterErrors;
import com.ironsource.mediationsdk.model.NetworkSettings;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Load does not request a creative. SDK 1.0.0 has no preload API
 * ({@code get*AdView} renders immediately), so the only SSP request happens in {@link #showAd}.
 * Default format is interstitial video. Set instance param {@code interstitial_format=image}
 * for a static image interstitial.
 */
public class BidinfluenceCustomInterstitial extends BaseInterstitial<BidinfluenceCustomAdapter> {

    @Nullable private volatile String readyPlacementId;
    private volatile boolean imageFormat;
    @Nullable private ShowCallback activeCallback;

    public BidinfluenceCustomInterstitial(NetworkSettings networkSettings) {
        super(networkSettings);
    }

    @Override
    public void loadAd(@NotNull AdData adData, @NotNull Context context, @NotNull InterstitialAdListener listener) {
        BidinfluenceLevelPlayServerParams params = BidinfluenceLevelPlayServerParams.from(adData);
        String placementId = params.placementId;
        if (placementId == null || placementId.isEmpty()) {
            BidinfluenceLevelPlayState.runOnMain(() ->
                    listener.onAdLoadFailed(AdapterErrorType.ADAPTER_ERROR_TYPE_INTERNAL, AdapterErrors.ADAPTER_ERROR_MISSING_PARAMS, "Missing placementId"));
            return;
        }
        readyPlacementId = placementId;
        imageFormat = params.imageInterstitial;
        BidinfluenceLevelPlayState.runOnMain(listener::onAdLoadSuccess);
    }

    @Override
    public boolean isAdAvailable(@NotNull AdData adData) {
        BidinfluenceLevelPlayServerParams params = BidinfluenceLevelPlayServerParams.from(adData);
        return params.placementId != null && params.placementId.equals(readyPlacementId);
    }

    @Override
    public void showAd(@NotNull AdData adData, @NotNull Activity activity, @NotNull InterstitialAdListener listener) {
        BidinfluenceLevelPlayServerParams params = BidinfluenceLevelPlayServerParams.from(adData);
        String placementId = params.placementId;
        if (placementId == null || placementId.isEmpty()) {
            listener.onAdShowFailed(AdapterErrors.ADAPTER_ERROR_MISSING_PARAMS, "Missing placementId");
            return;
        }
        if (!placementId.equals(readyPlacementId)) {
            listener.onAdShowFailed(AdapterErrors.ADAPTER_ERROR_AD_EXPIRED, "Interstitial ad is not ready");
            return;
        }
        readyPlacementId = null;
        boolean showImage = params.imageInterstitial || imageFormat;
        ShowCallback callback = new ShowCallback(listener);
        activeCallback = callback;
        BidinfluenceLevelPlayInitHelper.whenSdkReady(activity, adData, () -> {
            try {
                BidinfluenceLevelPlayTelevision.applyPolicy(activity, params.videoFullscreenPolicy, false);
                if (showImage) {
                    BidinfluenceSDK.showImageAd(placementId, callback);
                } else {
                    BidinfluenceSDK.showInterstitialVideoAd(placementId, callback);
                }
            } catch (Throwable throwable) {
                BidinfluenceLevelPlayState.runOnMain(() ->
                        listener.onAdShowFailed(AdapterErrors.ADAPTER_ERROR_INTERNAL, throwable.getMessage()));
            }
        }, () -> BidinfluenceLevelPlayState.runOnMain(() ->
                listener.onAdShowFailed(AdapterErrors.ADAPTER_ERROR_INTERNAL, "BidinfluenceSDK is not initialized")));
    }

    @Override
    public void destroyAd(@NotNull AdData adData) {
        readyPlacementId = null;
        if (activeCallback != null) {
            activeCallback.clear();
            activeCallback = null;
        }
    }

    static final class ShowCallback implements AdCallback {
        @Nullable private InterstitialAdListener listener;

        ShowCallback(InterstitialAdListener listener) {
            this.listener = listener;
        }

        void clear() {
            listener = null;
        }

        @Override
        public void onAdLoading(String placementId) {
        }

        @Override
        public void onAdLoaded(String placementId) {
        }

        @Override
        public void onAdDisplayed(String placementId) {
            InterstitialAdListener current = listener;
            if (current != null) {
                BidinfluenceLevelPlayState.runOnMain(current::onAdOpened);
            }
        }

        @Override
        public void onAdClicked(String placementId) {
            InterstitialAdListener current = listener;
            if (current != null) {
                BidinfluenceLevelPlayState.runOnMain(current::onAdClicked);
            }
        }

        @Override
        public void onAdClosed(String placementId) {
            InterstitialAdListener current = listener;
            if (current != null) {
                BidinfluenceLevelPlayState.runOnMain(current::onAdClosed);
            }
        }

        @Override
        public void onAdFailed(String placementId, int errorCode, String errorMessage) {
            InterstitialAdListener current = listener;
            if (current != null) {
                BidinfluenceLevelPlayState.runOnMain(() ->
                        current.onAdShowFailed(BidinfluenceLevelPlayErrors.errorCode(errorCode), errorMessage));
            }
        }
    }
}
