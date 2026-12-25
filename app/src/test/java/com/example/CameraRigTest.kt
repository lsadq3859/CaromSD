package com.example

import com.example.ui.components.CameraPreset
import com.example.ui.components.TableCameraRig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraRigTest {

    @Test
    fun orbitWrapsYaw360AndClampsPitch() {
        val rig = TableCameraRig()
        rig.orbitBy(dx = -500f, dy = -2000f, sensitivity = 1.0f)
        assertTrue("Yaw should stay wrapped in [0, 360)", rig.targetYaw >= 0f && rig.targetYaw < 360f)
        assertEquals(52f, rig.targetPitch, 0.001f)

        rig.orbitBy(dx = 1000f, dy = 4000f, sensitivity = 1.0f)
        assertTrue("Yaw should stay wrapped in [0, 360)", rig.targetYaw >= 0f && rig.targetYaw < 360f)
        assertEquals(0f, rig.targetPitch, 0.001f)
    }

    @Test
    fun zoomClampsWithinSafeBounds() {
        val rig = TableCameraRig()
        rig.zoomBy(10f)
        assertEquals(2.35f, rig.targetZoom, 0.001f)

        rig.zoomBy(0.05f)
        assertEquals(0.75f, rig.targetZoom, 0.001f)
    }

    @Test
    fun lockPreventsOrbitAndZoom() {
        val rig = TableCameraRig(CameraPreset.SIDE)
        rig.isLocked = true
        val startYaw = rig.targetYaw
        val startPitch = rig.targetPitch
        val startZoom = rig.targetZoom

        rig.orbitBy(dx = 250f, dy = -120f, sensitivity = 1.5f)
        rig.zoomBy(1.8f)

        assertEquals(startYaw, rig.targetYaw, 0.001f)
        assertEquals(startPitch, rig.targetPitch, 0.001f)
        assertEquals(startZoom, rig.targetZoom, 0.001f)
    }

    @Test
    fun presetsAndResetRestoreExactAngles() {
        val rig = TableCameraRig()
        rig.applyPreset(CameraPreset.FREE_3D)
        assertEquals(CameraPreset.FREE_3D.pitch, rig.targetPitch, 0.001f)
        assertEquals(CameraPreset.FREE_3D.zoom, rig.targetZoom, 0.001f)

        rig.reset()
        assertEquals(CameraPreset.TOP, rig.activePreset)
        assertEquals(0f, rig.targetYaw, 0.001f)
        assertEquals(0f, rig.targetPitch, 0.001f)
        assertEquals(1.0f, rig.targetZoom, 0.001f)
    }
}
