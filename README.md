# LevelPlay adapter for Bidinfluence Android

Unity LevelPlay (IronSource) custom-network adapter. The core SDK is **not** in this repository. Consume `com.bidinfluence:bidinfluence-sdk-full-video` from https://github.com/Bidinfluence/bidinfluence-sdk-android.

**Repository:** https://github.com/Bidinfluence/LevelPlay-SDK-for-Bidinfluence-Android

## Compatibility

| Adapter | Core SDK | LevelPlay SDK | minSdk | compileSdk | Java |
|---------|----------|---------------|--------|------------|------|
| 1.0.0 | `com.bidinfluence:bidinfluence-sdk-full-video:1.0.0` | `com.unity3d.ads-mediation:mediation-sdk:9.2.0` | 24 | 36 | 11 |

`1.0.0` is not on Maven Central yet. This project resolves it from `mavenLocal()` first. Publish the core SDK locally before building:

```bash
# https://github.com/Bidinfluence/bidinfluence-sdk-android tag v1.0.0
git clone --depth 1 --branch v1.0.0 https://github.com/Bidinfluence/bidinfluence-sdk-android.git
cd bidinfluence-sdk-android
cp gradle.properties.example gradle.properties
./gradlew :sdk:publishToMavenLocal
```

Do not copy that checkout into this repo.

## Requirements

- **Android** minSdk 24, compileSdk 36, Java 11 (same as `bidinfluence-sdk-android` 1.0.0)
- **LevelPlay** mediation SDK 9.2.0
- Host apps that depend on the full-video artifact must enable core library desugaring (required by IMA 3.37)
- Permissions come from the core SDK: `INTERNET`, `ACCESS_NETWORK_STATE`
- Dashboard instance parameter: **`placementId`**

---

## Add the adapter

```kotlin
dependencies {
    implementation("com.bidinfluence:levelplay-bidinfluence-adapter:1.0.0")
}
```

The adapter POM pulls `com.bidinfluence:bidinfluence-sdk-full-video:1.0.0` (Media3 + IMA). Direct SDK only, without LevelPlay:

```kotlin
dependencies {
    implementation("com.bidinfluence:bidinfluence-sdk-full-video:1.0.0")
}
```

For video, call `SDKConfig.Builder.videoAdsEnabled(true)`. The adapter sets that when it performs `BidinfluenceSDK.initialize`. Do **not** use `@aar` unless you also declare every transitive SDK dependency.

See **`docs/LEVELPLAY_MEDIATION.md`**, **`CHANGELOG.md`**, and **`RELEASE_STATUS.md`**.

---

## Initialize and consent

```java
import com.bidinfluence.sdk.BidinfluenceSDK;
import com.bidinfluence.sdk.config.SDKConfig;

SDKConfig config = new SDKConfig.Builder(this)
        .enableLogging(true)
        .enableDebugMode(false)
        .videoAdsEnabled(true) // required for VAST; false with lite-no-video
        .userId("YOUR_USER_ID") // optional — sent as user_id for postback
        .build();

BidinfluenceSDK.initialize(this, config);
```

Before loading ads, request consent and show the form if required:

```java
import com.bidinfluence.sdk.interfaces.ConsentCallback;

BidinfluenceSDK.requestConsentInfoUpdate(new ConsentCallback() {
    @Override
    public void onConsentInfoUpdated() {
        if (BidinfluenceSDK.isConsentRequired()) {
            BidinfluenceSDK.showConsentForm(this);
        } else {
            showAds();
        }
    }
    @Override
    public void onConsentGranted() { showAds(); }
    @Override
    public void onConsentDenied() { showAlternativeContent(); }
});
```

---

## Show ads

```java
import com.bidinfluence.sdk.interfaces.AdCallback;

AdCallback callback = new AdCallback() {
    @Override public void onAdLoaded(String placementId) {}
    @Override public void onAdFailed(String placementId, int errorCode, String errorMessage) {}
};

// Image
BidinfluenceSDK.showImageAd("20212", callback);
View imageView = BidinfluenceSDK.getImageAdView("20212", callback);

// Interstitial video (skip allowed, never rewards). showVideoAd is the same path.
BidinfluenceSDK.showInterstitialVideoAd("20213", callback);

// Rewarded video. Grant the reward only in onUserRewarded.
BidinfluenceSDK.showRewardedVideoAd("20213", callback);

// Native
BidinfluenceSDK.showNativeAd("20214", callback);
View nativeView = BidinfluenceSDK.getNativeAdView("20214", callback);
```

Initialize with an `Activity` when possible. SDK 1.0.0 binds fullscreen dialogs to the context passed to `initialize`.

Custom native rendering uses `onAdRenderOverride` (below). The published SDK 1.0.0 API uses `get*AdView` / `show*` rather than a separate `loadNativeAd`.

Display mode (full-screen, header, footer, sidebar) is driven by the server `position`; you can override with `BidinfluenceSDK.setAdPosition(AdPosition.HEADER)` (etc.).

---

## Override rendering

Implement `onAdRenderOverride(AdRenderContext)` in your `AdCallback` and return `true` to handle rendering yourself (e.g. custom native card or WebView for ADM):

```kotlin
override fun onAdRenderOverride(context: AdRenderContext): Boolean {
    if (context.nativeAd != null) {
        renderMyNative(context.nativeAd)
        return true
    }
    if (!context.adm.isNullOrEmpty()) {
        myWebView.loadData(context.adm, "text/html", "utf-8")
        return true
    }
    return false
}
```

Use `NativeAdBinder.bindToView(...)` / `NativeAdBinder.createBannerView(...)` for native ads; `BannerViewFactory.createBanner(context, adm)` for HTML/ADM banners.

---

## Ad position values

- `0` Unknown · `1` Above the fold · `2` Depends on screen size · `3` Below the fold  
- `4` Header · `5` Footer · `6` Sidebar · `7` Full screen

`BidinfluenceSDK.getEffectiveAdPosition()`, `getCurrentAdPosition()`, `getResponseAdPosition()`.

---

## Local build

`com.bidinfluence:bidinfluence-sdk-full-video:1.0.0` must already be in `mavenLocal()`.

```bash
./gradlew :levelplay-adapter:testDebugUnitTest :levelplay-adapter:lintDebug :r8-consumer:assembleRelease --no-daemon
```

Requires **JDK 17+** and **Android SDK** (`ANDROID_HOME`).

Versions live in **`gradle/libs.versions.toml`**. Repositories are declared once in `settings.gradle.kts` (`mavenLocal()`, `google()`, `mavenCentral()`, JitPack).

---

## Platform

- **minSdk** 24 · **compileSdk** 36 · **Java** 11

**Permissions** in `AndroidManifest.xml`:

```xml
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
```

---

## License

MIT. See `LICENSE`.

**Version:** adapter **1.0.0** · core `bidinfluence-sdk-full-video` **1.0.0** · LevelPlay `mediation-sdk` **9.2.0**. See `CHANGELOG.md`.
