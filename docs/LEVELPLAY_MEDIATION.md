# LevelPlay (IronSource) mediation — native Android

## Mediation flow

```text
LevelPlay / IronSource
    ↓
Bidinfluence LevelPlay custom adapter (`com.ironsource.adapters.custom.bidinfluence.*`)
    ↓
Bidinfluence Android SDK full-video 1.0.0 (`:sdk` flavor `fullVideo`)
    ↓
Bidinfluence ad request / rendering
```

The adapter compiles against `com.bidinfluence:bidinfluence-sdk-full-video:1.0.0` (Media3 + IMA). Do not use `bidinfluence-sdk-lite-no-video` with this adapter: rewarded and interstitial video fail closed when video is absent. The core sources are not in this repository.

## Supported formats

| Format | Adapter class | SDK call |
|--------|---------------|----------|
| Banner | `BidinfluenceCustomBanner` | `getImageAdView` once, on load |
| Interstitial | `BidinfluenceCustomInterstitial` | `showInterstitialVideoAd` on show. `interstitial_format=image` uses `showImageAd` instead |
| Rewarded | `BidinfluenceCustomRewardedVideo` | `showRewardedVideoAd` on show. `onAdRewarded` only from `onUserRewarded` |

**Not supported:** Native LevelPlay custom adapter. Do not send a native placement through the banner class.

## Maven dependencies

Publishers should normally add only:

```kotlin
implementation("com.bidinfluence:levelplay-bidinfluence-adapter:1.0.0")
```

The adapter POM pulls `com.bidinfluence:bidinfluence-sdk-full-video` transitively. That artifact brings Media3 and IMA. The host app still needs the IronSource LevelPlay SDK (`com.unity3d.ads-mediation:mediation-sdk`) if the app does not already have it.

Do **not** use `@aar` on Maven coordinates unless you manually declare all transitive SDK dependencies.

Direct SDK only (no LevelPlay), video enabled:

```kotlin
implementation("com.bidinfluence:bidinfluence-sdk-full-video:1.0.0")
```

Call `SDKConfig.Builder.videoAdsEnabled(true)` before any video placement. The adapter sets this when it is the component that calls `BidinfluenceSDK.initialize`. If the host initializes first, the adapter does not overwrite that config.

## Dashboard — custom network classes

| Role | Class |
|------|-------|
| Base | `com.ironsource.adapters.custom.bidinfluence.BidinfluenceCustomAdapter` |
| Banner | `com.ironsource.adapters.custom.bidinfluence.BidinfluenceCustomBanner` |
| Interstitial | `com.ironsource.adapters.custom.bidinfluence.BidinfluenceCustomInterstitial` |
| Rewarded | `com.ironsource.adapters.custom.bidinfluence.BidinfluenceCustomRewardedVideo` |

**Instance parameter:** `placementId`

**Optional server parameters**

| Key | Applied |
|-----|---------|
| `interstitial_format` | `video` (default) or `image` |
| `openrtb_pod_metadata_enabled` | `SDKConfig.openRtbPodMetadataEnabled` when the adapter initializes the SDK |
| `video_pod_duration_validation_mode` | `LENIENT` or `STRICT` |
| `video_pod_skip_policy` | `SKIP_CURRENT_AND_CONTINUE` or `SKIP_ENTIRE_POD` |
| `video_pod_continue_on_slot_error` | boolean |
| `video_pod_show_counter` | boolean |
| `video_fullscreen_policy` | `auto` (SDK default), `fullscreen`, or `windowed`. Applied even if the host already initialized the SDK |
| `userId` / `gdpr` / `gdpr_consent` / `us_privacy` / `coppa` | `SDKConfig` when the adapter initializes the SDK |
| `request_authority`, `ssp_host`, `stats_authority` | Parsed and ignored. The SDK keeps its built-in SSP endpoints |

Pod metadata is response-side only (`slotinpod`, `poddur`, VAST `adm`). The adapter does not build or POST an OpenRTB 2.6 bid request.

Host apps can also set consent and user id before LevelPlay init:

```java
BidinfluenceCustomAdapter.setUserId("USER_ID");
BidinfluenceCustomAdapter.setConsent(1, gdprConsentString, usPrivacyString, false);
```

Those values are ignored once `BidinfluenceSDK.initialize` has completed.

## Load / show

SDK 1.0.0 has no creative cache. `getImageAdView` / `getVideoAdView` start a request and render immediately, so fullscreen formats must not call them on load.

| Format | Load | Show |
|--------|------|------|
| Banner | One `getImageAdView`. The returned `View` is `onAdLoadSuccess`. `onAdOpened` fires when that view is attached or when the SDK reports `onAdDisplayed`. `destroyAd` detaches the view and destroys child `WebView`s. | LevelPlay displays the view itself |
| Interstitial | Checks init and `placementId`, marks this adapter instance ready, `onAdLoadSuccess`. No SSP request. Ready state is per instance, not a process-wide set of placement ids. | One `showInterstitialVideoAd` (or `showImageAd` when `interstitial_format=image`) |
| Rewarded | Same ready check, no SSP request. | One `showRewardedVideoAd` |

LevelPlay can therefore select this network before a real fill exists. A no-fill or playback error is reported from **show** (`onAdShowFailed`), not from a second auction. Until the SDK grows a preload API, do not add a fetch on load for fullscreen.

Rewarded contract (SDK, not the adapter):

- `onUserRewarded` only after the full linear creative or the full pod completes without a skip
- skip, early close, and errors do not reward
- interstitial video never rewards
- `onVideoAdCompleted` is mapped to LevelPlay `onAdEnded` and is not a reward

## Init

`BidinfluenceSDK.isInitialized()` becomes true only after async device-info collection. The adapter waits up to 15s. It does not call `initialize` again if the host already did.

When the adapter does initialize, the config is `videoAdsEnabled(true)` and `defaultAdPosition=FULL_SCREEN`, plus any pod / consent keys above. It also sets `BidinfluenceSDK.setVideoFullscreenPolicy(AUTO)` unless `video_fullscreen_policy` is present. The adapter initializes the SDK with the LevelPlay `Activity` so fullscreen dialogs bind to the foreground screen.

## Android TV

Same contract as the full-video SDK. Detection is `VideoUiDefaults.isTelevision` (Leanback, television UI mode, Fire TV, Amazon AFT*). The adapter does not implement a second player.

| | Phone | Android TV (`AUTO`) |
|--|--|--|
| Interstitial video | `showInterstitialVideoAd`. Skip after the SDK schedule (absent `skipoffset` → 15s). No reward | Same APIs. Dialog is fullscreen. Skip / Close are D-pad focusable only when armed. Back skips only after Skip is armed |
| Rewarded | `showRewardedVideoAd`. No Skip. `onAdRewarded` only from `onUserRewarded` | Same. Back opens the SDK confirm (*leave = no reward*). Leave does not reward |
| Banner | `getImageAdView`, mobile slot from LevelPlay size | Same creative size (no stretch). Root view joins the D-pad focus chain with a focus ring |

`video_fullscreen_policy=windowed` forces a window even on TV (QA). `fullscreen` forces fullscreen on phone and TV. Omit the key for `AUTO`.

Library manifests do not declare Leanback or extra permissions. TV fullscreen is decided at runtime by `VideoUiDefaults.isTelevision` inside the core SDK. A library must not add `LEANBACK_LAUNCHER`.

## Clean release archive

```bash
git archive --format=zip --output ../LevelPlay-SDK-for-Bidinfluence-Android-release.zip HEAD
unzip -l ../LevelPlay-SDK-for-Bidinfluence-Android-release.zip | grep -E '(^|/)(\.git|\.gradle|build/|local\.properties|keys/|__MACOSX|\.DS_Store|/\._)' && exit 1 || true
```
