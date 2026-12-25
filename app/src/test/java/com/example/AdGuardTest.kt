package com.example

import com.example.core.ads.AdConfig
import com.example.core.ads.AdGuard
import com.example.core.ads.AdPlacement
import com.example.data.model.AppScreen
import com.example.data.model.LaunchMatchConfig
import com.example.data.model.PlaySource
import com.example.data.model.ShopCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM unit tests verifying commercial AdMob safety guards:
 * - Zero reward on ad click / unverified callback.
 * - Single-use reward tokens block duplicate/replayed grants.
 * - One 2x reward claim per match ID.
 * - Daily rewarded cap and minimum reward cooldown.
 * - Strict blocking of ads during online play, spectator mode, and active aiming.
 * - Banners allowed strictly on Home & Shop menus only.
 * - Interstitial frequency cap (every N offline matches + cooldown).
 * - Test-mode lock (no live account or live ad unit IDs baked in).
 */
class AdGuardTest {

    @Test
    fun `config stays strictly locked to Google official test IDs`() {
        assertTrue(AdConfig.IS_TEST_MODE)
        assertFalse(AdConfig.IS_LIVE_ACCOUNT_LINKED)
        assertTrue(AdConfig.TEST_APP_ID.startsWith("ca-app-pub-3940256099942544~"))
        assertTrue(AdConfig.TEST_BANNER_ID.startsWith("ca-app-pub-3940256099942544/"))
        assertTrue(AdConfig.TEST_INTERSTITIAL_ID.startsWith("ca-app-pub-3940256099942544/"))
        assertTrue(AdConfig.TEST_REWARDED_ID.startsWith("ca-app-pub-3940256099942544/"))
    }

    @Test
    fun `reward ticket approves once and rejects duplicate replay`() {
        val guard = AdGuard()
        val now = 100_000L
        val ticket = guard.issueRewardTicket(AdPlacement.SHOP_REWARDED_GOLD, 1500L, nowMillis = now)
        assertNotNull(ticket)

        val first = guard.consumeRewardTicket(
            token = ticket!!.token,
            earnedCallbackVerified = true,
            rewardedTodayCount = 0,
            dailyCap = 12,
            nowMillis = now + 5_000L
        )
        assertTrue(first is AdGuard.ConsumeResult.Approved)
        assertEquals(1500L, (first as AdGuard.ConsumeResult.Approved).coins)

        val duplicate = guard.consumeRewardTicket(
            token = ticket.token,
            earnedCallbackVerified = true,
            rewardedTodayCount = 1,
            dailyCap = 12,
            nowMillis = now + 60_000L
        )
        assertTrue(duplicate is AdGuard.ConsumeResult.Rejected)
        assertEquals("DUPLICATE_TOKEN", (duplicate as AdGuard.ConsumeResult.Rejected).reason)
    }

    @Test
    fun `unverified click-only reward callback is strictly rejected`() {
        val guard = AdGuard()
        val now = 200_000L
        val ticket = guard.issueRewardTicket(AdPlacement.DAILY_REWARDED_GOLD, 1500L, nowMillis = now)!!

        val res = guard.consumeRewardTicket(
            token = ticket.token,
            earnedCallbackVerified = false,
            rewardedTodayCount = 0,
            dailyCap = 12,
            nowMillis = now + 1_000L
        )
        assertTrue(res is AdGuard.ConsumeResult.Rejected)
        assertEquals("REWARD_NOT_EARNED", (res as AdGuard.ConsumeResult.Rejected).reason)
    }

    @Test
    fun `expired reward ticket is rejected`() {
        val guard = AdGuard()
        val now = 300_000L
        val ticket = guard.issueRewardTicket(AdPlacement.SHOP_REWARDED_GOLD, 1500L, nowMillis = now)!!

        val res = guard.consumeRewardTicket(
            token = ticket.token,
            earnedCallbackVerified = true,
            rewardedTodayCount = 0,
            dailyCap = 12,
            nowMillis = now + AdConfig.REWARD_TOKEN_TTL_MS + 1L
        )
        assertTrue(res is AdGuard.ConsumeResult.Rejected)
        assertEquals("TOKEN_EXPIRED", (res as AdGuard.ConsumeResult.Rejected).reason)
    }

    @Test
    fun `match double-win bonus can only be claimed once per matchId`() {
        val guard = AdGuard()
        val now = 400_000L
        val t1 = guard.issueRewardTicket(AdPlacement.MATCH_DOUBLE_WIN, 2000L, matchId = "carrom_42", nowMillis = now)!!
        val approved = guard.consumeRewardTicket(t1.token, true, rewardedTodayCount = 0, dailyCap = 12, nowMillis = now + 1000L)
        assertTrue(approved is AdGuard.ConsumeResult.Approved)

        assertFalse(guard.canOfferRewarded(enabled = true, isOnlineOrSpectator = false, rewardedTodayCount = 1, dailyCap = 12, matchIdForDoubleWin = "carrom_42"))
        assertNull(guard.issueRewardTicket(AdPlacement.MATCH_DOUBLE_WIN, 2000L, matchId = "carrom_42", nowMillis = now + 60_000L))
    }

    @Test
    fun `daily cap and minimum interval block spam rewards`() {
        val guard = AdGuard()
        val now = 500_000L
        assertFalse(guard.canOfferRewarded(enabled = true, isOnlineOrSpectator = false, rewardedTodayCount = 12, dailyCap = 12))
        assertFalse(guard.canOfferRewarded(enabled = false, isOnlineOrSpectator = false, rewardedTodayCount = 0, dailyCap = 12))
        assertFalse(guard.canOfferRewarded(enabled = true, isOnlineOrSpectator = true, rewardedTodayCount = 0, dailyCap = 12))

        val t1 = guard.issueRewardTicket(AdPlacement.SHOP_REWARDED_GOLD, 1500L, nowMillis = now)!!
        assertTrue(guard.consumeRewardTicket(t1.token, true, 0, 12, now + 1000L) is AdGuard.ConsumeResult.Approved)

        val t2 = guard.issueRewardTicket(AdPlacement.SHOP_REWARDED_GOLD, 1500L, nowMillis = now + 2000L)!!
        val rateLimited = guard.consumeRewardTicket(t2.token, true, 1, 12, now + 3000L)
        assertTrue(rateLimited is AdGuard.ConsumeResult.Rejected)
        assertEquals("RATE_LIMITED", (rateLimited as AdGuard.ConsumeResult.Rejected).reason)
    }

    @Test
    fun `banners strictly allowed only on Home and Shop screens`() {
        val guard = AdGuard()
        assertTrue(guard.isScreenAllowedForBanner(AppScreen.Home))
        assertTrue(guard.isScreenAllowedForBanner(AppScreen.Shop(ShopCategory.CUES)))

        val cfg = LaunchMatchConfig(category = com.example.data.model.GameCategory.CARROM, source = PlaySource.OFFLINE_AI)
        assertFalse(guard.isScreenAllowedForBanner(AppScreen.CarromMatch(cfg)))
        assertFalse(guard.isScreenAllowedForBanner(AppScreen.BilliardsMatch(cfg)))
        assertFalse(guard.isScreenAllowedForBanner(AppScreen.Multiplayer))
        assertFalse(guard.isScreenAllowedForBanner(AppScreen.Tournaments()))
        assertFalse(guard.isScreenAllowedForBanner(AppScreen.Settings))
        assertFalse(guard.isScreenAllowedForBanner(AppScreen.OwnerAdDashboard))
    }

    @Test
    fun `interstitial strictly respects online block, aiming block, everyN, and cooldown`() {
        val guard = AdGuard()
        val now = 1_000_000L

        assertFalse(guard.isSourceAllowedForAds(PlaySource.ONLINE_ROOM, isSpectator = false))
        assertFalse(guard.isSourceAllowedForAds(PlaySource.SPECTATOR, isSpectator = true))
        assertFalse(guard.isSourceAllowedForAds(PlaySource.OFFLINE_AI, isSpectator = true))
        assertTrue(guard.isSourceAllowedForAds(PlaySource.OFFLINE_AI, isSpectator = false))
        assertTrue(guard.isSourceAllowedForAds(PlaySource.CAREER, isSpectator = false))

        assertFalse(guard.canShowInterstitial(true, true, false, 10, 3, 0L, 90, now))
        assertFalse(guard.canShowInterstitial(true, false, true, 10, 3, 0L, 90, now))
        assertFalse(guard.canShowInterstitial(false, false, false, 10, 3, 0L, 90, now))
        assertFalse(guard.canShowInterstitial(true, false, false, 2, 3, 0L, 90, now))
        assertTrue(guard.canShowInterstitial(true, false, false, 3, 3, 0L, 90, now))
        assertFalse(guard.canShowInterstitial(true, false, false, 3, 3, now - 45_000L, 90, now))
        assertTrue(guard.canShowInterstitial(true, false, false, 3, 3, now - 91_000L, 90, now))
    }
}
