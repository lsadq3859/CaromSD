package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ArenaPanelDark
import com.example.ui.theme.ArenaPanelMid
import com.example.ui.theme.ArenaVoid
import com.example.ui.theme.CairoFont
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.GemCyan
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.IvoryText
import com.example.ui.theme.RajdhaniFont

enum class CameraPreset(val labelAr: String, val labelEn: String, val yaw: Float, val pitch: Float, val zoom: Float) {
    TOP("علوي", "Top", 0f, 0f, 1.0f),
    SIDE("جانبي", "Side", 42f, 38f, 1.06f),
    FREE_3D("حر 3D", "3D Free", 0f, 26f, 1.04f)
}

@Stable
class TableCameraRig(
    initialPreset: CameraPreset = CameraPreset.TOP
) {
    var targetYaw by mutableFloatStateOf(initialPreset.yaw)
    var targetPitch by mutableFloatStateOf(initialPreset.pitch)
    var targetZoom by mutableFloatStateOf(initialPreset.zoom)
    var isLocked by mutableStateOf(false)
    var cameraModeActive by mutableStateOf(false) // true = 1-finger orbits camera; false = 1-finger aims
    var activePreset by mutableStateOf(initialPreset)

    fun applyPreset(preset: CameraPreset) {
        activePreset = preset
        targetYaw = preset.yaw
        targetPitch = preset.pitch
        targetZoom = preset.zoom
    }

    fun reset() = applyPreset(CameraPreset.TOP)

    fun orbitBy(dx: Float, dy: Float, sensitivity: Float) {
        if (isLocked) return
        val s = sensitivity.coerceIn(0.3f, 2.2f)
        targetYaw = ((targetYaw + dx * 0.28f * s) % 360f + 360f) % 360f
        targetPitch = (targetPitch - dy * 0.22f * s).coerceIn(0f, 52f)
    }

    fun zoomBy(zoomChange: Float) {
        if (isLocked) return
        targetZoom = (targetZoom * zoomChange).coerceIn(0.75f, 2.35f)
    }
}

@Composable
fun rememberTableCameraRig(initialPreset: CameraPreset = CameraPreset.TOP): TableCameraRig =
    remember { TableCameraRig(initialPreset) }

data class AnimatedCameraValues(val yaw: Float, val pitch: Float, val zoom: Float)

@Composable
fun animateCameraRig(rig: TableCameraRig, reducedMotion: Boolean = false): AnimatedCameraValues {
    if (reducedMotion) return AnimatedCameraValues(rig.targetYaw, rig.targetPitch, rig.targetZoom)
    val yaw by animateFloatAsState(rig.targetYaw, spring(dampingRatio = 0.85f, stiffness = 260f), label = "cam_yaw")
    val pitch by animateFloatAsState(rig.targetPitch, spring(dampingRatio = 0.85f, stiffness = 260f), label = "cam_pitch")
    val zoom by animateFloatAsState(rig.targetZoom, spring(dampingRatio = 0.85f, stiffness = 280f), label = "cam_zoom")
    return AnimatedCameraValues(yaw, pitch, zoom)
}

@Composable
fun TableCameraToolbar(
    rig: TableCameraRig,
    isRtl: Boolean,
    onCameraAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Orbit / Aim Smart Touch Switch
        CamChip(
            label = if (rig.cameraModeActive) (if (isRtl) "كاميرا" else "Orbit") else (if (isRtl) "تصويب" else "Aim"),
            active = rig.cameraModeActive,
            accent = GemCyan,
            icon = Icons.Default.Videocam,
            testTag = "cam_mode_toggle",
            modifier = Modifier.weight(1.1f),
            onClick = {
                rig.cameraModeActive = !rig.cameraModeActive
                onCameraAction()
            }
        )
        CameraPreset.entries.forEach { preset ->
            CamChip(
                label = if (isRtl) preset.labelAr else preset.labelEn,
                active = rig.activePreset == preset,
                accent = GoldBright,
                icon = null,
                testTag = "cam_preset_${preset.name.lowercase()}",
                modifier = Modifier.weight(0.9f),
                onClick = {
                    rig.applyPreset(preset)
                    onCameraAction()
                }
            )
        }
        // Camera Lock toggle
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (rig.isLocked) Color(0xFF4A1A1A) else ArenaPanelDark)
                .border(1.2.dp, if (rig.isLocked) Color(0xFFFF6E6E) else GoldPrimary.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                .clickable { rig.isLocked = !rig.isLocked; onCameraAction() }
                .testTag("cam_lock_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (rig.isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                contentDescription = "Camera Lock",
                tint = if (rig.isLocked) Color(0xFFFF8A8A) else EmeraldBright,
                modifier = Modifier.size(18.dp)
            )
        }
        // Reset Camera button
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(ArenaPanelDark)
                .border(1.2.dp, GoldPrimary.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                .clickable { rig.reset(); onCameraAction() }
                .testTag("cam_reset_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Refresh, contentDescription = "Reset Camera", tint = GoldBright, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun CamChip(
    label: String,
    active: Boolean,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (active) Brush.verticalGradient(listOf(accent.copy(alpha = 0.35f), ArenaPanelMid))
                else Brush.verticalGradient(listOf(ArenaPanelMid.copy(alpha = 0.85f), ArenaVoid))
            )
            .border(1.2.dp, if (active) accent else GoldPrimary.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = if (active) accent else IvoryText, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(3.dp))
            }
            Text(
                text = label,
                color = if (active) accent else IvoryText,
                fontFamily = if (icon != null) CairoFont else RajdhaniFont,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                maxLines = 1
            )
        }
    }
}
