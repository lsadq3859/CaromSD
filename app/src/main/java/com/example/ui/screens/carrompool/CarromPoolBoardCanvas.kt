package com.example.ui.screens.carrompool

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import com.example.game.carrompool.CP_BASELINE_MAX
import com.example.game.carrompool.CP_BASELINE_MIN
import com.example.game.carrompool.CP_BOARD_SIZE
import com.example.game.carrompool.CP_INNER_MARGIN
import com.example.game.carrompool.CP_OPPONENT_BASELINE_Y
import com.example.game.carrompool.CP_PLAYER_BASELINE_Y
import com.example.game.carrompool.CP_POCKET_RADIUS
import com.example.game.carrompool.CP_SIDE_LEFT_X
import com.example.game.carrompool.CP_SIDE_RIGHT_X
import com.example.game.carrompool.CP_STRIKER_RADIUS
import com.example.game.carrompool.CarromPoolEngine
import com.example.game.carrompool.CarromPoolTheme
import com.example.game.carrompool.CpArrowStyle
import com.example.game.carrompool.CpCenterOrnament
import com.example.game.carrompool.CpDisc
import com.example.game.carrompool.CpDiscType
import com.example.game.carrompool.CpFrameStyle
import com.example.game.carrompool.CpMatchState
import com.example.game.carrompool.CpStrikerDesign
import com.example.game.carrompool.CpVisualParticle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CarromPoolBoardCanvas(
    state: CpMatchState,
    theme: CarromPoolTheme,
    isAiming: Boolean,
    aimAngle: Float,
    aimPower: Float,
    aimGuideEnabled: Boolean,
    trailPoints: List<Offset>,
    particles: List<CpVisualParticle>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val s = size.minDimension / CP_BOARD_SIZE
        val ox = (size.width - CP_BOARD_SIZE * s) / 2f
        val oy = (size.height - CP_BOARD_SIZE * s) / 2f

        fun tx(x: Float) = ox + x * s
        fun ty(y: Float) = oy + y * s

        val boardPx = CP_BOARD_SIZE * s
        val m = CP_INNER_MARGIN * s
        val innerPx = boardPx - m * 2f

        // 1. Deep drop shadow beneath table
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.56f),
            topLeft = Offset(ox + 2f * s, oy + 18f * s),
            size = Size(boardPx, boardPx),
            cornerRadius = CornerRadius(48f * s, 48f * s)
        )

        // 2. Outer themed frame & corner caps
        drawThemedFrame(ox, oy, boardPx, s, theme)

        // 3. Recessed playing wood surface with realistic horizontal grain & lighting
        val innerPath = Path().apply {
            addRoundRect(
                androidx.compose.ui.geometry.RoundRect(
                    left = ox + m,
                    top = oy + m,
                    right = ox + m + innerPx,
                    bottom = oy + m + innerPx,
                    cornerRadius = CornerRadius(24f * s, 24f * s)
                )
            )
        }
        drawRoundRect(
            brush = Brush.radialGradient(
                colors = listOf(theme.woodLight, theme.woodMid, theme.woodDark),
                center = Offset(tx(460f), ty(420f)),
                radius = innerPx * 0.85f
            ),
            topLeft = Offset(ox + m, oy + m),
            size = Size(innerPx, innerPx),
            cornerRadius = CornerRadius(24f * s, 24f * s)
        )
        clipPath(innerPath) {
            for (g in 0 until 36) {
                val gy = oy + m + (g + 0.5f) * (innerPx / 36f)
                val alpha = if (g % 3 == 0) 0.10f else if (g % 2 == 0) 0.055f else 0.03f
                drawLine(
                    color = theme.woodGrain.copy(alpha = alpha),
                    start = Offset(ox + m, gy),
                    end = Offset(ox + m + innerPx, gy),
                    strokeWidth = (if (g % 4 == 0) 3.4f else 1.8f) * s
                )
            }
            // Subtle inner bevel shadows from all 4 cushion walls
            drawRect(
                brush = Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.28f), Color.Transparent)),
                topLeft = Offset(ox + m, oy + m),
                size = Size(innerPx, 28f * s)
            )
            drawRect(
                brush = Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.22f), Color.Transparent)),
                topLeft = Offset(ox + m, oy + m),
                size = Size(24f * s, innerPx)
            )
            drawRect(
                brush = Brush.horizontalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.20f))),
                topLeft = Offset(ox + m + innerPx - 24f * s, oy + m),
                size = Size(24f * s, innerPx)
            )
            drawRect(
                brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.18f))),
                topLeft = Offset(ox + m, oy + m + innerPx - 24f * s),
                size = Size(innerPx, 24f * s)
            )
        }

        // 4. Center ornamental medallion (theme-matched)
        drawCenterOrnament(tx(500f), ty(500f), s, theme)

        // 5. All 4 baseline tracks with filled end-circles
        drawAllBaselines(ox, oy, s, theme)

        // 6. Diagonal corner guide arrows
        drawCornerArrows(ox, oy, s, theme)

        // 7. Four recessed black corner pockets
        CarromPoolEngine.pockets.forEach { (px, py) ->
            val pcx = tx(px)
            val pcy = ty(py)
            val pr = CP_POCKET_RADIUS * s
            drawCircle(theme.pocketRingColor.copy(alpha = 0.9f), pr + 5f * s, Offset(pcx, pcy))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF000000), Color(0xFF08080A), Color(0xFF1F1C18)),
                    center = Offset(pcx - pr * 0.12f, pcy - pr * 0.12f),
                    radius = pr * 1.15f
                ),
                radius = pr,
                center = Offset(pcx, pcy)
            )
        }

        // 8. Soft borax powder trail behind fast striker
        trailPoints.forEachIndexed { idx, pt ->
            val frac = (idx + 1f) / trailPoints.size.coerceAtLeast(1)
            drawCircle(
                color = Color.White.copy(alpha = frac * 0.36f),
                radius = (4f + frac * 10f) * s,
                center = Offset(tx(pt.x), ty(pt.y))
            )
        }

        // 9. Aim guide prediction ray + ghost striker + wall bounce preview
        if (isAiming && aimPower >= 0.05f && aimGuideEnabled && state.isPlayerTurn && !state.isMoving) {
            val striker = state.discs.firstOrNull { it.type == CpDiscType.STRIKER && !it.pocketed }
            if (striker != null) {
                val pred = CarromPoolEngine.predictAim(state, aimAngle)
                val dash = PathEffect.dashPathEffect(floatArrayOf(12f * s, 9f * s), 0f)
                val startO = Offset(tx(striker.x), ty(striker.y))
                val endO = Offset(tx(pred.strikerEndX), ty(pred.strikerEndY))

                // Subtle pullback arrow line opposite aim direction
                val backLen = (48f + aimPower * 90f) * s
                drawLine(
                    color = Color(0xFFFFE082).copy(alpha = 0.85f),
                    start = startO,
                    end = Offset(
                        startO.x - cos(aimAngle) * backLen,
                        startO.y - sin(aimAngle) * backLen
                    ),
                    strokeWidth = 6f * s,
                    cap = StrokeCap.Round
                )

                // Forward prediction ray
                drawLine(
                    color = Color.White.copy(alpha = 0.92f),
                    start = startO,
                    end = endO,
                    strokeWidth = 4.5f * s,
                    pathEffect = dash,
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.72f),
                    radius = CP_STRIKER_RADIUS * s * 0.92f,
                    center = endO,
                    style = Stroke(width = 3f * s)
                )

                if (pred.targetDiscId != null) {
                    val len = 135f * s
                    drawLine(
                        color = Color(0xFFFFD54F),
                        start = endO,
                        end = Offset(endO.x + pred.targetDirX * len, endO.y + pred.targetDirY * len),
                        strokeWidth = 5f * s,
                        cap = StrokeCap.Round
                    )
                } else {
                    val len = 120f * s
                    drawLine(
                        color = Color.White.copy(alpha = 0.55f),
                        start = endO,
                        end = Offset(endO.x + pred.bounceDirX * len, endO.y + pred.bounceDirY * len),
                        strokeWidth = 3.2f * s,
                        pathEffect = dash,
                        cap = StrokeCap.Round
                    )
                }

                // Expanding power ring around striker
                val ringColor = when {
                    aimPower > 0.78f -> Color(0xFFFF5252)
                    aimPower > 0.45f -> Color(0xFFFFCA28)
                    else -> Color(0xFF69F0AE)
                }
                drawCircle(
                    color = ringColor.copy(alpha = 0.75f),
                    radius = (CP_STRIKER_RADIUS + 14f + aimPower * 44f) * s,
                    center = startO,
                    style = Stroke(width = 4.5f * s)
                )
            }
        }

        // 10. All active discs (White, Black, Red Queen, Striker)
        state.discs.forEach { d ->
            if (d.pocketed) return@forEach
            val dx = tx(d.x)
            val dy = ty(d.y)
            val r = d.radius * s

            // Grounded contact shadow
            drawCircle(
                color = Color.Black.copy(alpha = 0.40f),
                radius = r * 1.05f,
                center = Offset(dx + 3.5f * s, dy + 6.5f * s)
            )
            when (d.type) {
                CpDiscType.WHITE -> drawWhiteDisc(dx, dy, r)
                CpDiscType.BLACK -> drawBlackDisc(dx, dy, r)
                CpDiscType.QUEEN -> drawQueenDisc(dx, dy, r)
                CpDiscType.STRIKER -> {
                    // Golden halo glow when ready to shoot, red warning ring if overlapping
                    if (state.isPlayerTurn && !state.isMoving && !state.gameOver) {
                        val glow = if (state.strikerValidPos) Color(0xFFFFDF6B) else Color(0xFFFF3D3D)
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(glow.copy(alpha = 0.72f), glow.copy(alpha = 0.20f), Color.Transparent),
                                center = Offset(dx, dy),
                                radius = r * 1.75f
                            ),
                            radius = r * 1.75f,
                            center = Offset(dx, dy)
                        )
                    }
                    drawStrikerGraphic(
                        cx = dx,
                        cy = dy,
                        r = r,
                        design = theme.strikerDesign,
                        invalid = !state.strikerValidPos
                    )
                }
            }
        }

        // 11. Pocket sparkle burst particles
        particles.forEach { p ->
            drawCircle(
                color = Color(p.colorHex).copy(alpha = p.life.coerceIn(0f, 1f)),
                radius = p.radius * s * p.life.coerceIn(0.25f, 1f),
                center = Offset(tx(p.x), ty(p.y))
            )
        }
    }
}

private fun DrawScope.drawThemedFrame(ox: Float, oy: Float, boardPx: Float, s: Float, theme: CarromPoolTheme) {
    val cornerR = 46f * s
    when (theme.frameStyle) {
        CpFrameStyle.TRICOLOR_SPORT -> {
            // Red theme segmented sporty border (blue/gold/red/white stripes)
            drawRoundRect(
                color = Color(0xFF420A0D),
                topLeft = Offset(ox, oy),
                size = Size(boardPx, boardPx),
                cornerRadius = CornerRadius(cornerR, cornerR)
            )
            val railW = 48f * s
            val segs = listOf(Color(0xFF29B6F6), Color(0xFFFFFFFF), Color(0xFFFFCA28), Color(0xFFE53935), Color(0xFFFFFFFF), Color(0xFF29B6F6))
            val segLen = boardPx / segs.size
            segs.forEachIndexed { i, c ->
                val p = i * segLen
                // Top & bottom
                drawRect(c, Offset(ox + p, oy), Size(segLen + 1f, railW))
                drawRect(c, Offset(ox + boardPx - p - segLen, oy + boardPx - railW), Size(segLen + 1f, railW))
                // Left & right
                drawRect(c, Offset(ox, oy + p), Size(railW, segLen + 1f))
                drawRect(c, Offset(ox + boardPx - railW, oy + boardPx - p - segLen), Size(railW, segLen + 1f))
            }
            // Crisp cyan rounded outer border line
            drawRoundRect(
                color = Color(0xFF81D4FA),
                topLeft = Offset(ox + 3f * s, oy + 3f * s),
                size = Size(boardPx - 6f * s, boardPx - 6f * s),
                cornerRadius = CornerRadius(cornerR, cornerR),
                style = Stroke(width = 7f * s)
            )
        }

        CpFrameStyle.BEVELED_SKY_GOLD -> {
            drawRoundRect(
                brush = Brush.linearGradient(
                    listOf(Color(0xFFF6E7BE), Color(0xFF3FA1F2), Color(0xFF1A5EC2), Color(0xFFEED394)),
                    start = Offset(ox, oy),
                    end = Offset(ox + boardPx, oy + boardPx)
                ),
                topLeft = Offset(ox, oy),
                size = Size(boardPx, boardPx),
                cornerRadius = CornerRadius(cornerR, cornerR)
            )
            drawRoundRect(
                color = Color(0xFF0A2454),
                topLeft = Offset(ox + 18f * s, oy + 18f * s),
                size = Size(boardPx - 36f * s, boardPx - 36f * s),
                cornerRadius = CornerRadius(34f * s, 34f * s),
                style = Stroke(width = 16f * s)
            )
        }

        CpFrameStyle.GOLD_CAPS_DARK_RAIL,
        CpFrameStyle.GOLD_CAPS_TEAL_RAIL,
        CpFrameStyle.IMPERIAL_BRONZE_GOLD -> {
            drawRoundRect(
                brush = Brush.linearGradient(
                    listOf(theme.frameAccent, theme.frameOuter, theme.frameInnerShadow),
                    start = Offset(ox, oy),
                    end = Offset(ox + boardPx, oy + boardPx)
                ),
                topLeft = Offset(ox, oy),
                size = Size(boardPx, boardPx),
                cornerRadius = CornerRadius(cornerR, cornerR)
            )
            // Bright corner caps matching Purple & Emerald reference images!
            val capR = 148f * s
            val corners = listOf(
                Offset(ox, oy),
                Offset(ox + boardPx - capR, oy),
                Offset(ox, oy + boardPx - capR),
                Offset(ox + boardPx - capR, oy + boardPx - capR)
            )
            corners.forEach { topLeft ->
                drawRoundRect(
                    brush = Brush.linearGradient(listOf(theme.frameCornerCap, Color(0xFFE6A200))),
                    topLeft = topLeft,
                    size = Size(capR, capR),
                    cornerRadius = CornerRadius(cornerR, cornerR)
                )
            }
            // Mid-rail brass accent plates for subtle polished realism
            val plateLen = 190f * s
            val plateThick = 16f * s
            drawRoundRect(theme.frameCornerCap.copy(alpha = 0.9f), Offset(ox + (boardPx - plateLen) / 2f, oy + 2f * s), Size(plateLen, plateThick), CornerRadius(8f * s, 8f * s))
            drawRoundRect(theme.frameCornerCap.copy(alpha = 0.9f), Offset(ox + (boardPx - plateLen) / 2f, oy + boardPx - plateThick - 2f * s), Size(plateLen, plateThick), CornerRadius(8f * s, 8f * s))
            drawRoundRect(theme.frameCornerCap.copy(alpha = 0.9f), Offset(ox + 2f * s, oy + (boardPx - plateLen) / 2f), Size(plateThick, plateLen), CornerRadius(8f * s, 8f * s))
            drawRoundRect(theme.frameCornerCap.copy(alpha = 0.9f), Offset(ox + boardPx - plateThick - 2f * s, oy + (boardPx - plateLen) / 2f), Size(plateThick, plateLen), CornerRadius(8f * s, 8f * s))
        }
    }

    // Crisp recessed inner lip border around playing surface
    val m = CP_INNER_MARGIN * s
    drawRoundRect(
        color = theme.frameInnerShadow,
        topLeft = Offset(ox + m - 10f * s, oy + m - 10f * s),
        size = Size(boardPx - (m - 10f * s) * 2f, boardPx - (m - 10f * s) * 2f),
        cornerRadius = CornerRadius(28f * s, 28f * s),
        style = Stroke(width = 12f * s)
    )
}

private fun DrawScope.drawAllBaselines(ox: Float, oy: Float, s: Float, theme: CarromPoolTheme) {
    fun tx(x: Float) = ox + x * s
    fun ty(y: Float) = oy + y * s

    val ink = theme.lineInk
    val fill = theme.baselineCircleFill
    val stroke = theme.baselineCircleStroke
    val halfT = 22f * s
    val cr = 22f * s

    // Horizontal baselines (Top & Bottom)
    listOf(CP_OPPONENT_BASELINE_Y, CP_PLAYER_BASELINE_Y).forEach { by ->
        val y = ty(by)
        val x1 = tx(CP_BASELINE_MIN)
        val x2 = tx(CP_BASELINE_MAX)
        drawLine(ink, Offset(x1, y - halfT), Offset(x2, y - halfT), 3.2f * s)
        drawLine(ink, Offset(x1, y + halfT), Offset(x2, y + halfT), 3.2f * s)
        if (theme.arrowStyle == CpArrowStyle.DOT_GUIDE) {
            drawLine(ink.copy(alpha = 0.45f), Offset(x1 + 52f * s, y), Offset(x2 - 52f * s, y), 2f * s)
            drawCircle(ink.copy(alpha = 0.65f), 5.5f * s, Offset(x1 + 52f * s, y))
            drawCircle(ink.copy(alpha = 0.65f), 5.5f * s, Offset(x2 - 52f * s, y))
        }
        listOf(x1, x2).forEach { cx ->
            drawCircle(fill, cr, Offset(cx, y))
            drawCircle(stroke, cr, Offset(cx, y), style = Stroke(3.2f * s))
            drawCircle(Color.White.copy(alpha = 0.35f), cr * 0.72f, Offset(cx, y), style = Stroke(2f * s))
        }
    }

    // Vertical baselines (Left & Right)
    listOf(CP_SIDE_LEFT_X, CP_SIDE_RIGHT_X).forEach { bx ->
        val x = tx(bx)
        val y1 = ty(CP_BASELINE_MIN)
        val y2 = ty(CP_BASELINE_MAX)
        drawLine(ink, Offset(x - halfT, y1), Offset(x - halfT, y2), 3.2f * s)
        drawLine(ink, Offset(x + halfT, y1), Offset(x + halfT, y2), 3.2f * s)
        if (theme.arrowStyle == CpArrowStyle.DOT_GUIDE) {
            drawLine(ink.copy(alpha = 0.45f), Offset(x, y1 + 52f * s), Offset(x, y2 - 52f * s), 2f * s)
            drawCircle(ink.copy(alpha = 0.65f), 5.5f * s, Offset(x, y1 + 52f * s))
            drawCircle(ink.copy(alpha = 0.65f), 5.5f * s, Offset(x, y2 - 52f * s))
        }
        listOf(y1, y2).forEach { cy ->
            drawCircle(fill, cr, Offset(x, cy))
            drawCircle(stroke, cr, Offset(x, cy), style = Stroke(3.2f * s))
            drawCircle(Color.White.copy(alpha = 0.35f), cr * 0.72f, Offset(x, cy), style = Stroke(2f * s))
        }
    }
}

private fun DrawScope.drawCornerArrows(ox: Float, oy: Float, s: Float, theme: CarromPoolTheme) {
    if (theme.arrowStyle == CpArrowStyle.NONE) return
    fun tx(x: Float) = ox + x * s
    fun ty(y: Float) = oy + y * s
    val ink = theme.lineInk.copy(alpha = 0.85f)

    // 4 diagonal axes pointing from inner anchor toward the 4 pockets
    val quads = listOf(
        Pair(Offset(tx(295f), ty(295f)), Offset(tx(142f), ty(142f))),
        Pair(Offset(tx(705f), ty(295f)), Offset(tx(858f), ty(142f))),
        Pair(Offset(tx(295f), ty(705f)), Offset(tx(142f), ty(858f))),
        Pair(Offset(tx(705f), ty(705f)), Offset(tx(858f), ty(858f)))
    )
    quads.forEach { (inner, outer) ->
        drawLine(ink, inner, outer, strokeWidth = 2.8f * s)
        val ang = kotlin.math.atan2(outer.y - inner.y, outer.x - inner.x)
        when (theme.arrowStyle) {
            CpArrowStyle.OUTWARD_THIN -> {
                drawCircle(ink, 24f * s, inner, style = Stroke(2.4f * s))
                drawCircle(ink, 6f * s, inner, style = Stroke(2f * s))
                // Small arrowhead near pocket
                val len = 18f * s
                drawLine(ink, outer, Offset(outer.x - cos(ang - 0.55f) * len, outer.y - sin(ang - 0.55f) * len), 2.6f * s)
                drawLine(ink, outer, Offset(outer.x - cos(ang + 0.55f) * len, outer.y - sin(ang + 0.55f) * len), 2.6f * s)
            }
            CpArrowStyle.INWARD_SPEARHEAD -> {
                // Ornate diamond spearhead near center side
                val p = Path().apply {
                    moveTo(inner.x - cos(ang) * 16f * s, inner.y - sin(ang) * 16f * s)
                    lineTo(inner.x + cos(ang - 1.57f) * 12f * s + cos(ang) * 16f * s, inner.y + sin(ang - 1.57f) * 12f * s + sin(ang) * 16f * s)
                    lineTo(inner.x + cos(ang) * 44f * s, inner.y + sin(ang) * 44f * s)
                    lineTo(inner.x + cos(ang + 1.57f) * 12f * s + cos(ang) * 16f * s, inner.y + sin(ang + 1.57f) * 12f * s + sin(ang) * 16f * s)
                    close()
                }
                drawPath(p, ink, style = Stroke(2.4f * s))
                drawCircle(ink, 6f * s, outer)
            }
            CpArrowStyle.DOT_GUIDE -> {
                drawCircle(theme.baselineCircleFill.copy(alpha = 0.85f), 7f * s, inner)
                drawCircle(theme.baselineCircleFill.copy(alpha = 0.85f), 7f * s, outer)
            }
            CpArrowStyle.ROYAL_DIAMOND -> {
                drawCircle(ink, 18f * s, inner, style = Stroke(2.6f * s))
                drawCircle(theme.baselineCircleFill, 7f * s, inner)
                drawCircle(ink, 6f * s, outer)
            }
            CpArrowStyle.NONE -> Unit
        }
    }
}

private fun DrawScope.drawCenterOrnament(cx: Float, cy: Float, s: Float, theme: CarromPoolTheme) {
    val ink = theme.lineInk
    when (theme.centerOrnament) {
        CpCenterOrnament.TRIANGLE_RING -> {
            drawCircle(ink.copy(alpha = 0.72f), 156f * s, Offset(cx, cy), style = Stroke(3.5f * s))
            drawCircle(ink.copy(alpha = 0.65f), 122f * s, Offset(cx, cy), style = Stroke(3f * s))
            val n = 16
            for (i in 0 until n) {
                val a0 = (i * 2.0 * PI / n).toFloat()
                val a1 = ((i + 0.5) * 2.0 * PI / n).toFloat()
                val a2 = ((i + 1.0) * 2.0 * PI / n).toFloat()
                val p = Path().apply {
                    moveTo(cx + cos(a0) * 124f * s, cy + sin(a0) * 124f * s)
                    lineTo(cx + cos(a1) * 154f * s, cy + sin(a1) * 154f * s)
                    lineTo(cx + cos(a2) * 124f * s, cy + sin(a2) * 124f * s)
                }
                drawPath(p, ink.copy(alpha = 0.52f), style = Stroke(2.5f * s))
            }
        }
        CpCenterOrnament.LATTICE_WEB -> {
            drawCircle(ink.copy(alpha = 0.8f), 154f * s, Offset(cx, cy), style = Stroke(3.4f * s))
            val pts = (0 until 12).map { i ->
                val a = (i * 2.0 * PI / 12.0).toFloat()
                Offset(cx + cos(a) * 154f * s, cy + sin(a) * 154f * s)
            }
            for (i in 0 until 12) {
                drawLine(ink.copy(alpha = 0.50f), pts[i], pts[(i + 3) % 12], 2.2f * s)
                drawLine(ink.copy(alpha = 0.42f), pts[i], pts[(i + 2) % 12], 1.8f * s)
            }
        }
        CpCenterOrnament.FLORAL_MANDALA -> {
            val petals = 16
            for (i in 0 until petals) {
                val a = (i * 2.0 * PI / petals).toFloat()
                val p = Path().apply {
                    moveTo(cx + cos(a - 0.16f) * 126f * s, cy + sin(a - 0.16f) * 126f * s)
                    quadraticTo(
                        cx + cos(a) * 190f * s,
                        cy + sin(a) * 190f * s,
                        cx + cos(a + 0.16f) * 126f * s,
                        cy + sin(a + 0.16f) * 126f * s
                    )
                }
                drawPath(p, ink.copy(alpha = 0.46f), style = Stroke(2.2f * s))
            }
            drawCircle(ink.copy(alpha = 0.65f), 130f * s, Offset(cx, cy), style = Stroke(2.6f * s))
        }
        CpCenterOrnament.CLEAN_COMPASS -> {
            drawCircle(ink.copy(alpha = 0.72f), 152f * s, Offset(cx, cy), style = Stroke(3.2f * s))
            drawCircle(ink.copy(alpha = 0.48f), 120f * s, Offset(cx, cy), style = Stroke(2f * s))
            for (i in 0 until 4) {
                val a = (i * PI / 2.0).toFloat()
                val tip = Offset(cx + cos(a) * 134f * s, cy + sin(a) * 134f * s)
                val p = Path().apply {
                    moveTo(tip.x, tip.y)
                    lineTo(cx + cos(a - 0.12f) * 116f * s, cy + sin(a - 0.12f) * 116f * s)
                    lineTo(cx + cos(a + 0.12f) * 116f * s, cy + sin(a + 0.12f) * 116f * s)
                    close()
                }
                drawPath(p, ink.copy(alpha = 0.65f))
            }
        }
        CpCenterOrnament.ROYAL_SUNBURST -> {
            drawCircle(ink.copy(alpha = 0.8f), 158f * s, Offset(cx, cy), style = Stroke(3.6f * s))
            for (i in 0 until 12) {
                val a = (i * PI / 6.0).toFloat()
                val p = Path().apply {
                    moveTo(cx + cos(a - 0.12f) * 118f * s, cy + sin(a - 0.12f) * 118f * s)
                    lineTo(cx + cos(a) * 172f * s, cy + sin(a) * 172f * s)
                    lineTo(cx + cos(a + 0.12f) * 118f * s, cy + sin(a + 0.12f) * 118f * s)
                    close()
                }
                drawPath(p, if (i % 2 == 0) ink.copy(alpha = 0.48f) else theme.baselineCircleFill.copy(alpha = 0.25f))
            }
        }
    }
}

fun DrawScope.drawWhiteDisc(cx: Float, cy: Float, r: Float) {
    drawCircle(Color(0xFF8C724D), r, Offset(cx + r * 0.04f, cy + r * 0.085f))
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0xFFFFFFF8), Color(0xFFF3E4C8), Color(0xFFD6B98E), Color(0xFFA7865B)),
            center = Offset(cx - r * 0.28f, cy - r * 0.30f),
            radius = r * 1.48f
        ),
        radius = r * 0.99f,
        center = Offset(cx, cy)
    )
    drawCircle(Color(0xFFFFF8E8).copy(alpha = 0.7f), r * 0.92f, Offset(cx, cy), style = Stroke(width = r * 0.045f))
    drawCircle(Color(0xFF9F825C).copy(alpha = 0.85f), r * 0.76f, Offset(cx, cy), style = Stroke(width = r * 0.085f))
    drawCircle(Color(0xFFFFF4DC).copy(alpha = 0.6f), r * 0.69f, Offset(cx, cy), style = Stroke(width = r * 0.03f))
    drawCircle(Color(0xFFB3956C), r * 0.44f, Offset(cx, cy), style = Stroke(width = r * 0.07f))
    drawCircle(Color(0xFFB8996F), r * 0.13f, Offset(cx, cy))
    drawArc(
        color = Color.White.copy(alpha = 0.74f),
        startAngle = 200f,
        sweepAngle = 70f,
        useCenter = false,
        topLeft = Offset(cx - r * 0.62f, cy - r * 0.62f),
        size = Size(r * 1.24f, r * 1.24f),
        style = Stroke(width = r * 0.095f, cap = StrokeCap.Round)
    )
}

fun DrawScope.drawBlackDisc(cx: Float, cy: Float, r: Float) {
    drawCircle(Color(0xFF050608), r, Offset(cx + r * 0.04f, cy + r * 0.085f))
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0xFF6B7384), Color(0xFF282D38), Color(0xFF13161C), Color(0xFF050608)),
            center = Offset(cx - r * 0.28f, cy - r * 0.30f),
            radius = r * 1.48f
        ),
        radius = r * 0.99f,
        center = Offset(cx, cy)
    )
    drawCircle(Color(0xFF9EA7B8).copy(alpha = 0.52f), r * 0.92f, Offset(cx, cy), style = Stroke(width = r * 0.045f))
    drawCircle(Color(0xFF7B8394).copy(alpha = 0.72f), r * 0.76f, Offset(cx, cy), style = Stroke(width = r * 0.08f))
    drawCircle(Color(0xFF0B0D12).copy(alpha = 0.85f), r * 0.68f, Offset(cx, cy), style = Stroke(width = r * 0.035f))
    drawCircle(Color(0xFF929BAE).copy(alpha = 0.55f), r * 0.44f, Offset(cx, cy), style = Stroke(width = r * 0.06f))
    drawCircle(Color(0xFF6F7788), r * 0.13f, Offset(cx, cy))
    drawArc(
        color = Color.White.copy(alpha = 0.42f),
        startAngle = 200f,
        sweepAngle = 70f,
        useCenter = false,
        topLeft = Offset(cx - r * 0.62f, cy - r * 0.62f),
        size = Size(r * 1.24f, r * 1.24f),
        style = Stroke(width = r * 0.085f, cap = StrokeCap.Round)
    )
}

fun DrawScope.drawQueenDisc(cx: Float, cy: Float, r: Float) {
    drawCircle(Color(0xFF470007), r, Offset(cx + r * 0.04f, cy + r * 0.085f))
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0xFFFF7A8F), Color(0xFFE01F32), Color(0xFFAD0616), Color(0xFF5D0008)),
            center = Offset(cx - r * 0.28f, cy - r * 0.30f),
            radius = r * 1.48f
        ),
        radius = r * 0.99f,
        center = Offset(cx, cy)
    )
    drawCircle(Color(0xFFFFE082), r * 0.92f, Offset(cx, cy), style = Stroke(width = r * 0.05f))
    drawCircle(Color(0xFFFFD54F), r * 0.72f, Offset(cx, cy), style = Stroke(width = r * 0.09f))
    drawCircle(Color(0xFF70000A).copy(alpha = 0.6f), r * 0.64f, Offset(cx, cy), style = Stroke(width = r * 0.03f))
    drawCircle(Color(0xFFFFE082), r * 0.28f, Offset(cx, cy))
    drawCircle(Color(0xFF8A000E), r * 0.13f, Offset(cx, cy))
    drawArc(
        color = Color.White.copy(alpha = 0.68f),
        startAngle = 200f,
        sweepAngle = 70f,
        useCenter = false,
        topLeft = Offset(cx - r * 0.62f, cy - r * 0.62f),
        size = Size(r * 1.24f, r * 1.24f),
        style = Stroke(width = r * 0.095f, cap = StrokeCap.Round)
    )
}

fun DrawScope.drawStrikerGraphic(
    cx: Float,
    cy: Float,
    r: Float,
    design: CpStrikerDesign,
    invalid: Boolean = false
) {
    // Ivory outer shell
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0xFFFFFFFF), Color(0xFFF3EFEA), Color(0xFFD6CEC2)),
            center = Offset(cx - r * 0.2f, cy - r * 0.2f),
            radius = r * 1.35f
        ),
        radius = r,
        center = Offset(cx, cy)
    )
    if (invalid) {
        drawCircle(Color(0xFFE53935), r, Offset(cx, cy), style = Stroke(width = r * 0.14f))
    }

    when (design) {
        CpStrikerDesign.WHITE_RED_STAR -> {
            drawCircle(Color(0xFFB71C1C), r * 0.72f, Offset(cx, cy))
            drawStar(cx, cy, r * 0.56f, r * 0.24f, Color.White)
        }
        CpStrikerDesign.WHITE_SKY_STAR -> {
            drawCircle(Color(0xFF0288D1), r * 0.72f, Offset(cx, cy), style = Stroke(width = r * 0.10f))
            drawStar(cx, cy, r * 0.50f, r * 0.22f, Color(0xFF0288D1))
            drawCircle(Color.White.copy(alpha = 0.4f), r * 0.18f, Offset(cx - r * 0.2f, cy - r * 0.22f))
        }
        CpStrikerDesign.MANDALA_CRIMSON -> {
            drawCircle(Color(0xFF3949AB), r * 0.78f, Offset(cx, cy), style = Stroke(width = r * 0.10f))
            for (i in 0 until 12) {
                val a = (i * PI / 6.0).toFloat()
                drawLine(
                    color = if (i % 2 == 0) Color(0xFFD32F2F) else Color(0xFF303F9F),
                    start = Offset(cx, cy),
                    end = Offset(cx + cos(a) * r * 0.72f, cy + sin(a) * r * 0.72f),
                    strokeWidth = r * 0.08f
                )
            }
            drawCircle(Color(0xFF8E24AA), r * 0.42f, Offset(cx, cy), style = Stroke(width = r * 0.08f))
            drawCircle(Color(0xFFFFC107), r * 0.20f, Offset(cx, cy))
        }
        CpStrikerDesign.LOTUS_GOLD_INDIGO -> {
            drawCircle(Color(0xFF282047), r * 0.80f, Offset(cx, cy))
            for (i in 0 until 12) {
                val a = (i * PI / 6.0).toFloat()
                drawCircle(
                    color = Color(0xFFFFD54F),
                    radius = r * 0.09f,
                    center = Offset(cx + cos(a) * r * 0.62f, cy + sin(a) * r * 0.62f)
                )
            }
            drawStar(cx, cy, r * 0.48f, r * 0.24f, Color(0xFFFFD54F))
            drawCircle(Color(0xFF6A1B9A), r * 0.18f, Offset(cx, cy))
        }
        CpStrikerDesign.IMPERIAL_SUNBURST -> {
            drawCircle(Color(0xFF4A2E07), r * 0.80f, Offset(cx, cy))
            drawStar(cx, cy, r * 0.64f, r * 0.30f, Color(0xFFFFD54F), points = 8)
            drawCircle(Color(0xFFFFF8E1), r * 0.22f, Offset(cx, cy))
        }
    }
    drawCircle(Color.White.copy(alpha = 0.36f), r * 0.22f, Offset(cx - r * 0.28f, cy - r * 0.28f))
}

private fun DrawScope.drawStar(
    cx: Float,
    cy: Float,
    outerR: Float,
    innerR: Float,
    color: Color,
    points: Int = 5
) {
    val path = Path()
    for (i in 0 until points * 2) {
        val rad = if (i % 2 == 0) outerR else innerR
        val angle = -PI / 2.0 + i * (PI / points)
        val x = cx + (cos(angle) * rad).toFloat()
        val y = cy + (sin(angle) * rad).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color)
}
