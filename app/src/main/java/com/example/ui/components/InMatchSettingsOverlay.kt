package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.i18n.UiStrings
import com.example.ui.theme.ArenaPanelMid
import com.example.ui.theme.CairoFont
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.IvoryText
import com.example.ui.theme.RajdhaniFont

/**
 * Shared In-Match Settings & Pause modal used across Classic Carrom, Billiards,
 * and standalone CARROM POOL – DISC GAME.
 *
 * Opening this modal never resets the board, never changes the turn, and never
 * discards disc positions or match scores. All preferences persist immediately.
 */
@Composable
fun InMatchSettingsOverlay(
    title: String,
    strings: UiStrings,
    sfxEnabled: Boolean,
    sfxVolume: Float,
    musicEnabled: Boolean,
    musicVolume: Float,
    vibrationEnabled: Boolean,
    aimGuideEnabled: Boolean? = null,
    cameraSensitivity: Float? = null,
    onSfxChange: (Boolean, Float) -> Unit,
    onMusicChange: (Boolean, Float) -> Unit,
    onVibrationChange: (Boolean) -> Unit,
    onAimGuideChange: ((Boolean) -> Unit)? = null,
    onCameraSensitivityChange: ((Float) -> Unit)? = null,
    onResetCamera: (() -> Unit)? = null,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onExit: () -> Unit,
    extraContent: (@Composable ColumnScope.() -> Unit)? = null
) {
    var localSfxEnabled by remember(sfxEnabled) { mutableStateOf(sfxEnabled) }
    var localSfxVol by remember(sfxVolume) { mutableFloatStateOf(sfxVolume) }
    var localMusicEnabled by remember(musicEnabled) { mutableStateOf(musicEnabled) }
    var localMusicVol by remember(musicVolume) { mutableFloatStateOf(musicVolume) }
    var localVibration by remember(vibrationEnabled) { mutableStateOf(vibrationEnabled) }
    var localAimGuide by remember(aimGuideEnabled) { mutableStateOf(aimGuideEnabled ?: true) }
    var localCamSens by remember(cameraSensitivity) { mutableFloatStateOf(cameraSensitivity ?: 1.0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.76f))
            .clickable(onClick = onResume)
            .testTag("in_match_settings_overlay"),
        contentAlignment = Alignment.Center
    ) {
        LuxuryCard(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .clickable(enabled = false) {}
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Settings, contentDescription = null, tint = GoldBright)
                    Text(
                        text = title,
                        color = GoldBright,
                        fontFamily = CairoFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 19.sp
                    )
                }

                extraContent?.invoke(this)

                HorizontalDivider(color = GoldPrimary.copy(alpha = 0.25f))

                // SFX Toggle + Volume
                SettingsToggleRow(
                    icon = Icons.Default.VolumeUp,
                    label = if (strings.isRtl) "المؤثرات الصوتية" else "Sound Effects",
                    checked = localSfxEnabled,
                    testTag = "inmatch_sfx_toggle",
                    onCheckedChange = {
                        localSfxEnabled = it
                        onSfxChange(it, localSfxVol)
                    }
                )
                if (localSfxEnabled) {
                    CompactVolumeSlider(
                        value = localSfxVol,
                        label = "${(localSfxVol * 100).toInt()}%",
                        testTag = "inmatch_sfx_slider",
                        onChange = {
                            localSfxVol = it
                            onSfxChange(localSfxEnabled, it)
                        }
                    )
                }

                // Music Toggle + Volume
                SettingsToggleRow(
                    icon = Icons.Default.MusicNote,
                    label = if (strings.isRtl) "الموسيقى الخلفية" else "Background Music",
                    checked = localMusicEnabled,
                    testTag = "inmatch_music_toggle",
                    onCheckedChange = {
                        localMusicEnabled = it
                        onMusicChange(it, localMusicVol)
                    }
                )
                if (localMusicEnabled) {
                    CompactVolumeSlider(
                        value = localMusicVol,
                        label = "${(localMusicVol * 100).toInt()}%",
                        testTag = "inmatch_music_slider",
                        onChange = {
                            localMusicVol = it
                            onMusicChange(localMusicEnabled, it)
                        }
                    )
                }

                // Vibration Toggle
                SettingsToggleRow(
                    icon = Icons.Default.Vibration,
                    label = if (strings.isRtl) "الاهتزاز اللمسي" else "Haptic Vibration",
                    checked = localVibration,
                    testTag = "inmatch_vibration_toggle",
                    onCheckedChange = {
                        localVibration = it
                        onVibrationChange(it)
                    }
                )

                // Optional Aim Guide Toggle
                if (aimGuideEnabled != null && onAimGuideChange != null) {
                    SettingsToggleRow(
                        icon = Icons.Default.Settings,
                        label = if (strings.isRtl) "خط إرشاد التصويب" else "Aim Prediction Guide",
                        checked = localAimGuide,
                        testTag = "inmatch_aim_toggle",
                        onCheckedChange = {
                            localAimGuide = it
                            onAimGuideChange(it)
                        }
                    )
                }

                // Optional Camera Sensitivity + Reset
                if (cameraSensitivity != null && onCameraSensitivityChange != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Videocam, contentDescription = null, tint = GoldPrimary)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (strings.isRtl) "حساسية الكاميرا" else "Camera Sensitivity",
                                color = IvoryText,
                                fontFamily = CairoFont,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                        }
                        Text(
                            text = "${"%.1f".format(localCamSens)}x",
                            color = GoldBright,
                            fontFamily = RajdhaniFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                    Slider(
                        value = localCamSens,
                        onValueChange = {
                            localCamSens = it
                            onCameraSensitivityChange(it)
                        },
                        valueRange = 0.4f..2.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = GoldBright,
                            activeTrackColor = GoldPrimary,
                            inactiveTrackColor = ArenaPanelMid
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("inmatch_cam_sensitivity")
                    )
                    if (onResetCamera != null) {
                        GoldenActionButton(
                            text = if (strings.isRtl) "إعادة ضبط الكاميرا" else "Reset Camera",
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "inmatch_cam_reset",
                            onClick = onResetCamera
                        )
                    }
                }

                Spacer(Modifier.height(2.dp))

                GoldenActionButton(
                    text = strings.resume,
                    isGreen = true,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "pause_resume",
                    onClick = onResume
                )
                GoldenActionButton(
                    text = strings.restart,
                    leadingIcon = Icons.Default.Refresh,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "pause_restart",
                    onClick = onRestart
                )
                GoldenActionButton(
                    text = strings.exit,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "pause_exit",
                    onClick = onExit
                )
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = GoldPrimary)
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                color = IvoryText,
                fontFamily = CairoFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = GoldBright,
                checkedTrackColor = EmeraldBright
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun CompactVolumeSlider(
    value: Float,
    label: String,
    testTag: String,
    onChange: (Float) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = GoldBright,
                activeTrackColor = GoldPrimary,
                inactiveTrackColor = ArenaPanelMid
            ),
            modifier = Modifier
                .weight(1f)
                .testTag(testTag)
        )
        Text(
            text = label,
            color = GoldBright,
            fontFamily = RajdhaniFont,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp
        )
    }
}
