package com.ironsource.adapters.custom.bidinfluence;

import android.content.Context;

import com.bidinfluence.sdk.BidinfluenceSDK;
import com.ironsource.mediationsdk.adunit.adapter.BaseAdapter;
import com.ironsource.mediationsdk.adunit.adapter.internal.AdapterMetaDataInterface;
import com.ironsource.mediationsdk.adunit.adapter.listener.NetworkInitializationListener;
import com.ironsource.mediationsdk.adunit.adapter.utility.AdData;
import com.ironsource.mediationsdk.adunit.adapter.utility.AdapterErrors;
import com.ironsource.mediationsdk.model.NetworkSettings;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class BidinfluenceCustomAdapter extends BaseAdapter implements AdapterMetaDataInterface {

    private static final String ADAPTER_VERSION = "1.0.0";
    private static final String SDK_VERSION = "1.0.0";

    public BidinfluenceCustomAdapter(NetworkSettings networkSettings) {
        super();
    }

    /**
     * Publisher user id sent as {@code user_id} when this adapter initializes the SDK.
     * Ignored if the host already called {@link BidinfluenceSDK#initialize}.
     */
    public static void setUserId(@Nullable String userId) {
        BidinfluenceLevelPlayInitHelper.setUserId(userId);
    }

    /**
     * GDPR / US Privacy / COPPA values applied only when this adapter initializes the SDK.
     */
    public static void setConsent(
            @Nullable Integer gdpr,
            @Nullable String gdprConsent,
            @Nullable String usPrivacy,
            @Nullable Boolean coppa
    ) {
        BidinfluenceLevelPlayInitHelper.setConsent(gdpr, gdprConsent, usPrivacy, coppa);
    }

    @Override
    public void setConsent(boolean consent) {
        BidinfluenceLevelPlayInitHelper.setGdprConsentFlag(consent);
    }

    @Override
    public void setMetaData(@NotNull String key, @NotNull List<String> values) {
        BidinfluenceLevelPlayInitHelper.onMetaData(key, values);
    }

    @Override
    public void setAdapterDebug(boolean enabled) {
        BidinfluenceLevelPlayInitHelper.setDebugEnabled(enabled);
    }

    @Override
    public void init(@NotNull AdData adData, @NotNull Context context, @Nullable NetworkInitializationListener listener) {
        if (listener == null) {
            return;
        }
        try {
            BidinfluenceLevelPlayInitHelper.ensureInitialized(context, adData);
            if (context instanceof android.app.Activity) {
                BidinfluenceLevelPlayInitHelper.whenSdkReady(
                        context,
                        adData,
                        () -> BidinfluenceLevelPlayState.runOnMain(listener::onInitSuccess),
                        () -> BidinfluenceLevelPlayState.runOnMain(() ->
                                listener.onInitFailed(AdapterErrors.ADAPTER_ERROR_INTERNAL, "BidinfluenceSDK initialization timed out"))
                );
            } else {
                BidinfluenceLevelPlayState.runOnMain(listener::onInitSuccess);
            }
        } catch (Throwable throwable) {
            BidinfluenceLevelPlayState.runOnMain(() ->
                    listener.onInitFailed(AdapterErrors.ADAPTER_ERROR_INTERNAL, throwable.getMessage()));
        }
    }

    @Nullable
    @Override
    public String getNetworkSDKVersion() {
        return SDK_VERSION;
    }

    @NotNull
    @Override
    public String getAdapterVersion() {
        return ADAPTER_VERSION;
    }
}
