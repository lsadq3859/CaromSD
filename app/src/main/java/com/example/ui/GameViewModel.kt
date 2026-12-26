package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.ads.AdConfig
import com.example.core.ads.AdFormat
import com.example.core.ads.AdGuard
import com.example.core.ads.AdManager
import com.example.core.ads.AdPlacement
import com.example.core.audio.SoundManager
import com.example.data.catalog.ExpansionCatalog
import com.example.data.catalog.GameCatalog
import com.example.data.local.AcademyProgressEntity
import com.example.data.local.AdEventEntity
import com.example.data.local.AdPolicyEntity
import com.example.data.local.AnalyticsEventEntity
import com.example.data.local.BlockedPlayerEntity
import com.example.data.local.CareerStarEntity
import com.example.data.local.GameDatabase
import com.example.data.local.LocalFriendEntity
import com.example.data.local.MatchHistoryEntity
import com.example.data.local.MissionProgressEntity
import com.example.data.local.OwnedItemEntity
import com.example.data.local.PlayerEntity
import com.example.data.local.SavedHighlightEntity
import com.example.data.local.WorldTourProgressEntity
import com.example.data.model.AppLanguage
import com.example.data.model.AppScreen
import com.example.data.model.CareerStage
import com.example.data.model.GameCategory
import com.example.data.model.GraphicsQuality
import com.example.data.model.LaunchMatchConfig
import com.example.data.model.PlaySource
import com.example.data.model.ShopCategory
import com.example.data.model.ShopItem
import com.example.data.model.TournamentDef
import com.example.data.remote.CloudClub
import com.example.data.remote.CloudLeaderboardEntry
import com.example.data.remote.CloudLiveConfig
import com.example.data.remote.CloudMatchRoom
import com.example.data.remote.CloudPlayerGift
import com.example.data.remote.FirestoreRepository
import com.example.data.remote.LanDiscoveredRoom
import com.example.data.remote.LanSessionState
import com.example.data.remote.LocalLanMultiplayerManager
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import kotlin.math.min

data class AppUiState(
    val player: PlayerEntity = PlayerEntity(),
    val ownedItems: Map<String, Int> = mapOf(
        "cue_classic" to 1,
        "striker_classic" to 1,
        "table_classic" to 1,
        "balls_pro" to 1
    ),
    val careerStars: Map<String, Int> = emptyMap(),
    val matchHistory: List<MatchHistoryEntity> = emptyList(),
    val missions: Map<String, MissionProgressEntity> = emptyMap(),
    val friends: List<LocalFriendEntity> = emptyList(),
    val isSignedIn: Boolean = false,
    val signedInUid: String? = null,
    val cloudEmail: String? = null,
    val cloudMessage: String? = null,
    val toastMessage: String? = null,
    val leaderboard: List<CloudLeaderboardEntry> = emptyList(),
    val waitingRooms: List<CloudMatchRoom> = emptyList(),
    val spectatableRooms: List<CloudMatchRoom> = emptyList(),
    val activeRoom: CloudMatchRoom? = null,
    val clubs: List<CloudClub> = emptyList(),
    val liveConfig: CloudLiveConfig? = null,
    val worldTourProgress: Map<String, WorldTourProgressEntity> = emptyMap(),
    val academyProgress: Map<String, AcademyProgressEntity> = emptyMap(),
    val blockedPlayers: List<BlockedPlayerEntity> = emptyList(),
    val highlights: List<SavedHighlightEntity> = emptyList(),
    val analyticsEvents: List<AnalyticsEventEntity> = emptyList(),
    val gifts: List<CloudPlayerGift> = emptyList(),
    val adPolicy: AdPolicyEntity = AdPolicyEntity(),
    val adEvents: List<AdEventEntity> = emptyList()
) {
    val language: AppLanguage get() = if (player.languageCode == "en") AppLanguage.ENGLISH else AppLanguage.ARABIC
    val graphics: GraphicsQuality get() = GraphicsQuality.entries.firstOrNull { it.level == player.graphicsLevel } ?: GraphicsQuality.ULTRA
    val canClaimDaily: Boolean get() {
        val today = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis())
        return player.lastDailyClaimDay < today
    }
    val canClaimFreeChest: Boolean get() {
        val cooldown = 4 * 60 * 60 * 1000L
        return System.currentTimeMillis() - player.lastChestClaimMillis >= cooldown
    }
    val equippedCue: ShopItem get() = GameCatalog.findItem(player.equippedCueId) ?: GameCatalog.cues.first()
    val equippedStriker: ShopItem get() = GameCatalog.findItem(player.equippedStrikerId) ?: GameCatalog.strikers.first()
    val equippedTable: ShopItem get() = GameCatalog.findItem(player.equippedTableId) ?: GameCatalog.tables.first()
    val equippedTrail: ShopItem get() = GameCatalog.findItem(player.equippedTrailId) ?: GameCatalog.accessories.first { it.id == "trail_gold" }
    val equippedCueLevel: Int get() = ownedItems[player.equippedCueId] ?: 1
    val equippedStrikerLevel: Int get() = ownedItems[player.equippedStrikerId] ?: 1
}

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = GameDatabase.getInstance(application).gameDao()
    val sound = SoundManager(application)
    val adManager = AdManager(application)
    val adGuard = AdGuard()
    private val firebaseReady: Boolean = FirebaseApp.getApps(application).isNotEmpty()
    private val firebaseAuth: FirebaseAuth? = if (firebaseReady) Firebase.auth else null
    val firestoreRepo: FirestoreRepository? = if (firebaseReady) FirestoreRepository(application) else null
    val lanManager = LocalLanMultiplayerManager()
    val lanState: StateFlow<LanSessionState> = lanManager.state
    private var lastLanDisconnectId = 0L

    private val _screenStack = MutableStateFlow<List<AppScreen>>(listOf(AppScreen.Home))
    val currentScreen: StateFlow<AppScreen> = MutableStateFlow<AppScreen>(AppScreen.Home).also { flow ->
        viewModelScope.launch {
            _screenStack.collect { stack -> flow.value = stack.lastOrNull() ?: AppScreen.Home }
        }
    }

    private val _toast = MutableStateFlow<String?>(null)
    private val _cloudMessage = MutableStateFlow<String?>(null)
    private val _authUid = MutableStateFlow(firebaseAuth?.currentUser?.uid)
    private val _authEmail = MutableStateFlow(firebaseAuth?.currentUser?.email)
    private val _leaderboard = MutableStateFlow<List<CloudLeaderboardEntry>>(emptyList())
    private val _waitingRooms = MutableStateFlow<List<CloudMatchRoom>>(emptyList())
    private val _spectatableRooms = MutableStateFlow<List<CloudMatchRoom>>(emptyList())
    private val _activeRoom = MutableStateFlow<CloudMatchRoom?>(null)
    private val _clubs = MutableStateFlow<List<CloudClub>>(emptyList())
    private val _liveConfig = MutableStateFlow<CloudLiveConfig?>(null)
    private val _gifts = MutableStateFlow<List<CloudPlayerGift>>(emptyList())

    private var leaderboardJob: Job? = null
    private var roomsJob: Job? = null
    private var spectateJob: Job? = null
    private var clubsJob: Job? = null
    private var liveConfigJob: Job? = null
    private var giftsJob: Job? = null
    private var activeRoomJob: Job? = null

    private val authListener = FirebaseAuth.AuthStateListener { auth ->
        val user = auth.currentUser
        _authUid.value = user?.uid
        _authEmail.value = user?.email
        if (user != null) {
            attachCloudObservers()
        } else {
            detachCloudObservers()
        }
    }

    private val expansionFlow = combine(
        dao.observeWorldTourProgress(),
        dao.observeAcademyProgress(),
        dao.observeBlockedPlayers(),
        dao.observeHighlights(),
        dao.observeAnalytics()
    ) { wt, ac, bl, hl, an ->
        ExpansionBundle(wt, ac, bl, hl, an)
    }

    private data class CloudExtraBundle(
        val spectatableRooms: List<CloudMatchRoom>,
        val clubs: List<CloudClub>,
        val liveConfig: CloudLiveConfig?,
        val gifts: List<CloudPlayerGift>,
        val adPolicy: AdPolicyEntity,
        val adEvents: List<AdEventEntity>
    )

    private val cloudExtraFlow = combine(
        combine(_spectatableRooms, _clubs, _liveConfig, _gifts) { sr, cl, lc, gf ->
            listOf(sr, cl, lc, gf)
        },
        dao.observeAdPolicy(),
        dao.observeAdEvents()
    ) { _, policy, adEvents ->
        CloudExtraBundle(
            spectatableRooms = _spectatableRooms.value,
            clubs = _clubs.value,
            liveConfig = _liveConfig.value,
            gifts = _gifts.value,
            adPolicy = policy ?: AdPolicyEntity(),
            adEvents = adEvents
        )
    }

    val uiState: StateFlow<AppUiState> = combine(
        combine(
            dao.observePlayer(),
            dao.observeOwnedItems(),
            dao.observeCareerStars(),
            dao.observeMatchHistory(),
            dao.observeMissions()
        ) { player, owned, stars, history, missions ->
            LocalBundle(player ?: PlayerEntity(), owned, stars, history, missions)
        },
        dao.observeFriends(),
        _authUid,
        _authEmail,
        combine(
            combine(_toast, _cloudMessage, _leaderboard, _waitingRooms, _activeRoom) { t, cm, lb, wr, ar ->
                CloudBundle(t, cm, lb, wr, ar)
            },
            expansionFlow,
            cloudExtraFlow
        ) { cb, exp, extra -> Triple(cb, exp, extra) }
    ) { local, friends, uid, email, combo ->
        val (cloud, exp, extra) = combo
        val p = local.player
        sound.sfxEnabled = p.sfxEnabled
        sound.sfxVolume = p.sfxVolume
        sound.vibrationEnabled = p.vibrationEnabled
        sound.updateMusicState(p.musicEnabled, p.musicVolume)
        sound.updateAmbientSalonState(p.ambientEnabled, p.ambientVolume)
        adManager.nonPersonalizedAds = extra.adPolicy.nonPersonalizedAds

        AppUiState(
            player = p,
            ownedItems = local.owned.associate { it.itemId to it.upgradeLevel },
            careerStars = local.stars.associate { it.key to it.stars },
            matchHistory = local.history,
            missions = local.missions.associateBy { it.missionId },
            friends = friends,
            isSignedIn = !uid.isNullOrBlank(),
            signedInUid = uid,
            cloudEmail = email,
            cloudMessage = cloud.cloudMessage,
            toastMessage = cloud.toast,
            leaderboard = cloud.leaderboard,
            waitingRooms = cloud.waitingRooms,
            spectatableRooms = extra.spectatableRooms,
            activeRoom = cloud.activeRoom,
            clubs = extra.clubs,
            liveConfig = extra.liveConfig,
            worldTourProgress = exp.worldTour.associateBy { it.cityId },
            academyProgress = exp.academy.associateBy { it.lessonId },
            blockedPlayers = exp.blocked,
            highlights = exp.highlights,
            analyticsEvents = exp.analytics,
            gifts = extra.gifts,
            adPolicy = extra.adPolicy,
            adEvents = extra.adEvents
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppUiState())

    private data class LocalBundle(
        val player: PlayerEntity,
        val owned: List<OwnedItemEntity>,
        val stars: List<CareerStarEntity>,
        val history: List<MatchHistoryEntity>,
        val missions: List<MissionProgressEntity>
    )

    private data class ExpansionBundle(
        val worldTour: List<WorldTourProgressEntity>,
        val academy: List<AcademyProgressEntity>,
        val blocked: List<BlockedPlayerEntity>,
        val highlights: List<SavedHighlightEntity>,
        val analytics: List<AnalyticsEventEntity>
    )

    private data class CloudBundle(
        val toast: String?,
        val cloudMessage: String?,
        val leaderboard: List<CloudLeaderboardEntry>,
        val waitingRooms: List<CloudMatchRoom>,
        val activeRoom: CloudMatchRoom?
    )

    init {
        viewModelScope.launch { seedIfNeeded() }
        firebaseAuth?.addAuthStateListener(authListener)
        viewModelScope.launch {
            lanManager.state.collect { lan ->
                val lanRoom = lan.activeRoom
                if (lanRoom != null) {
                    _activeRoom.value = lanRoom
                } else if (LocalLanMultiplayerManager.isLanRoomId(_activeRoom.value?.id)) {
                    _activeRoom.value = null
                }
                if (lan.disconnectedEventId > lastLanDisconnectId) {
                    lastLanDisconnectId = lan.disconnectedEventId
                    val isAr = uiState.value.player.languageCode == "ar"
                    showToast(if (isAr) "انقطع الاتصال بصديقك" else "Friend disconnected")
                }
            }
        }
    }

    private suspend fun seedIfNeeded() {
        val existing = dao.getPlayer()
        if (existing == null) {
            dao.savePlayer(PlayerEntity())
            dao.upsertOwnedItem(OwnedItemEntity("cue_classic", 1))
            dao.upsertOwnedItem(OwnedItemEntity("striker_classic", 1))
            dao.upsertOwnedItem(OwnedItemEntity("table_classic", 1))
            dao.upsertOwnedItem(OwnedItemEntity("balls_pro", 1))
            dao.upsertOwnedItem(OwnedItemEntity("trail_gold", 1))
            // Seed friendly default sparring contacts locally for offline challenge access
            val defaultFriends = listOf(
                LocalFriendEntity("f_ahmed", "Ahmed_Pro", "EG", 38, "GOLD", "ONLINE"),
                LocalFriendEntity("f_sara", "SaraCue", "SA", 40, "PLATINUM", "ONLINE"),
                LocalFriendEntity("f_omar", "OmarStriker", "AE", 51, "DIAMOND", "IN_GAME"),
                LocalFriendEntity("f_layla", "LaylaPool", "JO", 32, "SILVER", "OFFLINE")
            )
            defaultFriends.forEach { dao.upsertFriend(it) }
        }
    }

    // Navigation
    fun navigateTo(screen: AppScreen) {
        sound.playButtonClick()
        when (screen) {
            is AppScreen.CarromMatch -> if (!screen.config.isSpectator) recordMatchStarted(GameCategory.CARROM)
            is AppScreen.BilliardsMatch -> if (!screen.config.isSpectator) recordMatchStarted(GameCategory.BILLIARDS)
            else -> Unit
        }
        _screenStack.value = _screenStack.value + screen
    }

    fun replaceTop(screen: AppScreen) {
        sound.playButtonClick()
        val list = _screenStack.value
        _screenStack.value = if (list.size <= 1) listOf(screen) else list.dropLast(1) + screen
    }

    fun navigateBack() {
        sound.playButtonClick()
        val list = _screenStack.value
        if (list.size > 1) {
            _screenStack.value = list.dropLast(1)
        }
    }

    fun navigateHome() {
        sound.playButtonClick()
        _screenStack.value = listOf(AppScreen.Home)
    }

    fun showToast(message: String) {
        _toast.value = message
    }

    fun clearToast() {
        _toast.value = null
    }

    // Settings
    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            val p = dao.getPlayer() ?: PlayerEntity()
            dao.savePlayer(p.copy(languageCode = language.code))
        }
    }

    fun updateAudioSettings(
        musicEnabled: Boolean? = null,
        musicVolume: Float? = null,
        sfxEnabled: Boolean? = null,
        sfxVolume: Float? = null,
        vibrationEnabled: Boolean? = null,
        ambientEnabled: Boolean? = null,
        ambientVolume: Float? = null
    ) {
        viewModelScope.launch {
            val p = dao.getPlayer() ?: PlayerEntity()
            dao.savePlayer(
                p.copy(
                    musicEnabled = musicEnabled ?: p.musicEnabled,
                    musicVolume = musicVolume ?: p.musicVolume,
                    sfxEnabled = sfxEnabled ?: p.sfxEnabled,
                    sfxVolume = sfxVolume ?: p.sfxVolume,
                    vibrationEnabled = vibrationEnabled ?: p.vibrationEnabled,
                    ambientEnabled = ambientEnabled ?: p.ambientEnabled,
                    ambientVolume = ambientVolume ?: p.ambientVolume
                )
            )
        }
    }

    fun updateCameraSettings(sensitivity: Float) {
        viewModelScope.launch {
            val p = dao.getPlayer() ?: PlayerEntity()
            dao.savePlayer(p.copy(cameraSensitivity = sensitivity.coerceIn(0.4f, 2.0f)))
        }
    }

    fun updateGameplaySettings(graphics: GraphicsQuality? = null, aimGuide: Boolean? = null) {
        viewModelScope.launch {
            val p = dao.getPlayer() ?: PlayerEntity()
            dao.savePlayer(
                p.copy(
                    graphicsLevel = graphics?.level ?: p.graphicsLevel,
                    aimGuideEnabled = aimGuide ?: p.aimGuideEnabled
                )
            )
        }
    }

    fun updateProfile(username: String, countryCode: String) {
        val clean = username.trim().take(24)
        if (clean.length < 2) return
        viewModelScope.launch {
            val p = dao.getPlayer() ?: PlayerEntity()
            val updated = p.copy(username = clean, countryCode = countryCode.take(4))
            dao.savePlayer(updated)
            if (!firebaseAuth?.currentUser?.uid.isNullOrBlank()) {
                firestoreRepo?.syncPlayerToCloud(updated)
            }
            showToast(if (updated.languageCode == "ar") "تم حفظ الملف الشخصي" else "Profile saved")
        }
    }

    // Shop: Buy / Equip / Upgrade
    fun buyItem(item: ShopItem) {
        viewModelScope.launch {
            val p = dao.getPlayer() ?: return@launch
            if (uiState.value.ownedItems.containsKey(item.id)) {
                equipItem(item)
                return@launch
            }
            if (p.coins < item.coinPrice || p.gems < item.gemPrice) {
                showToast(if (p.languageCode == "ar") "الرصيد غير كافٍ" else "Not enough coins/gems")
                return@launch
            }
            val updated = p.copy(
                coins = p.coins - item.coinPrice,
                gems = p.gems - item.gemPrice
            )
            dao.savePlayer(updated)
            dao.upsertOwnedItem(OwnedItemEntity(item.id, 1))
            equipItemInternal(updated, item)
            sound.playRewardClaim()
            showToast(if (p.languageCode == "ar") "تم شراء ${item.nameAr}!" else "Purchased ${item.nameEn}!")
        }
    }

    fun equipItem(item: ShopItem) {
        viewModelScope.launch {
            val p = dao.getPlayer() ?: return@launch
            equipItemInternal(p, item)
            sound.playButtonClick()
        }
    }

    private suspend fun equipItemInternal(player: PlayerEntity, item: ShopItem) {
        val updated = when (item.subType) {
            "CUE" -> player.copy(equippedCueId = item.id)
            "STRIKER" -> player.copy(equippedStrikerId = item.id)
            "TABLE" -> player.copy(equippedTableId = item.id)
            "BALL_SET" -> player.copy(equippedBallSetId = item.id)
            "TRAIL" -> player.copy(equippedTrailId = item.id)
            "FRAME" -> player.copy(frameId = item.id)
            "VICTORY_FX" -> player.copy(equippedVictoryFxId = item.id)
            else -> player
        }
        dao.savePlayer(updated)
    }

    fun upgradeItem(item: ShopItem) {
        viewModelScope.launch {
            val p = dao.getPlayer() ?: return@launch
            val currentLvl = uiState.value.ownedItems[item.id] ?: return@launch
            if (currentLvl >= 5) {
                showToast(if (p.languageCode == "ar") "وصلت للحد الأقصى!" else "Already MAX level!")
                return@launch
            }
            val upgradeCost = 3500L * currentLvl * currentLvl
            if (p.coins < upgradeCost) {
                showToast(if (p.languageCode == "ar") "تحتاج $upgradeCost عملة ذهبية" else "Need $upgradeCost coins")
                return@launch
            }
            dao.savePlayer(p.copy(coins = p.coins - upgradeCost))
            dao.upsertOwnedItem(OwnedItemEntity(item.id, currentLvl + 1))
            incrementMission("mw_upgrade", 1)
            sound.playRewardClaim()
            showToast(if (p.languageCode == "ar") "تم التطوير إلى Lv.${currentLvl + 1}!" else "Upgraded to Lv.${currentLvl + 1}!")
        }
    }

    // Rewards, Missions & Chests
    fun claimDailyReward() {
        viewModelScope.launch {
            val p = dao.getPlayer() ?: return@launch
            val today = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis())
            if (p.lastDailyClaimDay >= today) {
                showToast(if (p.languageCode == "ar") "تم استلام مكافأة اليوم بالفعل" else "Today's reward already claimed")
                return@launch
            }
            val streakIdx = p.dailyStreakDay % GameCatalog.dailyStreakRewards.size
            val (coinsReward, gemsReward) = GameCatalog.dailyStreakRewards[streakIdx]
            val updated = p.copy(
                coins = p.coins + coinsReward,
                gems = p.gems + gemsReward,
                dailyStreakDay = (streakIdx + 1) % GameCatalog.dailyStreakRewards.size,
                lastDailyClaimDay = today
            )
            dao.savePlayer(updated)
            sound.playRewardClaim()
            showToast(
                if (p.languageCode == "ar") "+$coinsReward عملة و +$gemsReward جوهرة!"
                else "+$coinsReward Coins & +$gemsReward Gems!"
            )
        }
    }

    fun openChest(chestType: String) {
        viewModelScope.launch {
            val p = dao.getPlayer() ?: return@launch
            val (coinCost, gemCost, coinReward, gemReward) = when (chestType) {
                "FREE" -> {
                    val cooldown = 4 * 60 * 60 * 1000L
                    if (System.currentTimeMillis() - p.lastChestClaimMillis < cooldown) {
                        showToast(if (p.languageCode == "ar") "الصندوق المجاني قيد التجهيز" else "Free chest recharging")
                        return@launch
                    }
                    Quad(0L, 0L, 3_000L, 15L)
                }
                "GOLD" -> Quad(15_000L, 0L, 22_000L, 45L)
                else -> Quad(0L, 80L, 65_000L, 25L)
            }
            if (p.coins < coinCost || p.gems < gemCost) {
                showToast(if (p.languageCode == "ar") "رصيد غير كافٍ" else "Insufficient balance")
                return@launch
            }
            dao.savePlayer(
                p.copy(
                    coins = p.coins - coinCost + coinReward,
                    gems = p.gems - gemCost + gemReward,
                    lastChestClaimMillis = if (chestType == "FREE") System.currentTimeMillis() else p.lastChestClaimMillis
                )
            )
            sound.playRewardClaim()
            showToast(
                if (p.languageCode == "ar") "مبروك! +$coinReward عملة و +$gemReward جوهرة"
                else "Opened! +$coinReward Coins & +$gemReward Gems"
            )
        }
    }

    private data class Quad(val a: Long, val b: Long, val c: Long, val d: Long)

    fun claimMission(missionId: String) {
        viewModelScope.launch {
            val def = GameCatalog.missions.firstOrNull { it.id == missionId } ?: return@launch
            val prog = uiState.value.missions[missionId] ?: return@launch
            if (prog.claimed || prog.progress < def.target) return@launch
            val p = dao.getPlayer() ?: return@launch
            dao.upsertMission(prog.copy(claimed = true))
            dao.savePlayer(p.copy(coins = p.coins + def.rewardCoins, gems = p.gems + def.rewardGems))
            sound.playRewardClaim()
            showToast(
                if (p.languageCode == "ar") "+${def.rewardCoins} عملة و +${def.rewardGems} جوهرة"
                else "+${def.rewardCoins} Coins & +${def.rewardGems} Gems"
            )
        }
    }

    private suspend fun incrementMission(missionId: String, amount: Int) {
        val def = GameCatalog.missions.firstOrNull { it.id == missionId } ?: return
        val current = uiState.value.missions[missionId] ?: MissionProgressEntity(missionId, 0, false)
        if (current.claimed) return
        dao.upsertMission(current.copy(progress = min(def.target, current.progress + amount)))
    }

    // Match Result Accounting
    fun recordMatchResult(
        config: LaunchMatchConfig,
        won: Boolean,
        playerScore: Int,
        opponentScore: Int,
        pocketedCount: Int,
        queenPocketed: Boolean = false
    ) {
        viewModelScope.launch {
            val p = dao.getPlayer() ?: return@launch
            val coinReward = when {
                won && config.careerStage != null -> config.careerStage.rewardCoins
                won && config.tournament != null && config.tournamentRound >= config.tournament.rounds -> config.tournament.prizeCoins
                won -> (config.stakeCoins * config.difficulty.coinMultiplier).toLong()
                else -> -min(p.coins, config.stakeCoins / 2)
            }
            val gemReward = when {
                won && config.careerStage != null -> config.careerStage.rewardGems
                won && config.tournament != null && config.tournamentRound >= config.tournament.rounds -> config.tournament.prizeGems
                else -> 0L
            }
            val xpGain = if (won) (config.careerStage?.rewardXp ?: 280) else 80
            var newXp = p.xp + xpGain
            var newLevel = p.level
            while (newXp >= 5000) {
                newXp -= 5000
                newLevel++
            }
            val ratingDelta = if (won) (24 + config.difficulty.ordinal * 8) else -(12)
            val isCarrom = config.category == GameCategory.CARROM
            val champGain = if (won) {
                when (config.source) {
                    PlaySource.WORLD_TOUR -> 60
                    PlaySource.TOURNAMENT -> 45
                    PlaySource.ONLINE_ROOM -> 50
                    PlaySource.ACADEMY -> 35
                    else -> 20
                }
            } else 5
            val seasonGain = if (won) 180 else 65

            val updated = p.copy(
                coins = (p.coins + coinReward).coerceAtLeast(0L),
                gems = p.gems + gemReward,
                xp = newXp,
                level = newLevel,
                wins = if (won) p.wins + 1 else p.wins,
                losses = if (!won) p.losses + 1 else p.losses,
                rating = (p.rating + ratingDelta).coerceAtLeast(0),
                carromRating = if (isCarrom) (p.carromRating + ratingDelta).coerceAtLeast(400) else p.carromRating,
                billiardsRating = if (!isCarrom) (p.billiardsRating + ratingDelta).coerceAtLeast(400) else p.billiardsRating,
                carromWins = if (won && isCarrom) p.carromWins + 1 else p.carromWins,
                carromLosses = if (!won && isCarrom) p.carromLosses + 1 else p.carromLosses,
                poolWins = if (won && !isCarrom) p.poolWins + 1 else p.poolWins,
                poolLosses = if (!won && !isCarrom) p.poolLosses + 1 else p.poolLosses,
                championPoints = p.championPoints + champGain,
                seasonXp = p.seasonXp + seasonGain,
                totalMatchesCompleted = p.totalMatchesCompleted + 1,
                queenPockets = if (queenPocketed) p.queenPockets + 1 else p.queenPockets,
                eightBallWins = if (won && !isCarrom) p.eightBallWins + 1 else p.eightBallWins,
                tournamentsWon = if (won && config.tournament != null && config.tournamentRound >= config.tournament.rounds) p.tournamentsWon + 1 else p.tournamentsWon,
                carromHighestStage = if (won && config.careerStage?.category == GameCategory.CARROM) {
                    maxOf(p.carromHighestStage, (config.careerStage.stageNumber + 1).coerceAtMost(100))
                } else p.carromHighestStage,
                poolHighestStage = if (won && config.careerStage?.category == GameCategory.BILLIARDS) {
                    maxOf(p.poolHighestStage, (config.careerStage.stageNumber + 1).coerceAtMost(100))
                } else p.poolHighestStage
            )
            dao.savePlayer(updated)

            // Record World Tour city progress
            config.worldTourCityId?.let { cityId ->
                if (won) {
                    val prev = uiState.value.worldTourProgress[cityId] ?: WorldTourProgressEntity(cityId)
                    dao.upsertWorldTourProgress(
                        prev.copy(
                            carromWon = prev.carromWon || isCarrom,
                            poolWon = prev.poolWon || !isCarrom
                        )
                    )
                }
            }

            // Record Champions Academy lesson completion
            config.academyLessonId?.let { lessonId ->
                val prev = uiState.value.academyProgress[lessonId]
                val done = won || (config.source == PlaySource.ACADEMY && pocketedCount >= 2)
                if (done) {
                    val isNew = prev?.completed != true
                    dao.upsertAcademyProgress(
                        AcademyProgressEntity(
                            lessonId = lessonId,
                            completed = true,
                            bestScore = maxOf(prev?.bestScore ?: 0, playerScore)
                        )
                    )
                    if (isNew) {
                        ExpansionCatalog.academyLessons.firstOrNull { it.id == lessonId }?.let { lesson ->
                            dao.savePlayer(
                                updated.copy(
                                    coins = updated.coins + lesson.rewardCoins,
                                    gems = updated.gems + lesson.rewardGems
                                )
                            )
                        }
                    }
                }
            }

            if (won && config.careerStage != null) {
                val stars = when {
                    playerScore >= config.careerStage.targetScore || pocketedCount >= 6 -> 3
                    pocketedCount >= 3 -> 2
                    else -> 1
                }
                val key = "${config.careerStage.category.name}_${config.careerStage.stageNumber}"
                val prev = uiState.value.careerStars[key] ?: 0
                if (stars > prev) dao.upsertCareerStar(CareerStarEntity(key, stars))
            }

            val modeLabel = if (isCarrom) config.carromMode.ruleKey else config.poolMode.ruleKey
            dao.insertMatchHistory(
                MatchHistoryEntity(
                    gameMode = modeLabel,
                    opponentName = config.opponentName,
                    won = won,
                    playerScore = playerScore,
                    opponentScore = opponentScore,
                    coinsDelta = coinReward
                )
            )
            dao.insertAnalytics(
                AnalyticsEventEntity(
                    eventName = if (won) "match_won" else "match_lost",
                    category = modeLabel,
                    value = playerScore.toLong()
                )
            )
            incrementMission("m_play_3", 1)
            incrementMission("m_pocket_10", pocketedCount.coerceAtLeast(1))
            if (won) {
                incrementMission("m_win_1", 1)
                incrementMission("mw_win_10", 1)
                sound.playVictoryFanfare()
            } else {
                sound.playDefeatTone()
            }

            if (!firebaseAuth?.currentUser?.uid.isNullOrBlank()) {
                firestoreRepo?.syncPlayerToCloud(updated)
            }
        }
    }

    // Friends
    fun addLocalFriend(name: String, countryCode: String) {
        val clean = name.trim().take(24)
        if (clean.length < 2) return
        viewModelScope.launch {
            dao.upsertFriend(
                LocalFriendEntity(
                    friendId = "f_${System.currentTimeMillis()}",
                    username = clean,
                    countryCode = countryCode,
                    level = (10..55).random(),
                    rankTier = listOf("SILVER", "GOLD", "PLATINUM", "DIAMOND").random(),
                    status = "ONLINE"
                )
            )
            sound.playRewardClaim()
        }
    }

    fun removeLocalFriend(friendId: String) {
        viewModelScope.launch { dao.deleteFriend(friendId) }
    }

    // Bonus coins top-up info (never fake purchase — opens Shop/Daily Rewards)
    fun enterTournament(tournament: TournamentDef): Boolean {
        val p = uiState.value.player
        if (p.coins < tournament.entryFee) {
            showToast(if (p.languageCode == "ar") "الرصيد غير كافٍ لدخول البطولة" else "Insufficient coins for entry fee")
            return false
        }
        viewModelScope.launch {
            val latest = dao.getPlayer() ?: return@launch
            dao.savePlayer(latest.copy(coins = (latest.coins - tournament.entryFee).coerceAtLeast(0L)))
        }
        return true
    }

    fun syncCloudNow() {
        viewModelScope.launch {
            val p = dao.getPlayer() ?: return@launch
            val repo = firestoreRepo
            if (repo == null || firebaseAuth?.currentUser?.uid.isNullOrBlank()) {
                _cloudMessage.value = if (p.languageCode == "ar") "سجّل الدخول بـ Google لمزامنة السحابة" else "Sign in with Google to sync cloud"
                return@launch
            }
            _cloudMessage.value = if (p.languageCode == "ar") "جاري المزامنة..." else "Syncing..."
            val res = repo.syncPlayerToCloud(p)
            _cloudMessage.value = if (res.isSuccess) {
                if (p.languageCode == "ar") "تم حفظ التقدم على السحابة بنجاح" else "Cloud progress synced!"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Sync failed"
            }
        }
    }

    // Online Rooms (only when signed in!)
    fun createOnlineRoom(gameModeKey: String, isPrivate: Boolean, onCreated: (String, String) -> Unit) {
        viewModelScope.launch {
            val p = dao.getPlayer() ?: return@launch
            val repo = firestoreRepo ?: run {
                showToast(if (p.languageCode == "ar") "الأونلاين غير مهيأ في هذه النسخة التجريبية" else "Online not configured in this build")
                return@launch
            }
            val res = repo.createRoom(gameModeKey, isPrivate, p.username, p.level)
            res.onSuccess { (roomId, code) ->
                observeActiveRoom(roomId)
                onCreated(roomId, code)
                showToast(if (p.languageCode == "ar") "تم إنشاء الغرفة: $code" else "Room created: $code")
            }.onFailure { e ->
                showToast(e.localizedMessage ?: "Failed to create room")
            }
        }
    }

    fun joinOnlineRoom(roomCode: String, onJoined: (CloudMatchRoom) -> Unit) {
        viewModelScope.launch {
            val p = dao.getPlayer() ?: return@launch
            val repo = firestoreRepo ?: run {
                showToast(if (p.languageCode == "ar") "الأونلاين غير مهيأ في هذه النسخة التجريبية" else "Online not configured in this build")
                return@launch
            }
            val res = repo.joinRoomByCode(roomCode, p.username, p.level)
            res.onSuccess { room ->
                observeActiveRoom(room.id)
                onJoined(room)
            }.onFailure { e ->
                showToast(e.localizedMessage ?: "Room not found")
            }
        }
    }

    private fun attachCloudObservers() {
        val repo = firestoreRepo ?: return
        leaderboardJob?.cancel()
        leaderboardJob = viewModelScope.launch {
            repo.observeLeaderboard()
                .catch { e -> if (e is CancellationException) throw e }
                .collect { _leaderboard.value = it }
        }
        roomsJob?.cancel()
        roomsJob = viewModelScope.launch {
            repo.observeWaitingRooms()
                .catch { e -> if (e is CancellationException) throw e }
                .collect { _waitingRooms.value = it }
        }
        spectateJob?.cancel()
        spectateJob = viewModelScope.launch {
            repo.observeSpectatableRooms()
                .catch { e -> if (e is CancellationException) throw e }
                .collect { _spectatableRooms.value = it }
        }
        clubsJob?.cancel()
        clubsJob = viewModelScope.launch {
            repo.observeClubs()
                .catch { e -> if (e is CancellationException) throw e }
                .collect { _clubs.value = it }
        }
        liveConfigJob?.cancel()
        liveConfigJob = viewModelScope.launch {
            repo.observeLiveConfig()
                .catch { e -> if (e is CancellationException) throw e }
                .collect { _liveConfig.value = it }
        }
        giftsJob?.cancel()
        giftsJob = viewModelScope.launch {
            repo.observeGifts()
                .catch { e -> if (e is CancellationException) throw e }
                .collect { _gifts.value = it }
        }
    }

    fun claimPlayerGift(gift: CloudPlayerGift) {
        if (gift.claimed || gift.id.isBlank()) return
        viewModelScope.launch {
            val p = dao.getPlayer() ?: return@launch
            val repo = firestoreRepo ?: return@launch
            val res = repo.claimGift(gift.id)
            res.onSuccess {
                val safeCoins = gift.rewardCoins.coerceIn(0L, 1_000_000L)
                val safeGems = gift.rewardGems.coerceIn(0L, 50_000L)
                val updated = p.copy(coins = p.coins + safeCoins, gems = p.gems + safeGems)
                dao.savePlayer(updated)
                sound.playRewardClaim()
                showToast(
                    if (p.languageCode == "ar") "تم استلام الهدية: +$safeCoins عملة و +$safeGems جوهرة!"
                    else "Claimed gift: +$safeCoins Coins & +$safeGems Gems!"
                )
            }.onFailure { e ->
                showToast(e.localizedMessage ?: "Gift claim failed")
            }
        }
    }

    private fun detachCloudObservers() {
        leaderboardJob?.cancel()
        roomsJob?.cancel()
        spectateJob?.cancel()
        clubsJob?.cancel()
        liveConfigJob?.cancel()
        giftsJob?.cancel()
        activeRoomJob?.cancel()
        _leaderboard.value = emptyList()
        _waitingRooms.value = emptyList()
        _spectatableRooms.value = emptyList()
        _clubs.value = emptyList()
        _liveConfig.value = null
        _gifts.value = emptyList()
        _activeRoom.value = null
    }

    private fun observeActiveRoom(roomId: String) {
        val repo = firestoreRepo ?: return
        activeRoomJob?.cancel()
        activeRoomJob = viewModelScope.launch {
            repo.observeRoom(roomId)
                .catch { e -> if (e is CancellationException) throw e }
                .collect { _activeRoom.value = it }
        }
    }

    fun spectateRoom(room: CloudMatchRoom, onReady: (LaunchMatchConfig) -> Unit) {
        observeActiveRoom(room.id)
        val isCarrom = room.gameMode.startsWith("CARROM")
        val cfg = LaunchMatchConfig(
            category = if (isCarrom) GameCategory.CARROM else GameCategory.BILLIARDS,
            source = PlaySource.SPECTATOR,
            roomId = room.id,
            roomCode = room.roomCode,
            opponentName = "${room.hostName} vs ${room.guestName ?: "Guest"}",
            opponentLevel = room.hostLevel.toInt(),
            fairPlayNormalized = true,
            isSpectator = true
        )
        onReady(cfg)
    }

    fun startLanDiscovery() {
        lanManager.startDiscovery()
    }

    fun stopLanDiscovery() {
        lanManager.stopDiscovery()
    }

    fun hostLanRoom(gameModeKey: String) {
        val p = uiState.value.player
        lanManager.hostRoom(gameModeKey, p.username, p.level)
    }

    fun joinLanDiscovered(room: LanDiscoveredRoom) {
        val p = uiState.value.player
        lanManager.joinRoom(room.hostIp, room.roomCode, p.username, p.level, room.port)
    }

    fun joinLanManual(hostIp: String, roomCode: String) {
        val p = uiState.value.player
        lanManager.joinRoom(hostIp, roomCode, p.username, p.level)
    }

    fun cancelLanSession() {
        lanManager.stopSessionKeepDiscovery()
    }

    fun submitOnlineShot(roomId: String, shotPayload: String, winnerUid: String? = null) {
        if (LocalLanMultiplayerManager.isLanRoomId(roomId)) {
            lanManager.sendShot(shotPayload, winnerUid)
            return
        }
        viewModelScope.launch {
            val room = _activeRoom.value ?: return@launch
            val repo = firestoreRepo ?: return@launch
            val uid = firebaseAuth?.currentUser?.uid ?: return@launch
            val nextTurn = room.memberUids.firstOrNull { it != uid } ?: uid
            repo.submitOnlineShot(
                roomId = roomId,
                nextTurnUid = nextTurn,
                nextShotSeq = room.shotSeq + 1L,
                shotPayload = shotPayload,
                boardSnapshot = null,
                winnerUid = winnerUid
            )
        }
    }

    fun clearActiveRoom() {
        if (LocalLanMultiplayerManager.isLanRoomId(_activeRoom.value?.id)) {
            lanManager.stopSessionKeepDiscovery()
        }
        activeRoomJob?.cancel()
        _activeRoom.value = null
    }

    // World Tour City Crown Reward
    fun claimWorldTourCityReward(cityId: String) {
        viewModelScope.launch {
            val city = ExpansionCatalog.worldTourCities.firstOrNull { it.id == cityId } ?: return@launch
            val prog = uiState.value.worldTourProgress[cityId] ?: return@launch
            if (prog.rewardClaimed || !prog.carromWon || !prog.poolWon) return@launch
            val p = dao.getPlayer() ?: return@launch
            dao.savePlayer(
                p.copy(
                    coins = p.coins + city.rewardCoins,
                    gems = p.gems + city.rewardGems,
                    championPoints = p.championPoints + city.championPointsReward
                )
            )
            dao.upsertWorldTourProgress(prog.copy(rewardClaimed = true))
            sound.playRewardClaim()
            showToast(if (p.languageCode == "ar") "تم استلام تاج ${city.nameAr}!" else "Claimed ${city.nameEn} Crown!")
        }
    }

    // Global Clubs
    fun createClub(name: String, tag: String, emblem: String, desc: String) {
        viewModelScope.launch {
            val p = dao.getPlayer() ?: return@launch
            val repo = firestoreRepo
            if (repo == null || firebaseAuth?.currentUser?.uid.isNullOrBlank()) {
                showToast(if (p.languageCode == "ar") "سجّل الدخول بـ Google لإنشاء نادي عالمي" else "Sign in with Google to create a global club")
                return@launch
            }
            val res = repo.createClub(name, tag, emblem, p.countryCode, desc, p.username, p.level)
            res.onSuccess { club ->
                dao.savePlayer(p.copy(activeClubId = club.id, activeClubName = club.name))
                sound.playRewardClaim()
                showToast(if (p.languageCode == "ar") "تم إنشاء نادي ${club.name}!" else "Club ${club.name} created!")
            }.onFailure { e ->
                showToast(e.localizedMessage ?: "Club creation failed")
            }
        }
    }

    fun joinClub(club: CloudClub) {
        viewModelScope.launch {
            val p = dao.getPlayer() ?: return@launch
            val repo = firestoreRepo ?: return@launch
            val res = repo.joinClub(club.id, p.username, p.level)
            res.onSuccess {
                dao.savePlayer(p.copy(activeClubId = club.id, activeClubName = club.name))
                sound.playRewardClaim()
                showToast(if (p.languageCode == "ar") "انضممت إلى ${club.name}!" else "Joined ${club.name}!")
            }.onFailure { e ->
                showToast(e.localizedMessage ?: "Could not join club")
            }
        }
    }

    fun leaveClub() {
        viewModelScope.launch {
            val p = dao.getPlayer() ?: return@launch
            dao.savePlayer(p.copy(activeClubId = null, activeClubName = null))
            showToast(if (p.languageCode == "ar") "تم مغادرة النادي" else "Left club")
        }
    }

    // Season Pass Free Track
    fun claimSeasonFreeTier(tier: Int) {
        viewModelScope.launch {
            val p = dao.getPlayer() ?: return@launch
            val def = ExpansionCatalog.seasonPassTiers.firstOrNull { it.tier == tier } ?: return@launch
            if (p.seasonXp < def.requiredXp || p.seasonClaimedFreeTier >= tier) return@launch
            dao.savePlayer(
                p.copy(
                    coins = p.coins + def.freeCoins,
                    gems = p.gems + def.freeGems,
                    seasonClaimedFreeTier = tier
                )
            )
            sound.playRewardClaim()
            showToast(
                if (p.languageCode == "ar") "تم استلام مكافأة المستوى $tier!" else "Claimed Tier $tier reward!"
            )
        }
    }

    // Replay Highlights
    fun saveHighlight(gameMode: String, title: String, summary: String) {
        viewModelScope.launch {
            dao.insertHighlight(SavedHighlightEntity(gameMode = gameMode, title = title, summary = summary))
            val lang = dao.getPlayer()?.languageCode ?: "ar"
            showToast(if (lang == "ar") "تم حفظ اللقطة المميزة!" else "Highlight saved!")
        }
    }

    // Safety: Block & Report
    fun blockPlayer(playerName: String) {
        val key = playerName.trim().lowercase().take(32)
        if (key.isEmpty()) return
        viewModelScope.launch {
            dao.upsertBlockedPlayer(BlockedPlayerEntity(key, playerName.trim().take(24)))
            val lang = dao.getPlayer()?.languageCode ?: "ar"
            showToast(if (lang == "ar") "تم حظر $playerName" else "Blocked $playerName")
        }
    }

    fun unblockPlayer(playerKey: String) {
        viewModelScope.launch { dao.unblockPlayer(playerKey) }
    }

    fun submitReportOrSupport(targetName: String, reason: String, details: String) {
        viewModelScope.launch {
            val p = dao.getPlayer() ?: return@launch
            val repo = firestoreRepo
            if (repo == null || firebaseAuth?.currentUser?.uid.isNullOrBlank()) {
                showToast(if (p.languageCode == "ar") "تم حفظ البلاغ محلياً — سجّل الدخول لإرساله للدعم" else "Sign in with Google to send report to Support")
                return@launch
            }
            val res = repo.submitSafetyReport(targetName, reason, details)
            res.onSuccess {
                showToast(if (p.languageCode == "ar") "تم إرسال البلاغ بنجاح" else "Report sent to moderation")
            }.onFailure { e ->
                showToast(e.localizedMessage ?: "Failed to submit report")
            }
        }
    }

    // Accessibility
    fun updateAccessibilitySettings(leftHanded: Boolean? = null, reducedMotion: Boolean? = null) {
        viewModelScope.launch {
            val p = dao.getPlayer() ?: return@launch
            dao.savePlayer(
                p.copy(
                    leftHandedMode = leftHanded ?: p.leftHandedMode,
                    reducedMotion = reducedMotion ?: p.reducedMotion
                )
            )
        }
    }

    fun recordMatchStarted(category: GameCategory) {
        viewModelScope.launch {
            val p = dao.getPlayer() ?: return@launch
            dao.savePlayer(p.copy(totalMatchesStarted = p.totalMatchesStarted + 1))
            dao.insertAnalytics(AnalyticsEventEntity(eventName = "match_started", category = category.name))
        }
    }

    // Full Account & Data Deletion (Play Policy Compliant)
    fun deleteAccountAndData(onDone: () -> Unit) {
        viewModelScope.launch {
            if (!firebaseAuth?.currentUser?.uid.isNullOrBlank()) {
                firestoreRepo?.deleteMyCloudAccountData()
            }
            dao.clearCareerStars()
            dao.clearMatchHistory()
            dao.clearMissions()
            dao.clearAcademyProgress()
            dao.clearWorldTourProgress()
            dao.clearHighlights()
            dao.clearBlockedPlayers()
            dao.clearAnalytics()
            val lang = dao.getPlayer()?.languageCode ?: "ar"
            dao.savePlayer(PlayerEntity(languageCode = lang))
            onDone()
            showToast(if (lang == "ar") "تم حذف الحساب والبيانات بنجاح" else "Account & data deleted")
        }
    }

    fun resetProgress() {
        viewModelScope.launch {
            val lang = dao.getPlayer()?.languageCode ?: "ar"
            dao.clearCareerStars()
            dao.clearMatchHistory()
            dao.clearMissions()
            dao.clearAcademyProgress()
            dao.clearWorldTourProgress()
            dao.clearHighlights()
            dao.savePlayer(PlayerEntity(languageCode = lang))
            showToast(if (lang == "ar") "تم إعادة تعيين البيانات المحلية" else "Local progress reset")
        }
    }

    // ---- AdMob Monetization, Safe Reward Guard & Owner Controls ----
    fun updateAdPolicy(policy: AdPolicyEntity) {
        viewModelScope.launch {
            dao.saveAdPolicy(policy)
            adManager.nonPersonalizedAds = policy.nonPersonalizedAds
        }
    }

    fun acceptPrivacyConsent(nonPersonalizedAds: Boolean) {
        viewModelScope.launch {
            val current = dao.getAdPolicy() ?: AdPolicyEntity()
            val updated = current.copy(
                nonPersonalizedAds = nonPersonalizedAds,
                privacyConsentAccepted = true
            )
            dao.saveAdPolicy(updated)
            adManager.nonPersonalizedAds = nonPersonalizedAds
        }
    }

    fun logAdEvent(format: AdFormat, placement: AdPlacement, eventType: String, rewardCoins: Long = 0L) {
        viewModelScope.launch {
            val country = dao.getPlayer()?.countryCode ?: "EG"
            val estMicros = if (eventType == "IMPRESSION") {
                when (format) {
                    AdFormat.BANNER -> AdConfig.EST_TEST_ECPM_BANNER_MICROS / 1000L
                    AdFormat.INTERSTITIAL -> AdConfig.EST_TEST_ECPM_INTERSTITIAL_MICROS / 1000L
                    AdFormat.REWARDED -> AdConfig.EST_TEST_ECPM_REWARDED_MICROS / 1000L
                }
            } else 0L
            dao.insertAdEvent(
                AdEventEntity(
                    format = format.name,
                    placement = placement.key,
                    eventType = eventType,
                    countryCode = country,
                    estimatedTestMicros = estMicros,
                    rewardCoinsGranted = rewardCoins,
                    isTestMode = AdConfig.IS_TEST_MODE
                )
            )
        }
    }

    fun clearAdMetrics() {
        viewModelScope.launch {
            dao.clearAdEvents()
            val lang = dao.getPlayer()?.languageCode ?: "ar"
            showToast(if (lang == "ar") "تم تصفير سجل الإعلانات الاختباري" else "Test ad metrics cleared")
        }
    }

    fun watchRewardedForGold(
        activity: android.app.Activity,
        placement: AdPlacement,
        coinsAmount: Long = AdConfig.REWARDED_FREE_COINS,
        matchIdForDoubleWin: String? = null,
        onCompleted: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            val p = dao.getPlayer() ?: return@launch
            val rawPolicy = dao.getAdPolicy() ?: AdPolicyEntity()
            val today = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis())
            val policy = if (rawPolicy.rewardedLastDay != today) {
                rawPolicy.copy(rewardedTodayCount = 0, rewardedLastDay = today).also { dao.saveAdPolicy(it) }
            } else rawPolicy

            if (!adGuard.canOfferRewarded(
                    enabled = policy.rewardedEnabled,
                    isOnlineOrSpectator = false,
                    rewardedTodayCount = policy.rewardedTodayCount,
                    dailyCap = policy.dailyRewardedCap,
                    matchIdForDoubleWin = matchIdForDoubleWin
                )
            ) {
                logAdEvent(AdFormat.REWARDED, placement, "BLOCKED")
                showToast(
                    if (p.languageCode == "ar") "الإعلانات غير متاحة أو وصلت للحد اليومي"
                    else "Rewarded ad unavailable or daily cap reached"
                )
                onCompleted(false)
                return@launch
            }

            val ticket = adGuard.issueRewardTicket(placement, coinsAmount, matchIdForDoubleWin)
            if (ticket == null) {
                logAdEvent(AdFormat.REWARDED, placement, "BLOCKED")
                onCompleted(false)
                return@launch
            }

            val shown = adManager.showRewarded(
                activity = activity,
                onImpression = { logAdEvent(AdFormat.REWARDED, placement, "IMPRESSION") },
                onClick = { logAdEvent(AdFormat.REWARDED, placement, "CLICK") }, // NEVER grants coins!
                onUserEarnedReward = {
                    viewModelScope.launch {
                        val latestPolicy = dao.getAdPolicy() ?: policy
                        val verdict = adGuard.consumeRewardTicket(
                            token = ticket.token,
                            earnedCallbackVerified = true,
                            rewardedTodayCount = latestPolicy.rewardedTodayCount,
                            dailyCap = latestPolicy.dailyRewardedCap
                        )
                        when (verdict) {
                            is AdGuard.ConsumeResult.Approved -> {
                                val latestPlayer = dao.getPlayer() ?: p
                                dao.savePlayer(latestPlayer.copy(coins = latestPlayer.coins + verdict.coins))
                                dao.saveAdPolicy(
                                    latestPolicy.copy(
                                        rewardedTodayCount = latestPolicy.rewardedTodayCount + 1,
                                        rewardedLastDay = today
                                    )
                                )
                                logAdEvent(AdFormat.REWARDED, placement, "REWARDED_COMPLETE", verdict.coins)
                                sound.playRewardClaim()
                                showToast(
                                    if (latestPlayer.languageCode == "ar") "+${verdict.coins} عملة ذهبية!"
                                    else "+${verdict.coins} Gold Coins!"
                                )
                                onCompleted(true)
                            }
                            is AdGuard.ConsumeResult.Rejected -> {
                                logAdEvent(AdFormat.REWARDED, placement, "BLOCKED")
                                onCompleted(false)
                            }
                        }
                    }
                },
                onDismiss = { earned ->
                    if (!earned) {
                        adGuard.discardTicket(ticket.token)
                        onCompleted(false)
                    }
                }
            )
            if (!shown) {
                adGuard.discardTicket(ticket.token)
                showToast(
                    if (p.languageCode == "ar") "جاري تجهيز إعلان الاختبار، حاول بعد لحظات"
                    else "Loading test ad, please try again shortly"
                )
                onCompleted(false)
            }
        }
    }

    fun onOfflineMatchEndedRecordAndMaybeShowInterstitial(
        activity: android.app.Activity?,
        source: PlaySource,
        isSpectator: Boolean,
        onContinue: () -> Unit
    ) {
        if (!adGuard.isSourceAllowedForAds(source, isSpectator) || activity == null) {
            onContinue()
            return
        }
        viewModelScope.launch {
            val policy = dao.getAdPolicy() ?: AdPolicyEntity()
            val nextCount = policy.offlineMatchesSinceAd + 1
            val now = System.currentTimeMillis()
            val shouldShow = adGuard.canShowInterstitial(
                enabled = policy.interstitialEnabled,
                isOnlineOrSpectator = false,
                isMatchActiveOrAiming = false,
                offlineMatchesSinceLastAd = nextCount,
                everyNMatches = policy.interstitialEveryNMatches,
                lastInterstitialMillis = policy.lastInterstitialMillis,
                cooldownSeconds = policy.interstitialCooldownSec,
                nowMillis = now
            )
            if (!shouldShow) {
                dao.saveAdPolicy(policy.copy(offlineMatchesSinceAd = nextCount))
                onContinue()
                return@launch
            }
            val shown = adManager.showInterstitial(
                activity = activity,
                onImpression = { logAdEvent(AdFormat.INTERSTITIAL, AdPlacement.POST_MATCH_INTERSTITIAL, "IMPRESSION") },
                onClick = { logAdEvent(AdFormat.INTERSTITIAL, AdPlacement.POST_MATCH_INTERSTITIAL, "CLICK") },
                onDismiss = onContinue
            )
            if (shown) {
                dao.saveAdPolicy(policy.copy(offlineMatchesSinceAd = 0, lastInterstitialMillis = now))
            } else {
                dao.saveAdPolicy(policy.copy(offlineMatchesSinceAd = nextCount))
                onContinue()
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        firebaseAuth?.removeAuthStateListener(authListener)
        lanManager.stopAll()
        sound.release()
    }
}
