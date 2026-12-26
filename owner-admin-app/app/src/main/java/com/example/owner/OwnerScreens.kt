package com.example.owner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val ARABIC_TIME_FORMAT = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US)

private fun formatCount(value: Long): String =
    NumberFormat.getIntegerInstance(Locale.US).format(value)

private fun formatTime(millis: Long?): String {
    if (millis == null || millis <= 0L) return "الآن"
    return ARABIC_TIME_FORMAT.format(Date(millis))
}

@Composable
fun OwnerAppRoot(viewModel: OwnerViewModel) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.checkSession(context)
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        when (val auth = state.authState) {
            is AuthGateState.Checking -> CheckingScreen()
            is AuthGateState.FirebaseMissing -> SignInScreen(
                isMissingConfig = true,
                messageAr = auth.messageAr,
                isBusy = state.isBusy,
                onSignIn = { viewModel.signIn(context) },
                onRetryCheck = { viewModel.checkSession(context) }
            )
            is AuthGateState.SignedOut -> SignInScreen(
                isMissingConfig = false,
                messageAr = auth.errorAr,
                isBusy = state.isBusy,
                onSignIn = { viewModel.signIn(context) },
                onRetryCheck = { viewModel.checkSession(context) }
            )
            is AuthGateState.Authorized -> OwnerDashboardScreen(
                state = state,
                ownerEmail = auth.email,
                onSelectTab = viewModel::selectTab,
                onRefresh = viewModel::refreshAll,
                onSignOut = viewModel::signOut,
                onSearchChange = viewModel::updateSearchQuery,
                onSelectPlayer = viewModel::selectPlayer,
                onManualUidChange = viewModel::updateManualTargetUid,
                onPresetClick = viewModel::applyPreset,
                onCoinsChange = viewModel::updateCoinsInput,
                onGemsChange = viewModel::updateGemsInput,
                onTitleArChange = viewModel::updateTitleAr,
                onTitleEnChange = viewModel::updateTitleEn,
                onNoteChange = viewModel::updateNote,
                onSendGift = viewModel::sendGift,
                onCancelGift = viewModel::cancelGift,
                onRefreshGifts = { viewModel.refreshPlayerGifts() },
                onRefreshLogs = viewModel::refreshAuditLogs,
                onDismissStatus = viewModel::clearStatusMessage
            )
        }
    }
}

@Composable
private fun CheckingScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ArenaVoid),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = GoldBright)
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "جاري التحقق من جلسة المالك...",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun SignInScreen(
    isMissingConfig: Boolean,
    messageAr: String?,
    isBusy: Boolean,
    onSignIn: () -> Unit,
    onRetryCheck: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF17213A), ArenaVoid)
                )
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = PanelNavy),
            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(id = R.drawable.owner_crown_icon),
                    contentDescription = "شعار لوحة المالك",
                    modifier = Modifier
                        .size(92.dp)
                        .clip(RoundedCornerShape(22.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "لوحة المالك الخاصة",
                    style = MaterialTheme.typography.headlineSmall,
                    color = GoldBright,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "نسخة مستقلة محمية لإدارة ومنح النقاط والجواهر للاعبين ومراجعة سجل العمليات.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PanelElevated,
                    border = BorderStroke(1.dp, PanelStroke)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = "حماية",
                            tint = GoldBright,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "الدخول مقتصر على الحساب المعتمد للمالك فقط",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                }

                if (!messageAr.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isMissingConfig) GoldDeep.copy(alpha = 0.45f) else RubyContainer,
                        border = BorderStroke(
                            1.dp,
                            if (isMissingConfig) GoldPrimary else RubyRed.copy(alpha = 0.6f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Warning,
                                contentDescription = "تنبيه",
                                tint = if (isMissingConfig) GoldBright else RubyRed,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = messageAr,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                if (isMissingConfig) {
                    OutlinedButton(
                        onClick = onRetryCheck,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("retry_config_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, GoldPrimary)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            tint = GoldBright
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("إعادة التحقق", color = GoldBright)
                    }
                } else {
                    Button(
                        onClick = onSignIn,
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("owner_google_sign_in_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldPrimary,
                            contentColor = Color(0xFF1B1202)
                        )
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = Color(0xFF1B1202)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.VerifiedUser,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("تسجيل دخول المالك")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = "إعداد وتطوير صادق الظاهري",
                    style = MaterialTheme.typography.bodySmall,
                    color = GoldBright.copy(alpha = 0.85f),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OwnerDashboardScreen(
    state: OwnerUiState,
    ownerEmail: String,
    onSelectTab: (OwnerTab) -> Unit,
    onRefresh: () -> Unit,
    onSignOut: () -> Unit,
    onSearchChange: (String) -> Unit,
    onSelectPlayer: (PlayerSummary) -> Unit,
    onManualUidChange: (String) -> Unit,
    onPresetClick: (GiftPreset) -> Unit,
    onCoinsChange: (String) -> Unit,
    onGemsChange: (String) -> Unit,
    onTitleArChange: (String) -> Unit,
    onTitleEnChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onSendGift: () -> Unit,
    onCancelGift: (GiftRecord) -> Unit,
    onRefreshGifts: () -> Unit,
    onRefreshLogs: () -> Unit,
    onDismissStatus: () -> Unit
) {
    Scaffold(
        containerColor = ArenaVoid,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PanelNavy,
                    titleContentColor = GoldBright
                ),
                title = {
                    Column {
                        Text(
                            text = "لوحة المالك",
                            style = MaterialTheme.typography.titleMedium,
                            color = GoldBright
                        )
                        Text(
                            text = ownerEmail,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("refresh_all_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "تحديث البيانات",
                            tint = GoldBright
                        )
                    }
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "تسجيل الخروج",
                            tint = RubyRed
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(containerColor = PanelNavy) {
                OwnerTab.entries.forEach { tab ->
                    val selected = state.activeTab == tab
                    val icon = when (tab) {
                        OwnerTab.SEND -> Icons.Filled.CardGiftcard
                        OwnerTab.GIFTS -> Icons.Filled.MonetizationOn
                        OwnerTab.LOGS -> Icons.Filled.History
                    }
                    NavigationBarItem(
                        selected = selected,
                        onClick = { onSelectTab(tab) },
                        modifier = Modifier.testTag("tab_${tab.name.lowercase()}"),
                        icon = { Icon(icon, contentDescription = tab.titleAr) },
                        label = { Text(tab.titleAr) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color(0xFF1B1202),
                            selectedTextColor = GoldBright,
                            indicatorColor = GoldPrimary,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (!state.statusMessageAr.isNullOrBlank()) {
                StatusBanner(
                    messageAr = state.statusMessageAr,
                    isError = state.isStatusError,
                    onDismiss = onDismissStatus
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                when (state.activeTab) {
                    OwnerTab.SEND -> SendGiftTab(
                        state = state,
                        onSearchChange = onSearchChange,
                        onSelectPlayer = onSelectPlayer,
                        onManualUidChange = onManualUidChange,
                        onPresetClick = onPresetClick,
                        onCoinsChange = onCoinsChange,
                        onGemsChange = onGemsChange,
                        onTitleArChange = onTitleArChange,
                        onTitleEnChange = onTitleEnChange,
                        onNoteChange = onNoteChange,
                        onSendGift = onSendGift
                    )
                    OwnerTab.GIFTS -> GiftsInboxTab(
                        state = state,
                        onRefreshGifts = onRefreshGifts,
                        onCancelGift = onCancelGift
                    )
                    OwnerTab.LOGS -> AuditLogsTab(
                        state = state,
                        onRefreshLogs = onRefreshLogs
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusBanner(
    messageAr: String,
    isError: Boolean,
    onDismiss: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(14.dp),
        color = if (isError) RubyContainer else EmeraldContainer,
        border = BorderStroke(1.dp, if (isError) RubyRed else EmeraldBright)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isError) Icons.Filled.Warning else Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = if (isError) RubyRed else EmeraldBright,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = messageAr,
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("dismiss_status_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "إغلاق الرسالة",
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SendGiftTab(
    state: OwnerUiState,
    onSearchChange: (String) -> Unit,
    onSelectPlayer: (PlayerSummary) -> Unit,
    onManualUidChange: (String) -> Unit,
    onPresetClick: (GiftPreset) -> Unit,
    onCoinsChange: (String) -> Unit,
    onGemsChange: (String) -> Unit,
    onTitleArChange: (String) -> Unit,
    onTitleEnChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onSendGift: () -> Unit
) {
    val filteredPlayers = remember(state.players, state.searchQuery) {
        val q = state.searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            state.players.take(25)
        } else {
            state.players.filter {
                it.username.lowercase().contains(q) ||
                    it.playerCode.lowercase().contains(q) ||
                    it.uid.lowercase().contains(q)
            }.take(25)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionCard(title = "اختيار اللاعب") {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("player_search_input"),
                    singleLine = true,
                    placeholder = { Text("ابحث بالاسم أو رمز اللاعب أو المعرف") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    colors = ownerFieldColors()
                )
                Spacer(modifier = Modifier.height(10.dp))

                if (state.isRefreshingPlayers && state.players.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = GoldBright, modifier = Modifier.size(28.dp))
                    }
                } else if (filteredPlayers.isEmpty()) {
                    Text(
                        text = "لا يوجد لاعبون مطابقون للبحث حاليا. يمكنك إدخال المعرف يدويا بالأسفل.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        filteredPlayers.take(8).forEach { player ->
                            val isSelected = state.selectedPlayer?.uid == player.uid
                            PlayerRowCard(
                                player = player,
                                selected = isSelected,
                                onClick = { onSelectPlayer(player) }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = state.manualTargetUid,
                    onValueChange = onManualUidChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_target_uid_input"),
                    singleLine = true,
                    label = { Text("معرف اللاعب المستهدف") },
                    colors = ownerFieldColors()
                )
            }
        }

        item {
            SectionCard(title = "باقات الهدايا السريعة") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DEFAULT_GIFT_PRESETS.forEach { preset ->
                        FilterChip(
                            selected = state.coinsInput == preset.coins.toString() &&
                                state.gemsInput == preset.gems.toString(),
                            onClick = { onPresetClick(preset) },
                            label = { Text(preset.labelAr) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("preset_${preset.id}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GoldPrimary,
                                selectedLabelColor = Color(0xFF1B1202),
                                containerColor = PanelElevated,
                                labelColor = TextPrimary
                            )
                        )
                    }
                }
            }
        }

        item {
            SectionCard(title = "تفاصيل الهدية") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = state.coinsInput,
                        onValueChange = onCoinsChange,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("coins_input"),
                        singleLine = true,
                        label = { Text("العملات") },
                        leadingIcon = {
                            Icon(
                                Icons.Filled.MonetizationOn,
                                contentDescription = null,
                                tint = GoldBright
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = ownerFieldColors()
                    )
                    OutlinedTextField(
                        value = state.gemsInput,
                        onValueChange = onGemsChange,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("gems_input"),
                        singleLine = true,
                        label = { Text("الجواهر") },
                        leadingIcon = {
                            Icon(
                                Icons.Filled.Diamond,
                                contentDescription = null,
                                tint = EmeraldBright
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = ownerFieldColors()
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = state.titleArInput,
                    onValueChange = onTitleArChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("title_ar_input"),
                    singleLine = true,
                    label = { Text("عنوان الهدية بالعربية") },
                    colors = ownerFieldColors()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = state.titleEnInput,
                    onValueChange = onTitleEnChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("title_en_input"),
                    singleLine = true,
                    label = { Text("عنوان بديل للاعبين غير العرب") },
                    colors = ownerFieldColors()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = state.noteInput,
                    onValueChange = onNoteChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("note_input"),
                    maxLines = 3,
                    label = { Text("ملاحظة داخلية للسجل (اختياري)") },
                    colors = ownerFieldColors()
                )

                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onSendGift,
                    enabled = !state.isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("send_gift_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldPrimary,
                        contentColor = Color(0xFF1B1202)
                    )
                ) {
                    if (state.isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = Color(0xFF1B1202)
                        )
                    } else {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("إرسال الهدية الآن")
                    }
                }
            }
        }

        item {
            Text(
                text = "إعداد وتطوير صادق الظاهري",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodySmall,
                color = GoldBright.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
private fun PlayerRowCard(
    player: PlayerSummary,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("player_card_${player.uid}"),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) GoldDeep.copy(alpha = 0.45f) else PanelElevated,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) GoldBright else PanelStroke
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(if (selected) GoldPrimary else PanelStroke),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = null,
                    tint = if (selected) Color(0xFF1B1202) else TextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = player.username,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        append("مستوى ")
                        append(player.level)
                        if (player.playerCode.isNotBlank()) {
                            append(" • ")
                            append(player.playerCode)
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${formatCount(player.coins)} عملة",
                    style = MaterialTheme.typography.bodySmall,
                    color = GoldBright,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${formatCount(player.gems)} جوهرة",
                    style = MaterialTheme.typography.bodySmall,
                    color = EmeraldBright
                )
            }
        }
    }
}

@Composable
private fun GiftsInboxTab(
    state: OwnerUiState,
    onRefreshGifts: () -> Unit,
    onCancelGift: (GiftRecord) -> Unit
) {
    val activeName = state.selectedPlayer?.username ?: state.manualTargetUid.ifBlank { "لم يتم اختيار لاعب" }

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionCard(title = "صندوق هدايا اللاعب") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeName,
                            style = MaterialTheme.typography.titleSmall,
                            color = GoldBright,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "يمكن إلغاء الهدايا غير المستلمة فقط.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    OutlinedButton(
                        onClick = onRefreshGifts,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("refresh_gifts_button"),
                        border = BorderStroke(1.dp, GoldPrimary)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            tint = GoldBright,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تحديث", color = GoldBright)
                    }
                }
            }
        }

        if (state.isRefreshingGifts) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = GoldBright)
                }
            }
        } else if (state.playerGifts.isEmpty()) {
            item {
                EmptyStateCard(text = "لا توجد هدايا مرسلة لهذا اللاعب بعد.")
            }
        } else {
            items(state.playerGifts, key = { it.id }) { gift ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PanelNavy),
                    border = BorderStroke(1.dp, if (gift.claimed) PanelStroke else GoldPrimary.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = gift.titleAr.ifBlank { gift.titleEn },
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (gift.claimed) EmeraldContainer else GoldDeep.copy(alpha = 0.65f)
                            ) {
                                Text(
                                    text = if (gift.claimed) "تم الاستلام" else "بانتظار الاستلام",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (gift.claimed) EmeraldBright else GoldBright,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "${formatCount(gift.rewardCoins)} عملة  •  ${formatCount(gift.rewardGems)} جوهرة",
                            style = MaterialTheme.typography.bodyMedium,
                            color = GoldBright,
                            fontWeight = FontWeight.Bold
                        )
                        if (gift.note.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = gift.note,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "تاريخ الإرسال: ${formatTime(gift.createdAtMillis)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        if (!gift.claimed) {
                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider(color = PanelStroke)
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = { onCancelGift(gift) },
                                enabled = !state.isBusy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("cancel_gift_${gift.id}"),
                                border = BorderStroke(1.dp, RubyRed)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = null,
                                    tint = RubyRed
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("إلغاء الهدية غير المستلمة", color = RubyRed)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuditLogsTab(
    state: OwnerUiState,
    onRefreshLogs: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionCard(title = "سجل العمليات المحمي") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "كل إرسال أو إلغاء يُسجل بشكل دائم ولا يمكن حذفه.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = onRefreshLogs,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("refresh_logs_button"),
                        border = BorderStroke(1.dp, GoldPrimary)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            tint = GoldBright,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تحديث", color = GoldBright)
                    }
                }
            }
        }

        if (state.isRefreshingLogs) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = GoldBright)
                }
            }
        } else if (state.auditLogs.isEmpty()) {
            item {
                EmptyStateCard(text = "لا توجد عمليات مسجلة حتى الآن.")
            }
        } else {
            items(state.auditLogs, key = { it.id }) { log ->
                val isCancel = log.action == "CANCEL_GIFT"
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PanelNavy),
                    border = BorderStroke(1.dp, PanelStroke)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isCancel) "إلغاء هدية" else "إرسال هدية",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isCancel) RubyRed else EmeraldBright
                            )
                            Text(
                                text = formatTime(log.createdAtMillis),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "اللاعب: ${log.targetName.ifBlank { log.targetUid }}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${formatCount(log.coins)} عملة  •  ${formatCount(log.gems)} جوهرة",
                            style = MaterialTheme.typography.bodySmall,
                            color = GoldBright,
                            fontWeight = FontWeight.Bold
                        )
                        if (log.note.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = log.note,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = PanelNavy),
        border = BorderStroke(1.dp, PanelStroke)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = GoldBright
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun EmptyStateCard(text: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PanelNavy),
        border = BorderStroke(1.dp, PanelStroke)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ownerFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = GoldBright,
    unfocusedBorderColor = PanelStroke,
    focusedLabelColor = GoldBright,
    unfocusedLabelColor = TextSecondary,
    cursorColor = GoldBright,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedContainerColor = PanelElevated,
    unfocusedContainerColor = PanelElevated
)
