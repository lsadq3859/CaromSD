package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.data.i18n.UiStrings
import com.example.data.model.AiDifficulty
import com.example.data.model.AppScreen
import com.example.data.model.CarromSubMode
import com.example.data.model.GameCategory
import com.example.data.model.LaunchMatchConfig
import com.example.data.model.PlaySource
import com.example.data.model.PoolSubMode
import com.example.data.remote.LanDiscoveredRoom
import com.example.data.remote.LanSessionState
import com.example.data.remote.LanStatus
import com.example.data.remote.onGoogleSignInClicked
import com.example.data.remote.signOutUser
import com.example.ui.AppUiState
import com.example.ui.components.GoldRibbonHeader
import com.example.ui.components.GoldenActionButton
import com.example.ui.components.LocalLanMultiplayerCard
import com.example.ui.components.LuxuryBackground
import com.example.ui.components.LuxuryCard
import com.example.ui.theme.ArenaPanelMid
import com.example.ui.theme.ArenaVoid
import com.example.ui.theme.CairoFont
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.GemCyan
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedBlueText
import com.example.ui.theme.RajdhaniFont
import com.example.ui.theme.RubyRed

@Composable
fun MultiplayerScreen(
    state: AppUiState,
    strings: UiStrings,
    onBack: () -> Unit,
    onCreateRoom: (gameModeKey: String, isPrivate: Boolean, onCreated: (String, String) -> Unit) -> Unit,
    onJoinRoom: (roomCode: String, onJoined: (roomId: String, modeKey: String, oppName: String, oppLevel: Int) -> Unit) -> Unit,
    onAddFriend: (String, String) -> Unit,
    onRemoveFriend: (String) -> Unit,
    onLaunchMatch: (AppScreen) -> Unit,
    onShowMessage: (String) -> Unit,
    onSpectateRoom: (com.example.data.remote.CloudMatchRoom) -> Unit = {},
    onBlockPlayer: (String) -> Unit = {},
    onReportPlayer: (targetName: String, reason: String) -> Unit = { _, _ -> },
    lanState: LanSessionState = LanSessionState(),
    onStartLanDiscovery: () -> Unit = {},
    onStopLanDiscovery: () -> Unit = {},
    onHostLanRoom: (String) -> Unit = {},
    onJoinLanDiscovered: (LanDiscoveredRoom) -> Unit = {},
    onJoinLanManual: (String, String) -> Unit = { _, _ -> },
    onCancelLanSession: () -> Unit = {}
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isAuthLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var roomCodeInput by remember { mutableStateOf("") }
    var friendNameInput by remember { mutableStateOf("") }
    var selectedGameKey by remember { mutableStateOf("POOL_8BALL") }
    var createdRoomCode by remember { mutableStateOf<String?>(null) }
    var launchedLanRoomId by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onStartLanDiscovery()
        onDispose {
            onStopLanDiscovery()
        }
    }

    LaunchedEffect(lanState.status, lanState.activeRoom?.id) {
        val room = lanState.activeRoom
        if (lanState.status == LanStatus.CONNECTED && room != null && room.id != launchedLanRoomId) {
            launchedLanRoomId = room.id
            val isCarrom = room.gameMode.startsWith("CARROM")
            val oppName = if (lanState.isHost) (room.guestName ?: "Friend") else room.hostName
            val oppLevel = if (lanState.isHost) (room.guestLevel?.toInt() ?: 1) else room.hostLevel.toInt()
            val cfg = LaunchMatchConfig(
                category = if (isCarrom) GameCategory.CARROM else GameCategory.BILLIARDS,
                carromMode = CarromSubMode.CLASSIC,
                poolMode = if (room.gameMode == "POOL_9BALL") PoolSubMode.NINE_BALL else PoolSubMode.EIGHT_BALL,
                source = PlaySource.ONLINE_ROOM,
                roomId = room.id,
                roomCode = room.roomCode,
                opponentName = oppName,
                opponentLevel = oppLevel,
                fairPlayNormalized = true,
                isHost = lanState.isHost
            )
            onLaunchMatch(if (isCarrom) AppScreen.CarromMatch(cfg) else AppScreen.BilliardsMatch(cfg))
        }
    }

    LuxuryBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 760.dp)
                .align(Alignment.Center)
        ) {
            GoldRibbonHeader(title = "${strings.online} & ${strings.friends}", onBack = onBack)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp)
                    .windowInsetsPadding(WindowInsets.navigationBars),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Zero-setup Local Wi-Fi / Hotspot Multiplayer (works immediately without Firebase or accounts!)
                LocalLanMultiplayerCard(
                    lanState = lanState,
                    strings = strings,
                    onHostRoom = onHostLanRoom,
                    onJoinDiscovered = onJoinLanDiscovered,
                    onJoinManual = onJoinLanManual,
                    onCancelSession = onCancelLanSession,
                    onRefreshScan = {
                        onStopLanDiscovery()
                        onStartLanDiscovery()
                    }
                )

                // Google Sign-In / Cloud Status Card
                LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (state.isSignedIn) Icons.Default.CloudDone else Icons.Default.Public,
                                    contentDescription = null,
                                    tint = if (state.isSignedIn) EmeraldBright else GoldBright,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = if (state.isSignedIn) strings.cloudSynced else strings.signInGoogle,
                                        color = if (state.isSignedIn) EmeraldBright else GoldBright,
                                        fontFamily = CairoFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                    Text(
                                        text = state.cloudEmail ?: if (strings.isRtl) "سجّل الدخول للعب أونلاين والمزامنة السحابية" else "Sign in for real-time online rooms & cloud save",
                                        color = MutedBlueText,
                                        fontFamily = CairoFont,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            if (state.isSignedIn) {
                                IconButton(
                                    onClick = { signOutUser(credentialManager, scope) },
                                    modifier = Modifier.testTag("multiplayer_signout_button")
                                ) {
                                    Icon(Icons.Default.Logout, contentDescription = strings.signOut, tint = RubyRed)
                                }
                            }
                        }

                        if (!state.isSignedIn) {
                            if (isAuthLoading) {
                                CircularProgressIndicator(color = GoldBright, modifier = Modifier.size(28.dp))
                            } else {
                                GoldenActionButton(
                                    text = strings.signInGoogle,
                                    leadingIcon = Icons.Default.Login,
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "google_sign_in_button",
                                    onClick = {
                                        isAuthLoading = true
                                        authError = null
                                        onGoogleSignInClicked(
                                            context = context,
                                            credentialManager = credentialManager,
                                            onAuthSuccess = {
                                                isAuthLoading = false
                                                onShowMessage(if (strings.isRtl) "تم تسجيل الدخول بنجاح!" else "Signed in successfully!")
                                            },
                                            onAuthError = { msg ->
                                                isAuthLoading = false
                                                authError = msg
                                            },
                                            onAuthCancelled = {
                                                isAuthLoading = false
                                            },
                                            scope = scope
                                        )
                                    }
                                )
                            }
                            authError?.let {
                                Text(it, color = RubyRed, fontFamily = CairoFont, fontSize = 12.sp, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }

                // Online Rooms & Private Room Code Section (strictly requires sign-in for Firestore writes)
                if (state.isSignedIn) {
                    LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = if (strings.isRtl) "غرف اللعب عبر الإنترنت" else "Online Matchmaking & Rooms",
                                color = GoldBright,
                                fontFamily = CairoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            // Mode choice for room
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("CARROM_CLASSIC" to "Carrom", "POOL_8BALL" to "8 Ball", "POOL_9BALL" to "9 Ball").forEach { (key, lbl) ->
                                    val active = selectedGameKey == key
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (active) GoldPrimary else ArenaVoid)
                                            .border(1.dp, GoldPrimary, RoundedCornerShape(12.dp))
                                            .clickable { selectedGameKey = key },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(lbl, color = if (active) ArenaVoid else IvoryText, fontFamily = RajdhaniFont, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GoldenActionButton(
                                    text = strings.createRoom,
                                    leadingIcon = Icons.Default.MeetingRoom,
                                    modifier = Modifier.weight(1f),
                                    testTag = "create_private_room_button",
                                    onClick = {
                                        onCreateRoom(selectedGameKey, true) { _, code ->
                                            createdRoomCode = code
                                        }
                                    }
                                )
                                GoldenActionButton(
                                    text = strings.quickMatch,
                                    leadingIcon = Icons.Default.PlayArrow,
                                    isGreen = true,
                                    modifier = Modifier.weight(1f),
                                    testTag = "quick_match_button",
                                    onClick = {
                                        onCreateRoom(selectedGameKey, false) { _, code ->
                                            createdRoomCode = code
                                        }
                                    }
                                )
                            }

                            createdRoomCode?.let { code ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(EmeraldBright.copy(alpha = 0.16f))
                                        .border(1.5.dp, EmeraldBright, RoundedCornerShape(12.dp))
                                        .padding(12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (strings.isRtl) "رمز الغرفة: $code  (شاركه مع صديقك)" else "Room Code: $code  (Share with friend)",
                                        color = GoldBright,
                                        fontFamily = RajdhaniFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp
                                    )
                                }
                            }

                            // Join by 6-char room code
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = roomCodeInput,
                                    onValueChange = { if (it.length <= 6) roomCodeInput = it.uppercase() },
                                    label = { Text(strings.roomCodeHint, fontFamily = CairoFont, fontSize = 12.sp) },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = GemCyan,
                                        unfocusedBorderColor = GoldPrimary.copy(alpha = 0.5f),
                                        focusedTextColor = IvoryText,
                                        unfocusedTextColor = IvoryText
                                    ),
                                    modifier = Modifier.weight(1f).testTag("room_code_input")
                                )
                                GoldenActionButton(
                                    text = strings.enter,
                                    isGreen = true,
                                    enabled = roomCodeInput.length == 6,
                                    testTag = "join_room_button",
                                    onClick = {
                                        onJoinRoom(roomCodeInput) { roomId, modeKey, oppName, oppLevel ->
                                            val isCarrom = modeKey.startsWith("CARROM")
                                            val cfg = LaunchMatchConfig(
                                                category = if (isCarrom) GameCategory.CARROM else GameCategory.BILLIARDS,
                                                carromMode = CarromSubMode.CLASSIC,
                                                poolMode = if (modeKey == "POOL_9BALL") PoolSubMode.NINE_BALL else PoolSubMode.EIGHT_BALL,
                                                source = PlaySource.ONLINE_ROOM,
                                                roomId = roomId,
                                                opponentName = oppName,
                                                opponentLevel = oppLevel,
                                                isHost = false
                                            )
                                            onLaunchMatch(if (isCarrom) AppScreen.CarromMatch(cfg) else AppScreen.BilliardsMatch(cfg))
                                        }
                                    }
                                )
                            }

                            // Live waiting public rooms
                            if (state.waitingRooms.isNotEmpty()) {
                                Text(
                                    text = if (strings.isRtl) "الغرف المتاحة الآن" else "Open Waiting Rooms",
                                    color = GemCyan,
                                    fontFamily = CairoFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                                state.waitingRooms.take(5).forEach { room ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(ArenaPanelMid)
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text("${room.hostName} • ${room.roomCode}", color = IvoryText, fontFamily = CairoFont, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            Text("${room.gameMode} • Lv.${room.hostLevel}", color = MutedBlueText, fontFamily = RajdhaniFont, fontSize = 11.sp)
                                        }
                                        GoldenActionButton(
                                            text = strings.enter,
                                            isGreen = true,
                                            testTag = "join_open_${room.roomCode}",
                                            onClick = { roomCodeInput = room.roomCode }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Live Spectator Mode (Read-Only Public Matches — Zero Private Aim Leak)
                if (state.isSignedIn) {
                    LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (strings.isRtl) "مشاهدة المباريات المباشرة (Spectator)" else "Live Matches (Spectator Mode)",
                                color = GemCyan,
                                fontFamily = CairoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Text(
                                text = if (strings.isRtl) "وضع مشاهدة آمن للقراءة فقط دون كشف تصويب اللاعبين." else "Read-only live view. Un-shot aim & controls remain hidden.",
                                color = MutedBlueText,
                                fontFamily = CairoFont,
                                fontSize = 11.sp
                            )
                            if (state.spectatableRooms.isEmpty()) {
                                Text(
                                    text = if (strings.isRtl) "لا توجد مباريات عامة جارية الآن." else "No public live matches running right now.",
                                    color = MutedBlueText,
                                    fontFamily = CairoFont,
                                    fontSize = 12.sp
                                )
                            } else {
                                state.spectatableRooms.take(5).forEach { room ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(ArenaVoid.copy(alpha = 0.72f))
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${room.hostName} vs ${room.guestName ?: "Guest"}", color = IvoryText, fontFamily = CairoFont, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            Text("LIVE • ${room.gameMode} • ${room.roomCode}", color = GemCyan, fontFamily = RajdhaniFont, fontSize = 11.sp)
                                        }
                                        GoldenActionButton(
                                            text = if (strings.isRtl) "مشاهدة" else "Watch",
                                            testTag = "spectate_${room.roomCode}",
                                            onClick = { onSpectateRoom(room) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Friends List (Available Offline & Online!)
                LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "${strings.friends} (${state.friends.size})",
                            color = GoldBright,
                            fontFamily = CairoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = friendNameInput,
                                onValueChange = { if (it.length <= 20) friendNameInput = it },
                                label = { Text(strings.addFriend, fontFamily = CairoFont, fontSize = 12.sp) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = GoldBright,
                                    unfocusedBorderColor = GoldPrimary.copy(alpha = 0.5f),
                                    focusedTextColor = IvoryText,
                                    unfocusedTextColor = IvoryText
                                ),
                                modifier = Modifier.weight(1f).testTag("friend_name_input")
                            )
                            IconButton(
                                onClick = {
                                    if (friendNameInput.trim().length >= 2) {
                                        onAddFriend(friendNameInput, "EG")
                                        friendNameInput = ""
                                    }
                                },
                                modifier = Modifier
                                    .background(GoldPrimary, CircleShape)
                                    .testTag("add_friend_button")
                            ) {
                                Icon(Icons.Default.GroupAdd, contentDescription = strings.addFriend, tint = ArenaVoid)
                            }
                        }

                        state.friends.forEach { friend ->
                            val statusColor = when (friend.status) {
                                "ONLINE" -> EmeraldBright
                                "IN_GAME" -> GoldPrimary
                                else -> Color.Gray
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ArenaVoid.copy(alpha = 0.72f))
                                    .border(1.dp, GoldPrimary.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(statusColor)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(friend.username, color = IvoryText, fontFamily = CairoFont, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text("Lv.${friend.level} • ${friend.rankTier} • ${friend.status}", color = MutedBlueText, fontFamily = RajdhaniFont, fontSize = 11.sp)
                                }
                                GoldenActionButton(
                                    text = strings.challenge,
                                    isGreen = true,
                                    testTag = "challenge_${friend.friendId}",
                                    onClick = {
                                        val cfg = LaunchMatchConfig(
                                            category = GameCategory.BILLIARDS,
                                            poolMode = PoolSubMode.EIGHT_BALL,
                                            source = PlaySource.OFFLINE_AI,
                                            difficulty = AiDifficulty.MEDIUM,
                                            opponentName = friend.username,
                                            opponentLevel = friend.level,
                                            stakeCoins = 1_000L
                                        )
                                        onLaunchMatch(AppScreen.BilliardsMatch(cfg))
                                    }
                                )
                                IconButton(
                                    onClick = {
                                        onReportPlayer(friend.username, "SPORTSMANSHIP")
                                        onBlockPlayer(friend.username)
                                    },
                                    modifier = Modifier.testTag("block_report_${friend.friendId}")
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Block & Report", tint = RubyRed.copy(alpha = 0.8f), modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}
