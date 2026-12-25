package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.core.ads.AdConfig
import com.example.core.ads.AdManager
import com.example.core.ads.AdPlacement
import com.example.ui.theme.ArenaVoid
import com.example.ui.theme.CairoFont
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.MutedBlueText
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView

/**
 * Official Google AdMob Banner container for Menus & Shop ONLY.
 * Never mounted on active match screens or online multiplayer screens.
 */
@Composable
fun AdBannerSlot(
    placement: AdPlacement,
    enabled: Boolean,
    adManager: AdManager,
    isRtl: Boolean,
    onImpression: (AdPlacement) -> Unit,
    onClick: (AdPlacement) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!enabled) return
    val isPreview = LocalInspectionMode.current
    if (isPreview) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(ArenaVoid.copy(alpha = 0.85f))
                .border(1.dp, GoldPrimary.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                .testTag("ad_banner_${placement.key}"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isRtl) "إعلان اختباري • AdMob Test Banner" else "AdMob Test Banner",
                color = MutedBlueText,
                fontFamily = CairoFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp
            )
        }
        return
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val adView = remember(placement) {
        try {
            AdView(context).apply {
                setAdSize(AdSize.BANNER)
                adUnitId = AdConfig.TEST_BANNER_ID
                adListener = object : AdListener() {
                    override fun onAdImpression() {
                        onImpression(placement)
                    }

                    override fun onAdClicked() {
                        // Analytics only — zero currency reward
                        onClick(placement)
                    }
                }
                loadAd(adManager.buildAdRequest())
            }
        } catch (_: Exception) {
            null
        }
    }

    DisposableEffect(lifecycleOwner, adView) {
        if (adView == null) return@DisposableEffect onDispose {}
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> adView.resume()
                Lifecycle.Event.ON_PAUSE -> adView.pause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            adView.destroy()
        }
    }

    if (adView != null) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(54.dp)
                .background(ArenaVoid.copy(alpha = 0.92f))
                .padding(vertical = 2.dp)
                .testTag("ad_banner_${placement.key}"),
            contentAlignment = Alignment.Center
        ) {
            AndroidView(factory = { adView })
        }
    }
}
