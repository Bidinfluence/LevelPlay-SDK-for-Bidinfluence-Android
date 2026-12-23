# LevelPlay instantiates these classes by reflection. Keep only the public types and
# the NetworkSettings constructors. Do not add package-wide keep rules.
-keep class com.ironsource.adapters.custom.bidinfluence.BidinfluenceCustomAdapter {
    public <init>(com.ironsource.mediationsdk.model.NetworkSettings);
}
-keep class com.ironsource.adapters.custom.bidinfluence.BidinfluenceCustomBanner {
    public <init>(com.ironsource.mediationsdk.model.NetworkSettings);
}
-keep class com.ironsource.adapters.custom.bidinfluence.BidinfluenceCustomInterstitial {
    public <init>(com.ironsource.mediationsdk.model.NetworkSettings);
}
-keep class com.ironsource.adapters.custom.bidinfluence.BidinfluenceCustomRewardedVideo {
    public <init>(com.ironsource.mediationsdk.model.NetworkSettings);
}
