# Changelog

## 1.0.0

First Bidinfluence LevelPlay adapter release. Adapter **1.0.0** targets `com.bidinfluence:bidinfluence-sdk-full-video:1.0.0` and LevelPlay mediation SDK 9.2.0. The core SDK is not vendored in this repository.

- Rebrand packages, Maven coordinates, and public adapter classes to Bidinfluence.
- Depend on the published full-video artifact (`mavenLocal()` until 1.0.0 is on Maven Central).
- Forward LevelPlay `setConsent`, `setMetaData` (`do_not_sell`, `is_child_directed`), and `setAdapterDebug` into `SDKConfig` before `BidinfluenceSDK.initialize`.
- Map HTTP 204 / empty demand to `ADAPTER_ERROR_TYPE_NO_FILL`, expired creatives to `ADAPTER_ERROR_TYPE_AD_EXPIRED`, and SDK failures to `ADAPTER_ERROR_TYPE_INTERNAL`.
- `onAdRewarded` only from `onUserRewarded`. Close, skip, and completion do not reward.
- `destroyAd` releases banner WebViews through `BannerViewFactory.destroyBanner` and drops listener references.
- Consumer R8 rules keep only the four public adapter classes and their `NetworkSettings` constructors.
- Android TV uses SDK `FullscreenPolicy.AUTO`. Banner D-pad focus is applied by the adapter.
