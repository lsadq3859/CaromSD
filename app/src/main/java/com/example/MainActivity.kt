package com.example

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.ads.AdFormat
import com.example.core.ads.AdPlacement
import com.example.data.i18n.stringsFor
import com.example.data.model.AppScreen
import com.example.data.model.CarromSubMode
import com.example.data.model.GameCategory
import com.example.data.model.LaunchMatchConfig
import com.example.data.model.PlaySource
import com.example.data.model.PoolSubMode
import com.example.data.remote.attemptAutoSignIn
import com.example.ui.GameViewModel
import com.example.ui.components.AdBannerSlot
import com.example.game.carrompool.CpThemeId
import com.example.game.ceramic.CeramicThemeId
import com.example.ui.screens.AcademyScreen
import com.example.ui.screens.AdPrivacyDialog
import com.example.ui.screens.BilliardsGameScreen
import com.example.ui.screens.CareerScreen
import com.example.ui.screens.CarromGameScreen
import com.example.ui.screens.carrompool.CarromPoolScreen
import com.example.ui.screens.ceramic.CeramicCarromScreen
import com.example.ui.screens.ClubsScreen
import com.example.ui.screens.DailyRewardsScreen
import com.example.ui.screens.GameSelectScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MultiplayerScreen
import com.example.ui.screens.OwnerAdDashboardScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SeasonPassScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShopScreen
import com.example.ui.screens.TournamentsScreen
import com.example.ui.screens.WorldTourScreen
import com.example.ui.theme.ArenaVoid
import com.example.ui.theme.CairoFont
import com.example.ui.theme.CarromBilliardsTheme
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CarromBilliardsTheme {
                ChampionsAppRoot()
            }
        }
    }
}

@Composable
private fun ChampionsAppRoot(viewModel: GameViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lanState by viewModel.lanState.collectAsStateWithLifecycle()
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val strings = remember(state.language) { stringsFor(state.language) }
    val layoutDirection = if (strings.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    val privacyOptionsRequired by viewModel.adManager.privacyOptionsRequired.collectAsStateWithLifecycle()
    var showPrivacyDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (activity != null) {
            viewModel.adManager.initializeAndRequestConsent(activity)
        }
        val cm = CredentialManager.create(context)
        attemptAutoSignIn(
            context = context,
            credentialManager = cm,
            onAuthSuccess = { viewModel.syncCloudNow() },
            onUnauthenticated = {},
            scope = scope
        )
    }

    LaunchedEffect(state.toastMessage) {
        if (state.toastMessage != null) {
            delay(2600L)
            viewModel.clearToast()
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = currentScreen,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "screen_router"
            ) { screen ->
                when (screen) {
                    is AppScreen.Home -> HomeScreen(
                        state = state,
                        strings = strings,
                        onNavigate = viewModel::navigateTo,
                        adBanner = {
                            AdBannerSlot(
                                placement = AdPlacement.HOME_BANNER,
                                enabled = state.adPolicy.bannerEnabled,
                                adManager = viewModel.adManager,
                                isRtl = strings.isRtl,
                                onImpression = { p -> viewModel.logAdEvent(AdFormat.BANNER, p, "IMPRESSION") },
                                onClick = { p -> viewModel.logAdEvent(AdFormat.BANNER, p, "CLICK") }
                            )
                        }
                    )

                    is AppScreen.GameSelect -> GameSelectScreen(
                        preselectedCategory = screen.preselectedCategory,
                        strings = strings,
                        onBack = viewModel::navigateBack,
                        onNavigate = viewModel::navigateTo
                    )

                    is AppScreen.Career -> CareerScreen(
                        initialCategory = screen.category,
                        state = state,
                        strings = strings,
                        onBack = viewModel::navigateBack,
                        onLaunchStage = viewModel::navigateTo
                    )

                    is AppScreen.Tournaments -> TournamentsScreen(
                        initialTab = screen.initialTab,
                        state = state,
                        strings = strings,
                        onBack = viewModel::navigateBack,
                        onEnterTournament = viewModel::enterTournament,
                        onLaunchMatch = viewModel::navigateTo,
                        onOpenMultiplayerAuth = { viewModel.navigateTo(AppScreen.Multiplayer) }
                    )

                    is AppScreen.Shop -> ShopScreen(
                        initialCategory = screen.initialCategory,
                        state = state,
                        strings = strings,
                        onBack = viewModel::navigateBack,
                        onBuy = viewModel::buyItem,
                        onEquip = viewModel::equipItem,
                        onUpgrade = viewModel::upgradeItem,
                        onWatchRewardedAd = if (activity != null) {
                            { viewModel.watchRewardedForGold(activity, AdPlacement.SHOP_REWARDED_GOLD) }
                        } else null,
                        adBanner = {
                            AdBannerSlot(
                                placement = AdPlacement.SHOP_BANNER,
                                enabled = state.adPolicy.bannerEnabled,
                                adManager = viewModel.adManager,
                                isRtl = strings.isRtl,
                                onImpression = { p -> viewModel.logAdEvent(AdFormat.BANNER, p, "IMPRESSION") },
                                onClick = { p -> viewModel.logAdEvent(AdFormat.BANNER, p, "CLICK") }
                            )
                        }
                    )

                    is AppScreen.DailyRewards -> DailyRewardsScreen(
                        state = state,
                        strings = strings,
                        onBack = viewModel::navigateBack,
                        onClaimDaily = viewModel::claimDailyReward,
                        onOpenChest = viewModel::openChest,
                        onClaimMission = viewModel::claimMission,
                        onWatchRewardedAd = if (activity != null) {
                            { viewModel.watchRewardedForGold(activity, AdPlacement.DAILY_REWARDED_GOLD) }
                        } else null
                    )

                    is AppScreen.Profile -> ProfileScreen(
                        state = state,
                        strings = strings,
                        onBack = viewModel::navigateBack,
                        onSaveProfile = viewModel::updateProfile,
                        onSyncCloud = viewModel::syncCloudNow,
                        onOpenAuth = { viewModel.navigateTo(AppScreen.Multiplayer) },
                        onClaimGift = viewModel::claimPlayerGift,
                        onCopyPlayerId = { code ->
                            viewModel.showToast(if (strings.isRtl) "تم نسخ المعرّف: $code" else "Copied ID: $code")
                        }
                    )

                    is AppScreen.Multiplayer -> MultiplayerScreen(
                        state = state,
                        strings = strings,
                        onBack = viewModel::navigateBack,
                        onCreateRoom = viewModel::createOnlineRoom,
                        onJoinRoom = { code, cb ->
                            viewModel.joinOnlineRoom(code) { room ->
                                cb(room.id, room.gameMode, room.hostName, room.hostLevel.toInt())
                            }
                        },
                        onAddFriend = viewModel::addLocalFriend,
                        onRemoveFriend = viewModel::removeLocalFriend,
                        onLaunchMatch = viewModel::navigateTo,
                        onShowMessage = viewModel::showToast,
                        onSpectateRoom = { room ->
                            viewModel.spectateRoom(room) { cfg ->
                                viewModel.navigateTo(
                                    if (cfg.category == com.example.data.model.GameCategory.CARROM) AppScreen.CarromMatch(cfg)
                                    else AppScreen.BilliardsMatch(cfg)
                                )
                            }
                        },
                        onBlockPlayer = viewModel::blockPlayer,
                        onReportPlayer = { name, reason ->
                            viewModel.submitReportOrSupport(name, reason, "Player reported from social list")
                        },
                        lanState = lanState,
                        onStartLanDiscovery = viewModel::startLanDiscovery,
                        onStopLanDiscovery = viewModel::stopLanDiscovery,
                        onHostLanRoom = viewModel::hostLanRoom,
                        onJoinLanDiscovered = viewModel::joinLanDiscovered,
                        onJoinLanManual = viewModel::joinLanManual,
                        onCancelLanSession = viewModel::cancelLanSession
                    )

                    is AppScreen.Settings -> SettingsScreen(
                        state = state,
                        strings = strings,
                        onBack = viewModel::navigateBack,
                        onLanguageChange = viewModel::setLanguage,
                        onAudioChange = viewModel::updateAudioSettings,
                        onGameplayChange = viewModel::updateGameplaySettings,
                        onResetProgress = viewModel::resetProgress,
                        onAccessibilityChange = viewModel::updateAccessibilitySettings,
                        onCameraSensitivityChange = viewModel::updateCameraSettings,
                        onSubmitSupport = { reason, details ->
                            viewModel.submitReportOrSupport("Support", reason, details)
                        },
                        onDeleteAccount = {
                            viewModel.deleteAccountAndData {
                                viewModel.navigateTo(AppScreen.Home)
                            }
                        },
                        onOpenPrivacyConsent = { showPrivacyDialog = true },
                        onOpenOwnerDashboard = { viewModel.navigateTo(AppScreen.OwnerAdDashboard) }
                    )

                    is AppScreen.OwnerAdDashboard -> OwnerAdDashboardScreen(
                        state = state,
                        strings = strings,
                        onBack = viewModel::navigateBack,
                        onUpdatePolicy = viewModel::updateAdPolicy,
                        onClearAdLogs = viewModel::clearAdMetrics
                    )

                    is AppScreen.WorldTour -> WorldTourScreen(
                        state = state,
                        strings = strings,
                        onBack = viewModel::navigateBack,
                        onClaimCityCrown = viewModel::claimWorldTourCityReward,
                        onLaunchMatch = viewModel::navigateTo
                    )

                    is AppScreen.Clubs -> ClubsScreen(
                        state = state,
                        strings = strings,
                        onBack = viewModel::navigateBack,
                        onCreateClub = viewModel::createClub,
                        onJoinClub = viewModel::joinClub,
                        onLeaveClub = viewModel::leaveClub,
                        onOpenAuth = { viewModel.navigateTo(AppScreen.Multiplayer) }
                    )

                    is AppScreen.Academy -> AcademyScreen(
                        state = state,
                        strings = strings,
                        onBack = viewModel::navigateBack,
                        onLaunchLesson = viewModel::navigateTo
                    )

                    is AppScreen.SeasonPass -> SeasonPassScreen(
                        state = state,
                        strings = strings,
                        onBack = viewModel::navigateBack,
                        onClaimFreeTier = viewModel::claimSeasonFreeTier
                    )

                    is AppScreen.CarromMatch -> CarromGameScreen(
                        config = screen.config,
                        appState = state,
                        strings = strings,
                        sound = viewModel.sound,
                        onMatchFinished = { won, pScore, oScore, pocketed, queen ->
                            viewModel.recordMatchResult(screen.config, won, pScore, oScore, pocketed, queen)
                        },
                        onExit = {
                            if (screen.config.source == PlaySource.ONLINE_ROOM || screen.config.isSpectator) {
                                viewModel.clearActiveRoom()
                            }
                            viewModel.navigateBack()
                        },
                        onResultExit = {
                            val isOnlineOrSpec = screen.config.source == PlaySource.ONLINE_ROOM || screen.config.isSpectator
                            if (isOnlineOrSpec) {
                                viewModel.clearActiveRoom()
                                viewModel.navigateBack()
                            } else {
                                viewModel.onOfflineMatchEndedRecordAndMaybeShowInterstitial(
                                    activity = activity,
                                    source = screen.config.source,
                                    isSpectator = screen.config.isSpectator,
                                    onContinue = { viewModel.navigateBack() }
                                )
                            }
                        },
                        onNextStage = { nextCfg -> viewModel.replaceTop(AppScreen.CarromMatch(nextCfg)) },
                        onSubmitOnlineShot = { payload, winnerUid ->
                            screen.config.roomId?.let { viewModel.submitOnlineShot(it, payload, winnerUid) }
                        },
                        onDoubleWinAd = if (activity != null && screen.config.source != PlaySource.ONLINE_ROOM && !screen.config.isSpectator) {
                            { bonusCoins, matchId, onRewarded ->
                                viewModel.watchRewardedForGold(
                                    activity = activity,
                                    placement = AdPlacement.MATCH_DOUBLE_WIN,
                                    coinsAmount = bonusCoins,
                                    matchIdForDoubleWin = matchId,
                                    onCompleted = { earned -> if (earned) onRewarded() }
                                )
                            }
                        } else null,
                        onAudioChange = { sfxE, sfxV, musE, musV, vib ->
                            viewModel.updateAudioSettings(
                                musicEnabled = musE,
                                musicVolume = musV,
                                sfxEnabled = sfxE,
                                sfxVolume = sfxV,
                                vibrationEnabled = vib
                            )
                        },
                        onAimGuideChange = { viewModel.updateGameplaySettings(aimGuide = it) },
                        onCameraSensitivityChange = viewModel::updateCameraSettings
                    )

                    is AppScreen.BilliardsMatch -> BilliardsGameScreen(
                        config = screen.config,
                        appState = state,
                        strings = strings,
                        sound = viewModel.sound,
                        onMatchFinished = { won, pScore, oScore, pocketed ->
                            viewModel.recordMatchResult(screen.config, won, pScore, oScore, pocketed, false)
                        },
                        onExit = {
                            if (screen.config.source == PlaySource.ONLINE_ROOM || screen.config.isSpectator) {
                                viewModel.clearActiveRoom()
                            }
                            viewModel.navigateBack()
                        },
                        onResultExit = {
                            val isOnlineOrSpec = screen.config.source == PlaySource.ONLINE_ROOM || screen.config.isSpectator
                            if (isOnlineOrSpec) {
                                viewModel.clearActiveRoom()
                                viewModel.navigateBack()
                            } else {
                                viewModel.onOfflineMatchEndedRecordAndMaybeShowInterstitial(
                                    activity = activity,
                                    source = screen.config.source,
                                    isSpectator = screen.config.isSpectator,
                                    onContinue = { viewModel.navigateBack() }
                                )
                            }
                        },
                        onNextStage = { nextCfg -> viewModel.replaceTop(AppScreen.BilliardsMatch(nextCfg)) },
                        onSubmitOnlineShot = { payload, winnerUid ->
                            screen.config.roomId?.let { viewModel.submitOnlineShot(it, payload, winnerUid) }
                        },
                        onSaveHighlight = viewModel::saveHighlight,
                        onDoubleWinAd = if (activity != null && screen.config.source != PlaySource.ONLINE_ROOM && !screen.config.isSpectator) {
                            { bonusCoins, matchId, onRewarded ->
                                viewModel.watchRewardedForGold(
                                    activity = activity,
                                    placement = AdPlacement.MATCH_DOUBLE_WIN,
                                    coinsAmount = bonusCoins,
                                    matchIdForDoubleWin = matchId,
                                    onCompleted = { earned -> if (earned) onRewarded() }
                                )
                            }
                        } else null,
                        onAudioChange = { sfxE, sfxV, musE, musV, vib ->
                            viewModel.updateAudioSettings(
                                musicEnabled = musE,
                                musicVolume = musV,
                                sfxEnabled = sfxE,
                                sfxVolume = sfxV,
                                vibrationEnabled = vib
                            )
                        },
                        onAimGuideChange = { viewModel.updateGameplaySettings(aimGuide = it) },
                        onCameraSensitivityChange = viewModel::updateCameraSettings
                    )

                    is AppScreen.CarromPoolMatch -> CarromPoolScreen(
                        playerName = state.player.username,
                        playerLevel = state.player.level,
                        initialThemeId = CpThemeId.fromId(screen.initialThemeId),
                        strings = strings,
                        sound = viewModel.sound,
                        sfxEnabled = state.player.sfxEnabled,
                        sfxVolume = state.player.sfxVolume,
                        musicEnabled = state.player.musicEnabled,
                        musicVolume = state.player.musicVolume,
                        vibrationEnabled = state.player.vibrationEnabled,
                        initialAimGuideEnabled = state.player.aimGuideEnabled,
                        onAudioChange = { sfxE, sfxV, musE, musV, vib ->
                            viewModel.updateAudioSettings(
                                musicEnabled = musE,
                                musicVolume = musV,
                                sfxEnabled = sfxE,
                                sfxVolume = sfxV,
                                vibrationEnabled = vib
                            )
                        },
                        onAimGuideChange = { viewModel.updateGameplaySettings(aimGuide = it) },
                        onExit = viewModel::navigateBack
                    )

                    is AppScreen.CeramicCarromMatch -> CeramicCarromScreen(
                        playerName = state.player.username,
                        playerLevel = state.player.level,
                        initialThemeId = CeramicThemeId.fromId(screen.initialThemeId),
                        strings = strings,
                        sound = viewModel.sound,
                        sfxEnabled = state.player.sfxEnabled,
                        sfxVolume = state.player.sfxVolume,
                        musicEnabled = state.player.musicEnabled,
                        musicVolume = state.player.musicVolume,
                        vibrationEnabled = state.player.vibrationEnabled,
                        initialAimGuideEnabled = state.player.aimGuideEnabled,
                        onAudioChange = { sfxE, sfxV, musE, musV, vib ->
                            viewModel.updateAudioSettings(
                                musicEnabled = musE,
                                musicVolume = musV,
                                sfxEnabled = sfxE,
                                sfxVolume = sfxV,
                                vibrationEnabled = vib
                            )
                        },
                        onAimGuideChange = { viewModel.updateGameplaySettings(aimGuide = it) },
                        onExit = viewModel::navigateBack
                    )
                }
            }

            // Floating Golden Toast Notification
            AnimatedVisibility(
                visible = state.toastMessage != null,
                enter = slideInVertically { -it } + fadeIn(),
                exit = slideOutVertically { -it } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(top = 64.dp, start = 20.dp, end = 20.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(ArenaVoid.copy(alpha = 0.94f))
                        .border(2.dp, GoldPrimary, RoundedCornerShape(16.dp))
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = state.toastMessage.orEmpty(),
                        color = GoldBright,
                        fontFamily = CairoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
            // Privacy & AdMob Consent Modal (accessible from Settings)
            if (showPrivacyDialog) {
                AdPrivacyDialog(
                    strings = strings,
                    nonPersonalizedAds = state.adPolicy.nonPersonalizedAds,
                    privacyOptionsRequired = privacyOptionsRequired,
                    onToggleNonPersonalized = { npa ->
                        viewModel.updateAdPolicy(state.adPolicy.copy(nonPersonalizedAds = npa))
                    },
                    onOpenUmpOptions = {
                        if (activity != null) {
                            viewModel.adManager.showPrivacyOptionsForm(activity)
                        }
                    },
                    onAcceptAndClose = {
                        viewModel.acceptPrivacyConsent(state.adPolicy.nonPersonalizedAds)
                        showPrivacyDialog = false
                    }
                )
            }
        }
    }
}
