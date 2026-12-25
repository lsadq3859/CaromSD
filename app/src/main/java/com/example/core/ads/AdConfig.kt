package com.example.core.ads

/**
 * Central Google AdMob configuration.
 * Strictly locked to Google's official TEST ad unit IDs during development.
 * Never switch to live IDs until your Google AdMob account & app are approved.
 */
object AdConfig {
    const val IS_TEST_MODE: Boolean = true
    const val IS_LIVE_ACCOUNT_LINKED: Boolean = false

    // Official Google AdMob TEST IDs
    const val TEST_APP_ID = "ca-app-pub-3940256099942544~3347511713"
    const val TEST_BANNER_ID = "ca-app-pub-3940256099942544/6300978111"
    const val TEST_INTERSTITIAL_ID = "ca-app-pub-3940256099942544/1033173712"
    const val TEST_REWARDED_ID = "ca-app-pub-3940256099942544/5224354917"

    // Economy & conservative frequency defaults
    const val REWARDED_FREE_COINS = 1_500L
    const val DEFAULT_INTERSTITIAL_EVERY_N_MATCHES = 3
    const val DEFAULT_INTERSTITIAL_COOLDOWN_SEC = 90
    const val DEFAULT_DAILY_REWARDED_CAP = 12
    const val MIN_REWARD_INTERVAL_MS = 10_000L
    const val REWARD_TOKEN_TTL_MS = 180_000L

    // Test-mode reference eCPM values in USD micros (1 USD = 1_000_000 micros)
    // Clearly labeled as TEST/SIMULATED ONLY in the Owner Dashboard — NEVER real income!
    const val EST_TEST_ECPM_BANNER_MICROS = 800L       // ~$0.80 / 1000 impressions
    const val EST_TEST_ECPM_INTERSTITIAL_MICROS = 4500L // ~$4.50 / 1000 impressions
    const val EST_TEST_ECPM_REWARDED_MICROS = 9500L     // ~$9.50 / 1000 impressions
}

enum class AdFormat(val labelAr: String, val labelEn: String) {
    BANNER("بانر", "Banner"),
    INTERSTITIAL("بيني", "Interstitial"),
    REWARDED("مكافأة", "Rewarded")
}

enum class AdPlacement(val key: String, val labelAr: String, val labelEn: String) {
    HOME_BANNER("home_banner", "بانر الرئيسية", "Home Banner"),
    SHOP_BANNER("shop_banner", "بانر المتجر", "Shop Banner"),
    DAILY_REWARDED_GOLD("daily_rewarded_gold", "ذهب مجاني (إعلان)", "Free Gold Rewarded"),
    SHOP_REWARDED_GOLD("shop_rewarded_gold", "مكافأة المتجر", "Shop Free Gold"),
    MATCH_DOUBLE_WIN("match_double_win", "مضاعفة جائزة الفوز", "Double Win Bonus"),
    POST_MATCH_INTERSTITIAL("post_match_interstitial", "بين المباريات (أوفلاين)", "Between Offline Matches")
}
