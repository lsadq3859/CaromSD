package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.i18n.UiStrings
import com.example.data.remote.LanDiscoveredRoom
import com.example.data.remote.LanSessionState
import com.example.data.remote.LanStatus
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

private fun lanModeLabel(modeKey: String, isRtl: Boolean): String = when (modeKey) {
    "CARROM_CLASSIC" -> if (isRtl) "كيرم" else "Carrom"
    "POOL_9BALL" -> if (isRtl) "بلياردو 9" else "9-Ball"
    else -> if (isRtl) "بلياردو 8" else "8-Ball"
}

private fun lanErrorArabic(raw: String?, isRtl: Boolean): String? {
    if (raw.isNullOrBlank()) return null
    return when (raw) {
        "INVALID_IP" -> if (isRtl) "اكتب عنوان الشبكة بشكل صحيح مثل 192.168.43.1" else "Enter a valid IP like 192.168.43.1"
        "INVALID_CODE" -> if (isRtl) "رمز الغرفة يجب أن يكون 4 أرقام مطابقة للمضيف" else "Room PIN must match host's 4 digits"
        "NO_RESPONSE", "CONNECT_FAILED" -> if (isRtl) "تعذّر الاتصال. تأكد أن الهاتفين على نفس الشبكة أو نقطة الاتصال" else "Could not connect. Ensure both phones share the same Wi-Fi/hotspot"
        else -> if (isRtl) "تعذّر إنشاء أو الانضمام إلى الغرفة المحلية" else "Local room error: $raw"
    }
}

@Composable
fun LocalLanMultiplayerCard(
    lanState: LanSessionState,
    strings: UiStrings,
    onHostRoom: (gameModeKey: String) -> Unit,
    onJoinDiscovered: (LanDiscoveredRoom) -> Unit,
    onJoinManual: (hostIp: String, roomCode: String) -> Unit,
    onCancelSession: () -> Unit,
    onRefreshScan: () -> Unit
) {
    var selectedMode by remember { mutableStateOf("POOL_8BALL") }
    var showManualJoin by remember { mutableStateOf(false) }
    var manualIp by remember { mutableStateOf("") }
    var manualPin by remember { mutableStateOf("") }

    val isRtl = strings.isRtl
    val errorText = lanErrorArabic(lanState.errorMessage, isRtl)

    LuxuryCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(EmeraldBright.copy(alpha = 0.16f))
                            .border(1.dp, EmeraldBright, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.WifiTethering,
                            contentDescription = null,
                            tint = EmeraldBright,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (isRtl) "اللعب مع الأصدقاء محليا" else "Play with Friends (Local Wi-Fi)",
                            color = EmeraldBright,
                            fontFamily = CairoFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = if (isRtl) "بدون إنترنت أو حساب — عبر نفس الشبكة أو نقطة الاتصال" else "No account or cloud needed — same Wi-Fi or hotspot",
                            color = MutedBlueText,
                            fontFamily = CairoFont,
                            fontSize = 11.sp
                        )
                    }
                }
                IconButton(
                    onClick = onRefreshScan,
                    modifier = Modifier.testTag("lan_refresh_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = if (isRtl) "تحديث الغرف القريبة" else "Refresh nearby rooms",
                        tint = GemCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Hosting / Waiting state
            if (lanState.status == LanStatus.HOSTING_WAITING) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(EmeraldBright.copy(alpha = 0.12f))
                        .border(1.5.dp, EmeraldBright, RoundedCornerShape(14.dp))
                        .padding(14.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(
                                color = EmeraldBright,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isRtl) "في انتظار انضمام صديقك..." else "Waiting for your friend to join...",
                                color = IvoryText,
                                fontFamily = CairoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                        Text(
                            text = lanState.roomCode ?: "----",
                            color = GoldBright,
                            fontFamily = RajdhaniFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 32.sp,
                            letterSpacing = 6.sp,
                            modifier = Modifier.testTag("lan_room_code_text")
                        )
                        Text(
                            text = if (isRtl) "عنوان الشبكة: ${lanState.hostIp ?: ""}" else "Host IP: ${lanState.hostIp ?: ""}",
                            color = GemCyan,
                            fontFamily = RajdhaniFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Text(
                            text = if (isRtl) "الطور: ${lanModeLabel(lanState.gameMode, true)}" else "Mode: ${lanModeLabel(lanState.gameMode, false)}",
                            color = MutedBlueText,
                            fontFamily = CairoFont,
                            fontSize = 12.sp
                        )
                        GoldenActionButton(
                            text = if (isRtl) "إلغاء الغرفة" else "Cancel Room",
                            leadingIcon = Icons.Default.Close,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "lan_cancel_button",
                            onClick = onCancelSession
                        )
                    }
                }
            } else if (lanState.status == LanStatus.CONNECTING) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ArenaPanelMid)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(color = GemCyan, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = if (isRtl) "جارٍ الاتصال بالغرفة..." else "Connecting to room...",
                        color = IvoryText,
                        fontFamily = CairoFont,
                        fontSize = 13.sp
                    )
                }
            } else {
                // Mode selector (Carrom / 8-Ball / 9-Ball)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("CARROM_CLASSIC", "POOL_8BALL", "POOL_9BALL").forEach { modeKey ->
                        val active = selectedMode == modeKey
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) GoldPrimary else ArenaVoid)
                                .border(1.dp, if (active) GoldBright else GoldPrimary.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                .clickable { selectedMode = modeKey }
                                .testTag("lan_mode_$modeKey"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = lanModeLabel(modeKey, isRtl),
                                color = if (active) ArenaVoid else IvoryText,
                                fontFamily = CairoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                // Create local room button
                GoldenActionButton(
                    text = if (isRtl) "إنشاء غرفة محلية" else "Create Local Room",
                    leadingIcon = Icons.Default.WifiTethering,
                    isGreen = true,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "lan_create_room_button",
                    onClick = { onHostRoom(selectedMode) }
                )

                // Discovered rooms on same Wi-Fi/hotspot
                if (lanState.discoveredRooms.isNotEmpty()) {
                    Text(
                        text = if (isRtl) "غرف قريبة على نفس الشبكة (${lanState.discoveredRooms.size})" else "Nearby Rooms (${lanState.discoveredRooms.size})",
                        color = GemCyan,
                        fontFamily = CairoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    lanState.discoveredRooms.forEach { room ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ArenaVoid.copy(alpha = 0.78f))
                                .border(1.dp, GemCyan.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Wifi,
                                    contentDescription = null,
                                    tint = EmeraldBright,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "${room.hostName} • ${room.roomCode}",
                                        color = IvoryText,
                                        fontFamily = CairoFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = "${lanModeLabel(room.gameMode, isRtl)} • Lv.${room.hostLevel}",
                                        color = MutedBlueText,
                                        fontFamily = CairoFont,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            GoldenActionButton(
                                text = strings.enter,
                                leadingIcon = Icons.Default.PlayArrow,
                                isGreen = true,
                                testTag = "lan_join_${room.roomCode}",
                                onClick = { onJoinDiscovered(room) }
                            )
                        }
                    }
                } else {
                    Text(
                        text = if (isRtl) "افتح نقطة اتصال أو شبّك الهاتفين بنفس الشبكة، ثم ينشئ أحدكم غرفة وتظهر هنا تلقائيا." else "Connect both phones to the same Wi-Fi or hotspot. Rooms created nearby appear here automatically.",
                        color = MutedBlueText,
                        fontFamily = CairoFont,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Manual IP + PIN fallback toggle (useful on phone hotspots that restrict broadcast)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ArenaPanelMid.copy(alpha = 0.65f))
                        .border(1.dp, GoldPrimary.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                        .clickable { showManualJoin = !showManualJoin }
                        .testTag("lan_toggle_manual_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isRtl) {
                            if (showManualJoin) "إخفاء الإدخال اليدوي" else "لم تظهر الغرفة؟ انضم برقم الشبكة والرمز"
                        } else {
                            if (showManualJoin) "Hide Manual Join" else "Room not visible? Join by IP & PIN"
                        },
                        color = GoldBright,
                        fontFamily = CairoFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }

                AnimatedVisibility(visible = showManualJoin) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = manualIp,
                                onValueChange = { if (it.length <= 15) manualIp = it.trim() },
                                label = {
                                    Text(
                                        text = if (isRtl) "عنوان الشبكة" else "Host IP",
                                        fontFamily = CairoFont,
                                        fontSize = 11.sp
                                    )
                                },
                                placeholder = { Text("192.168.43.1", fontSize = 11.sp, color = MutedBlueText) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = GemCyan,
                                    unfocusedBorderColor = GoldPrimary.copy(alpha = 0.45f),
                                    focusedTextColor = IvoryText,
                                    unfocusedTextColor = IvoryText
                                ),
                                modifier = Modifier.weight(1.45f).testTag("lan_manual_ip_input")
                            )
                            OutlinedTextField(
                                value = manualPin,
                                onValueChange = { input ->
                                    val digits = input.filter { it.isDigit() }.take(4)
                                    manualPin = digits
                                },
                                label = {
                                    Text(
                                        text = if (isRtl) "الرمز" else "PIN",
                                        fontFamily = CairoFont,
                                        fontSize = 11.sp
                                    )
                                },
                                placeholder = { Text("1234", fontSize = 11.sp, color = MutedBlueText) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = GemCyan,
                                    unfocusedBorderColor = GoldPrimary.copy(alpha = 0.45f),
                                    focusedTextColor = IvoryText,
                                    unfocusedTextColor = IvoryText
                                ),
                                modifier = Modifier.weight(1f).testTag("lan_manual_pin_input")
                            )
                        }
                        GoldenActionButton(
                            text = if (isRtl) "انضمام يدوي" else "Join Manually",
                            leadingIcon = Icons.Default.PlayArrow,
                            isGreen = true,
                            enabled = manualIp.isNotBlank() && manualPin.length == 4,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "lan_manual_join_button",
                            onClick = { onJoinManual(manualIp, manualPin) }
                        )
                    }
                }
            }

            // Friendly error banner if any
            errorText?.let { msg ->
                Text(
                    text = msg,
                    color = RubyRed,
                    fontFamily = CairoFont,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
