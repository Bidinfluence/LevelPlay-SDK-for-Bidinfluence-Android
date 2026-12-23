package com.ironsource.adapters.custom.bidinfluence;

import android.app.Activity;
import android.content.Context;

import com.bidinfluence.sdk.BidinfluenceSDK;
import com.bidinfluence.sdk.interfaces.AdCallback;
import com.ironsource.mediationsdk.adunit.adapter.BaseRewardedVideo;
import com.ironsource.mediationsdk.adunit.adapter.listener.RewardedVideoAdListener;
import com.ironsource.mediationsdk.adunit.adapter.utility.AdData;
import com.ironsource.mediationsdk.adunit.adapter.utility.AdapterErrorType;
import com.ironsource.mediationsdk.adunit.adapter.utility.AdapterErrors;
import com.ironsource.mediationsdk.model.NetworkSettings;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Load does not request a creative. The only SSP request is {@link BidinfluenceSDK#showRewardedVideoAd}
 * inside {@link #showAd}. Reward is {@code onUserRewarded} only — never completion, skip, or close.
 */
public class BidinfluenceCustomRewardedVideo extends BaseRewardedVideo<BidinfluenceCustomAdapter> {

    @Nullable private volatile String readyPlacementId;
    @Nullable private ShowCallback activeCallback;

    public BidinfluenceCustomRewardedVideo(NetworkSettings networkSettings) {
        super(networkSettings);
    }

    @Override
    public void loadAd(@NotNull AdData adData, @NotNull Context context, @NotNull RewardedVideoAdListener listener) {
        BidinfluenceLevelPlayServerParams params = BidinfluenceLevelPlayServerParams.from(adData);
        String placementId = params.placementId;
        if (placementId == null || placementId.isEmpty()) {
            BidinfluenceLevelPlayState.runOnMain(() ->
                    listener.onAdLoadFailed(AdapterErrorType.ADAPTER_ERROR_TYPE_INTERNAL, AdapterErrors.ADAPTER_ERROR_MISSING_PARAMS, "Missing placementId"));
            return;
        }
        readyPlacementId = placementId;
        BidinfluenceLevelPlayState.runOnMain(listener::onAdLoadSuccess);
    }

    @Override
    public boolean isAdAvailable(@NotNull AdData adData) {
        BidinfluenceLevelPlayServerParams params = BidinfluenceLevelPlayServerParams.from(adData);
        return params.placementId != null && params.placementId.equals(readyPlacementId);
    }

    @Override
    public void showAd(@NotNull AdData adData, @NotNull Activity activity, @NotNull RewardedVideoAdListener listener) {
        BidinfluenceLevelPlayServerParams params = BidinfluenceLevelPlayServerParams.from(adData);
        String placementId = params.placementId;
        if (placementId == null || placementId.isEmpty()) {
            listener.onAdShowFailed(AdapterErrors.ADAPTER_ERROR_MISSING_PARAMS, "Missing placementId");
            return;
        }
        if (!placementId.equals(readyPlacementId)) {
            listener.onAdShowFailed(AdapterErrors.ADAPTER_ERROR_AD_EXPIRED, "Rewarded ad is not ready");
            return;
        }
        readyPlacementId = null;
        ShowCallback callback = new ShowCallback(listener);
        activeCallback = callback;
        BidinfluenceLevelPlayInitHelper.whenSdkReady(activity, adData, () -> {
            try {
                BidinfluenceLevelPlayTelevision.applyPolicy(activity, params.videoFullscreenPolicy, false);
                BidinfluenceSDK.showRewardedVideoAd(placementId, callback);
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
        @Nullable private RewardedVideoAdListener listener;
        private boolean didReward;

        ShowCallback(RewardedVideoAdListener listener) {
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
            RewardedVideoAdListener current = listener;
            if (current == null) {
                return;
            }
            BidinfluenceLevelPlayState.runOnMain(() -> {
                current.onAdOpened();
                try {
                    current.onAdVisible();
                } catch (Throwable ignored) {
                }
            });
        }

        @Override
        public void onAdClicked(String placementId) {
            RewardedVideoAdListener current = listener;
            if (current != null) {
                BidinfluenceLevelPlayState.runOnMain(current::onAdClicked);
            }
        }

        @Override
        public void onAdClosed(String placementId) {
            RewardedVideoAdListener current = listener;
            if (current != null) {
                BidinfluenceLevelPlayState.runOnMain(current::onAdClosed);
            }
        }

        @Override
        public void onAdFailed(String placementId, int errorCode, String errorMessage) {
            RewardedVideoAdListener current = listener;
            if (current != null) {
                BidinfluenceLevelPlayState.runOnMain(() ->
                        current.onAdShowFailed(BidinfluenceLevelPlayErrors.errorCode(errorCode), errorMessage));
            }
        }

        @Override
        public void onVideoAdStarted(String placementId) {
            RewardedVideoAdListener current = listener;
            if (current != null) {
                BidinfluenceLevelPlayState.runOnMain(current::onAdStarted);
            }
        }

        @Override
        public void onVideoAdCompleted(String placementId) {
            RewardedVideoAdListener current = listener;
            if (current != null) {
                BidinfluenceLevelPlayState.runOnMain(current::onAdEnded);
            }
        }

        @Override
        public void onVideoAdSkipped(String placementId) {
            // Skip never grants a reward.
        }

        @Override
        public void onUserRewarded(String placementId) {
            if (didReward) {
                return;
            }
            didReward = true;
            RewardedVideoAdListener current = listener;
            if (current != null) {
                BidinfluenceLevelPlayState.runOnMain(current::onAdRewarded);
            }
        }
    }
}
