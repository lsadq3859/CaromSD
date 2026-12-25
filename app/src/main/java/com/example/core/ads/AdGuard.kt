package com.example.core.ads

import com.example.data.model.AppScreen
import com.example.data.model.PlaySource
import java.util.UUID

/**
 * Pure Kotlin anti-duplication, anti-tamper, and frequency-capping guard for ads.
 * Enforces:
 * - Single-use reward tokens (cannot replay or duplicate callbacks).
 * - Zero rewards granted on ad click (only earned reward callback consumes token).
 * - One double-win claim per completed match ID.
 * - Strict daily cap and minimum interval between rewarded grants.
 * - Strict block of ads during gameplay, aiming, online multiplayer, and spectator mode.
 */
class AdGuard {

    data class RewardTicket(
        val token: String,
        val placement: AdPlacement,
        val coinsAmount: Long,
        val matchId: String?,
        val issuedAtMillis: Long
    )

    sealed class ConsumeResult {
        data class Approved(val coins: Long, val placement: AdPlacement, val matchId: String?) : ConsumeResult()
        data class Rejected(val reason: String) : ConsumeResult()
    }

    private val activeTickets = LinkedHashMap<String, RewardTicket>()
    private val consumedTokens = LinkedHashSet<String>()
    private val doubledMatchIds = LinkedHashSet<String>()
    private var lastRewardGrantMillis: Long = 0L

    fun isScreenAllowedForBanner(screen: AppScreen): Boolean = when (screen) {
        is AppScreen.Home,
        is AppScreen.Shop -> true
        else -> false
    }

    fun isSourceAllowedForAds(source: PlaySource, isSpectator: Boolean): Boolean {
        if (isSpectator) return false
        return source != PlaySource.ONLINE_ROOM && source != PlaySource.SPECTATOR
    }

    fun canShowInterstitial(
        enabled: Boolean,
        isOnlineOrSpectator: Boolean,
        isMatchActiveOrAiming: Boolean,
        offlineMatchesSinceLastAd: Int,
        everyNMatches: Int,
        lastInterstitialMillis: Long,
        cooldownSeconds: Int,
        nowMillis: Long
    ): Boolean {
        if (!enabled) return false
        if (isOnlineOrSpectator || isMatchActiveOrAiming) return false
        val safeN = everyNMatches.coerceIn(1, 10)
        if (offlineMatchesSinceLastAd < safeN) return false
        val elapsedMs = nowMillis - lastInterstitialMillis
        if (lastInterstitialMillis > 0L && elapsedMs < cooldownSeconds.coerceIn(30, 600) * 1000L) {
            return false
        }
        return true
    }

    fun canOfferRewarded(
        enabled: Boolean,
        isOnlineOrSpectator: Boolean,
        rewardedTodayCount: Int,
        dailyCap: Int,
        matchIdForDoubleWin: String? = null
    ): Boolean {
        if (!enabled || isOnlineOrSpectator) return false
        if (rewardedTodayCount >= dailyCap.coerceIn(1, 50)) return false
        if (matchIdForDoubleWin != null && doubledMatchIds.contains(matchIdForDoubleWin)) return false
        return true
    }

    @Synchronized
    fun issueRewardTicket(
        placement: AdPlacement,
        coinsAmount: Long,
        matchId: String? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): RewardTicket? {
        if (coinsAmount <= 0L || coinsAmount > 25_000L) return null
        if (matchId != null && doubledMatchIds.contains(matchId)) return null
        pruneExpired(nowMillis)
        val token = UUID.randomUUID().toString()
        val ticket = RewardTicket(
            token = token,
            placement = placement,
            coinsAmount = coinsAmount,
            matchId = matchId,
            issuedAtMillis = nowMillis
        )
        activeTickets[token] = ticket
        return ticket
    }

    /**
     * Atomically verifies and consumes a single-use RewardTicket ONLY when Google Mobile Ads
     * invokes `OnUserEarnedRewardListener`. Duplicate calls, expired tokens, clicks without
     * earned reward, or rate-limit violations are cleanly rejected.
     */
    @Synchronized
    fun consumeRewardTicket(
        token: String,
        earnedCallbackVerified: Boolean,
        rewardedTodayCount: Int,
        dailyCap: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): ConsumeResult {
        if (!earnedCallbackVerified) {
            return ConsumeResult.Rejected("REWARD_NOT_EARNED")
        }
        if (consumedTokens.contains(token)) {
            return ConsumeResult.Rejected("DUPLICATE_TOKEN")
        }
        val ticket = activeTickets.remove(token) ?: return ConsumeResult.Rejected("INVALID_OR_EXPIRED_TOKEN")
        if (nowMillis - ticket.issuedAtMillis > AdConfig.REWARD_TOKEN_TTL_MS) {
            return ConsumeResult.Rejected("TOKEN_EXPIRED")
        }
        if (rewardedTodayCount >= dailyCap.coerceIn(1, 50)) {
            return ConsumeResult.Rejected("DAILY_CAP_REACHED")
        }
        if (lastRewardGrantMillis > 0L && nowMillis - lastRewardGrantMillis < AdConfig.MIN_REWARD_INTERVAL_MS) {
            return ConsumeResult.Rejected("RATE_LIMITED")
        }
        if (ticket.matchId != null && doubledMatchIds.contains(ticket.matchId)) {
            return ConsumeResult.Rejected("MATCH_ALREADY_DOUBLED")
        }
        consumedTokens.add(token)
        lastRewardGrantMillis = nowMillis
        ticket.matchId?.let { doubledMatchIds.add(it) }
        return ConsumeResult.Approved(
            coins = ticket.coinsAmount,
            placement = ticket.placement,
            matchId = ticket.matchId
        )
    }

    @Synchronized
    fun discardTicket(token: String) {
        activeTickets.remove(token)
    }

    private fun pruneExpired(nowMillis: Long) {
        val it = activeTickets.entries.iterator()
        while (it.hasNext()) {
            val entry = it.next()
            if (nowMillis - entry.value.issuedAtMillis > AdConfig.REWARD_TOKEN_TTL_MS) {
                it.remove()
            }
        }
        if (consumedTokens.size > 500) {
            consumedTokens.clear()
        }
    }
}
