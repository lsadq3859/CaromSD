package com.example.ui.screens.ceramic

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.game.ceramic.CERAMIC_BASELINE_MAX_X
import com.example.game.ceramic.CERAMIC_BASELINE_MIN_X
import com.example.game.ceramic.CERAMIC_BASELINE_Y
import com.example.game.ceramic.CERAMIC_BOARD_SIZE
import com.example.game.ceramic.CERAMIC_FRAME_MARGIN
import com.example.game.ceramic.CERAMIC_OPPONENT_BASELINE_Y
import com.example.game.ceramic.CERAMIC_POCKET_RADIUS
import com.example.game.ceramic.CERAMIC_STRIKER_RADIUS
import com.example.game.ceramic.CeramicCarromEngine
import com.example.game.ceramic.CeramicDiscType
import com.example.game.ceramic.CeramicMatchState
import com.example.game.ceramic.CeramicParticle
import com.example.game.ceramic.CeramicTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Subtle static boric-powder sheen specks so the ceramic board feels authentically dusted & glassy
private val powderSpecks = List(48) { idx ->
    val sx = ((idx * 173 + 91) % 780) + 110f
    val sy = ((idx * 257 + 47) % 780) + 110f
    val r = 1.1f + (idx % 3) * 0.7f
    Triple(sx, sy, r)
}

@Composable
fun CeramicBoardCanvas(
    state: CeramicMatchState,
    theme: CeramicTheme,
    isAiming: Boolean,
    aimAngle: Float,
    aimPower: Float,
    aimGuideEnabled: Boolean,
    trailPoints: List<Offset>,
    particles: List<CeramicParticle>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val boardPx = size.minDimension
        val s = boardPx / CERAMIC_BOARD_SIZE
        val ox = (size.width - boardPx) / 2f
        val oy = (size.height - boardPx) / 2f

        fun tx(x: Float) = ox + x * s
        fun ty(y: Float) = oy + y * s

        val framePx = CERAMIC_FRAME_MARGIN * s
        val innerSize = (CERAMIC_BOARD_SIZE - CERAMIC_FRAME_MARGIN * 2f) * s

        // 1. Heavy drop shadow under wooden ceramic table frame
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.68f),
            topLeft = Offset(ox + 3f, oy + 12f),
            size = Size(boardPx, boardPx),
            cornerRadius = CornerRadius(24f * s, 24f * s)
        )

        // 2. Thick warm polished mahogany/teak wooden outer rails (matches video!)
        drawRoundRect(
            brush = Brush.linearGradient(
                listOf(theme.railHighlight, theme.railMid, theme.railDark),
                start = Offset(ox, oy),
                end = Offset(ox + boardPx, oy + boardPx)
            ),
            topLeft = Offset(ox, oy),
            size = Size(boardPx, boardPx),
            cornerRadius = CornerRadius(22f * s, 22f * s)
        )

        // Subtle beveled top sheen along wooden frame edges
        drawRoundRect(
            color = theme.bracketColor.copy(alpha = 0.68f),
            topLeft = Offset(ox + 6f * s, oy + 6f * s),
            size = Size(boardPx - 12f * s, boardPx - 12f * s),
            cornerRadius = CornerRadius(19f * s, 19f * s),
            style = Stroke(width = 2.6f * s)
        )

        // Metallic corner reinforcement straps (seen at the wooden frame corners in video)
        val strapLen = 78f * s
        val strapStroke = 6f * s
        val corners = listOf(
            Offset(ox + 8f * s, oy + 8f * s) to Pair(1f, 1f),
            Offset(ox + boardPx - 8f * s, oy + 8f * s) to Pair(-1f, 1f),
            Offset(ox + 8f * s, oy + boardPx - 8f * s) to Pair(1f, -1f),
            Offset(ox + boardPx - 8f * s, oy + boardPx - 8f * s) to Pair(-1f, -1f)
        )
        corners.forEach { (pt, dir) ->
            drawLine(theme.bracketColor.copy(alpha = 0.85f), pt, Offset(pt.x + dir.first * strapLen, pt.y), strapStroke, StrokeCap.Round)
            drawLine(theme.bracketColor.copy(alpha = 0.85f), pt, Offset(pt.x, pt.y + dir.second * strapLen), strapStroke, StrokeCap.Round)
        }

        // 3. Recessed glossy dark teal ceramic / glass-like playing slab
        val tileTL = Offset(ox + framePx, oy + framePx)
        drawRoundRect(
            brush = Brush.radialGradient(
                colors = listOf(theme.tileLight, theme.tileMid, theme.tileDark),
                center = Offset(tx(CERAMIC_BOARD_SIZE * 0.44f), ty(CERAMIC_BOARD_SIZE * 0.36f)),
                radius = innerSize * 0.85f
            ),
            topLeft = tileTL,
            size = Size(innerSize, innerSize),
            cornerRadius = CornerRadius(12f * s, 12f * s)
        )

        // Subtle overhead ceramic reflection sheen band (authentic glazed glass reflection!)
        rotate(degrees = -22f, pivot = Offset(tx(500f), ty(500f))) {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.08f),
                        Color.White.copy(alpha = 0.025f),
                        Color.Transparent
                    ),
                    start = Offset(tx(240f), ty(0f)),
                    end = Offset(tx(540f), ty(1000f))
                ),
                topLeft = Offset(tx(220f), ty(80f)),
                size = Size(320f * s, 840f * s)
            )
        }

        // Faint recessed inner cushion shadow cast onto ceramic surface by the thick rails
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.36f),
            topLeft = tileTL,
            size = Size(innerSize, innerSize),
            cornerRadius = CornerRadius(12f * s, 12f * s),
            style = Stroke(width = 14f * s)
        )

        // Fine ceramic boric-powder dusting specks
        powderSpecks.forEach { (px, py, r) ->
            drawCircle(
                color = Color.White.copy(alpha = 0.14f),
                radius = r * s,
                center = Offset(tx(px), ty(py))
            )
        }

        // 4. Crisp white painted geometric markings (matching the reference video!)
        val lineCol = theme.lineColor.copy(alpha = 0.82f)
        val thinLine = 2.6f * s
        val boldLine = 3.6f * s

        // Outer square painted border inside the slab
        drawRoundRect(
            color = lineCol.copy(alpha = 0.45f),
            topLeft = Offset(tx(CERAMIC_FRAME_MARGIN + 22f), ty(CERAMIC_FRAME_MARGIN + 22f)),
            size = Size((CERAMIC_BOARD_SIZE - (CERAMIC_FRAME_MARGIN + 22f) * 2f) * s, (CERAMIC_BOARD_SIZE - (CERAMIC_FRAME_MARGIN + 22f) * 2f) * s),
            cornerRadius = CornerRadius(10f * s, 10f * s),
            style = Stroke(width = 2.0f * s)
        )

        // Center double target circles (crisp Pakistani ceramic board center!)
        val cx = tx(CERAMIC_BOARD_SIZE / 2f)
        val cy = ty(CERAMIC_BOARD_SIZE / 2f)
        drawCircle(lineCol, 128f * s, Offset(cx, cy), style = Stroke(boldLine))
        drawCircle(lineCol.copy(alpha = 0.55f), 116f * s, Offset(cx, cy), style = Stroke(thinLine))
        drawCircle(lineCol, 34f * s, Offset(cx, cy), style = Stroke(boldLine))
        drawCircle(Color(0xFFE53935).copy(alpha = 0.65f), 26f * s, Offset(cx, cy), style = Stroke(2.2f * s))

        // 4 crisp white horizontal/vertical baselines with circular end rings
        val bMin = CERAMIC_BASELINE_MIN_X
        val bMax = CERAMIC_BASELINE_MAX_X
        val bandHalf = 22f
        listOf(CERAMIC_BASELINE_Y, CERAMIC_OPPONENT_BASELINE_Y).forEach { by ->
            drawLine(lineCol, Offset(tx(bMin), ty(by - bandHalf)), Offset(tx(bMax), ty(by - bandHalf)), boldLine)
            drawLine(lineCol, Offset(tx(bMin), ty(by + bandHalf)), Offset(tx(bMax), ty(by + bandHalf)), boldLine)
            // White open end-cap rings (matching video!)
            drawCircle(theme.tileMid, bandHalf * s, Offset(tx(bMin), ty(by)))
            drawCircle(lineCol, bandHalf * s, Offset(tx(bMin), ty(by)), style = Stroke(boldLine))
            drawCircle(Color(0xFFE53935).copy(alpha = 0.85f), (bandHalf * 0.44f) * s, Offset(tx(bMin), ty(by)))
            drawCircle(theme.tileMid, bandHalf * s, Offset(tx(bMax), ty(by)))
            drawCircle(lineCol, bandHalf * s, Offset(tx(bMax), ty(by)), style = Stroke(boldLine))
            drawCircle(Color(0xFFE53935).copy(alpha = 0.85f), (bandHalf * 0.44f) * s, Offset(tx(bMax), ty(by)))
        }
        // Subtle vertical side lines for authentic symmetrical Pakistani table look
        listOf(CERAMIC_OPPONENT_BASELINE_Y, CERAMIC_BASELINE_Y).forEach { bx ->
            drawLine(lineCol.copy(alpha = 0.55f), Offset(tx(bx - bandHalf), ty(bMin)), Offset(tx(bx - bandHalf), ty(bMax)), thinLine)
            drawLine(lineCol.copy(alpha = 0.55f), Offset(tx(bx + bandHalf), ty(bMin)), Offset(tx(bx + bandHalf), ty(bMax)), thinLine)
        }

        // Crisp white diagonal corner arrows pointing straight to the 4 corner pockets
        val arrows = listOf(
            Pair(Offset(295f, 295f), Offset(138f, 138f)),
            Pair(Offset(705f, 295f), Offset(862f, 138f)),
            Pair(Offset(295f, 705f), Offset(138f, 862f)),
            Pair(Offset(705f, 705f), Offset(862f, 862f))
        )
        arrows.forEach { (start, end) ->
            val sp = Offset(tx(start.x), ty(start.y))
            val ep = Offset(tx(end.x), ty(end.y))
            drawLine(lineCol.copy(alpha = 0.78f), sp, ep, thinLine, StrokeCap.Round)
            // Small chevron arrowhead pointing into pocket
            val dx = end.x - start.x
            val dy = end.y - start.y
            val len = kotlin.math.hypot(dx, dy).coerceAtLeast(1f)
            val ux = dx / len
            val uy = dy / len
            val px = -uy
            val py = ux
            val headLen = 26f * s
            val headW = 14f * s
            val tip = ep
            val left = Offset(ep.x - ux * headLen + px * headW, ep.y - uy * headLen + py * headW)
            val right = Offset(ep.x - ux * headLen - px * headW, ep.y - uy * headLen - py * headW)
            val arrowPath = Path().apply {
                moveTo(left.x, left.y)
                lineTo(tip.x, tip.y)
                lineTo(right.x, right.y)
            }
            drawPath(arrowPath, lineCol, style = Stroke(thinLine, cap = StrokeCap.Round))
            // Mid decorative target circle along diagonal (seen in video!)
            drawCircle(lineCol.copy(alpha = 0.7f), 20f * s, Offset(tx((start.x + end.x) * 0.56f), ty((start.y + end.y) * 0.56f)), style = Stroke(thinLine))
        }

        // 5. Four wide deep corner pockets with brass/mahogany collar
        CeramicCarromEngine.pockets.forEach { (px, py) ->
            val c = Offset(tx(px), ty(py))
            drawCircle(theme.railDark, (CERAMIC_POCKET_RADIUS + 6f) * s, c)
            drawCircle(theme.bracketColor.copy(alpha = 0.5f), (CERAMIC_POCKET_RADIUS + 5f) * s, c, style = Stroke(2.2f * s))
            drawCircle(
                Brush.radialGradient(
                    listOf(Color(0xFF000000), Color(0xFF0D0D0F), Color(0xFF1F1612)),
                    center = c,
                    radius = CERAMIC_POCKET_RADIUS * s
                ),
                radius = CERAMIC_POCKET_RADIUS * s,
                center = c
            )
        }

        // 6. Silky boric powder motion trail behind fast giant hollow ring
        trailPoints.forEachIndexed { idx, pt ->
            val frac = (idx + 1f) / trailPoints.size
            drawCircle(
                color = theme.ringHighlight.copy(alpha = frac * 0.24f),
                radius = (18f + frac * 18f) * s,
                center = Offset(tx(pt.x), ty(pt.y)),
                style = Stroke(width = (3f + frac * 4f) * s)
            )
        }

        // 7. Crisp aim prediction line + ghost giant hollow ring preview
        if (isAiming && aimPower > 0.05f && aimGuideEnabled && state.isPlayerTurn) {
            val striker = state.discs.firstOrNull { it.type == CeramicDiscType.RING_STRIKER && !it.pocketed }
            if (striker != null) {
                val pred = CeramicCarromEngine.predictAim(state, aimAngle)
                val dash = PathEffect.dashPathEffect(floatArrayOf(14f * s, 10f * s), 0f)
                drawLine(
                    color = Color.White.copy(alpha = 0.92f),
                    start = Offset(tx(striker.x), ty(striker.y)),
                    end = Offset(tx(pred.endX), ty(pred.endY)),
                    strokeWidth = 3.2f * s,
                    pathEffect = dash,
                    cap = StrokeCap.Round
                )
                // Hollow ghost giant ring at collision point
                drawCircle(
                    color = theme.ringHighlight.copy(alpha = 0.78f),
                    radius = CERAMIC_STRIKER_RADIUS * s,
                    center = Offset(tx(pred.endX), ty(pred.endY)),
                    style = Stroke(width = 3.2f * s, pathEffect = dash)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.48f),
                    radius = CERAMIC_STRIKER_RADIUS * 0.62f * s,
                    center = Offset(tx(pred.endX), ty(pred.endY)),
                    style = Stroke(width = 1.6f * s)
                )
                if (pred.targetDiscId != null) {
                    val arrowLen = 130f
                    drawLine(
                        color = Color(0xFFFFE082),
                        start = Offset(tx(pred.endX), ty(pred.endY)),
                        end = Offset(tx(pred.endX + pred.targetDirX * arrowLen), ty(pred.endY + pred.targetDirY * arrowLen)),
                        strokeWidth = 3.8f * s,
                        cap = StrokeCap.Round
                    )
                }
                // Expanding power aura around the giant ring
                drawCircle(
                    color = theme.ringHighlight.copy(alpha = 0.45f + aimPower * 0.35f),
                    radius = (CERAMIC_STRIKER_RADIUS + 10f + aimPower * 42f) * s,
                    center = Offset(tx(striker.x), ty(striker.y)),
                    style = Stroke(width = 3.0f * s)
                )
            }
        }

        // 8. Draw coins first, then the Giant Hollow Ring Striker cleanly on top
        state.discs.forEach { d ->
            if (d.pocketed || d.type == CeramicDiscType.RING_STRIKER) return@forEach
            val dx = tx(d.x)
            val dy = ty(d.y)
            val r = d.radius * s
            // Soft cast shadow on glossy ceramic surface
            drawCircle(Color.Black.copy(alpha = 0.38f), r * 1.04f, Offset(dx + 3f * s, dy + 5f * s))
            when (d.type) {
                CeramicDiscType.CREAM -> drawCeramicCreamDisc(dx, dy, r)
                CeramicDiscType.DARK -> drawCeramicDarkDisc(dx, dy, r)
                CeramicDiscType.QUEEN -> drawCeramicQueenDisc(dx, dy, r)
                CeramicDiscType.RING_STRIKER -> Unit
            }
        }

        // Draw signature Giant Hollow Ring Striker (transparent inner hole shows board lines!)
        state.discs.firstOrNull { it.type == CeramicDiscType.RING_STRIKER && !it.pocketed }?.let { striker ->
            drawGiantHollowRingStriker(
                cx = tx(striker.x),
                cy = ty(striker.y),
                outerR = striker.radius * s,
                theme = theme,
                invalid = !state.strikerValidPos
            )
        }

        // 9. Sparkling ceramic pocket burst particles
        particles.forEach { p ->
            drawCircle(
                color = Color(p.colorHex).copy(alpha = p.life.coerceIn(0f, 1f)),
                radius = p.radius * s,
                center = Offset(tx(p.x), ty(p.y))
            )
        }
    }
}

internal fun DrawScope.drawCeramicCreamDisc(cx: Float, cy: Float, r: Float) {
    drawCircle(
        Brush.radialGradient(
            listOf(Color(0xFFFFFDE7), Color(0xFFFFF0A8), Color(0xFFCBB168)),
            center = Offset(cx - r * 0.28f, cy - r * 0.28f),
            radius = r * 1.38f
        ),
        radius = r,
        center = Offset(cx, cy)
    )
    drawCircle(Color(0xFFAA8C42), r * 0.72f, Offset(cx, cy), style = Stroke(r * 0.09f))
    drawCircle(Color(0xFFAA8C42), r * 0.36f, Offset(cx, cy), style = Stroke(r * 0.07f))
    drawCircle(Color.White.copy(alpha = 0.55f), r * 0.24f, Offset(cx - r * 0.32f, cy - r * 0.32f))
}

internal fun DrawScope.drawCeramicDarkDisc(cx: Float, cy: Float, r: Float) {
    drawCircle(
        Brush.radialGradient(
            listOf(Color(0xFF546E7A), Color(0xFF212E34), Color(0xFF0A1013)),
            center = Offset(cx - r * 0.28f, cy - r * 0.28f),
            radius = r * 1.38f
        ),
        radius = r,
        center = Offset(cx, cy)
    )
    drawCircle(Color(0xFF90A4AE).copy(alpha = 0.65f), r * 0.72f, Offset(cx, cy), style = Stroke(r * 0.08f))
    drawCircle(Color(0xFF90A4AE).copy(alpha = 0.48f), r * 0.36f, Offset(cx, cy), style = Stroke(r * 0.06f))
    drawCircle(Color.White.copy(alpha = 0.26f), r * 0.22f, Offset(cx - r * 0.30f, cy - r * 0.30f))
}

internal fun DrawScope.drawCeramicQueenDisc(cx: Float, cy: Float, r: Float) {
    drawCircle(
        Brush.radialGradient(
            listOf(Color(0xFFFF6E7E), Color(0xFFD32F2F), Color(0xFF7B0000)),
            center = Offset(cx - r * 0.28f, cy - r * 0.28f),
            radius = r * 1.38f
        ),
        radius = r,
        center = Offset(cx, cy)
    )
    drawCircle(Color(0xFFFFD54F), r * 0.70f, Offset(cx, cy), style = Stroke(r * 0.10f))
    drawCircle(Color(0xFFFFD54F), r * 0.26f, Offset(cx, cy))
    drawCircle(Color.White.copy(alpha = 0.45f), r * 0.22f, Offset(cx - r * 0.30f, cy - r * 0.30f))
}

/**
 * Draws the signature Giant Hollow Ring Striker seen in Pakistani/Indian Ceramic Carrom.
 * Uses EvenOdd fill path so the center hole is 100% transparent — revealing the glossy
 * teal ceramic tile and white painted board markings right through the ring!
 */
internal fun DrawScope.drawGiantHollowRingStriker(
    cx: Float,
    cy: Float,
    outerR: Float,
    theme: CeramicTheme,
    invalid: Boolean = false
) {
    val innerR = outerR * 0.62f

    // Cast shadow ring on the ceramic surface (offset to feel lifted & thick!)
    val shadowPath = Path().apply {
        fillType = PathFillType.EvenOdd
        val sx = cx + outerR * 0.08f
        val sy = cy + outerR * 0.13f
        addOval(Rect(sx - outerR * 1.02f, sy - outerR * 1.02f, sx + outerR * 1.02f, sy + outerR * 1.02f))
        addOval(Rect(sx - innerR * 0.98f, sy - innerR * 0.98f, sx + innerR * 0.98f, sy + innerR * 0.98f))
    }
    drawPath(shadowPath, Color.Black.copy(alpha = 0.42f))

    // Main hollow acrylic/ceramic ring body (EvenOdd keeps hole completely open!)
    val ringPath = Path().apply {
        fillType = PathFillType.EvenOdd
        addOval(Rect(cx - outerR, cy - outerR, cx + outerR, cy + outerR))
        addOval(Rect(cx - innerR, cy - innerR, cx + innerR, cy + innerR))
    }

    val hi = if (invalid) Color(0xFFFF8A80) else theme.ringHighlight
    val mid = if (invalid) Color(0xFFD32F2F) else theme.ringBody
    val lo = if (invalid) Color(0xFF7B0000) else theme.ringShadow

    drawPath(
        path = ringPath,
        brush = Brush.linearGradient(
            colors = listOf(hi, mid, lo),
            start = Offset(cx - outerR, cy - outerR),
            end = Offset(cx + outerR, cy + outerR)
        )
    )

    // Crisp outer beveled edge & inner hollow wall highlight
    drawCircle(hi.copy(alpha = 0.95f), outerR, Offset(cx, cy), style = Stroke(width = outerR * 0.055f))
    drawCircle(lo.copy(alpha = 0.92f), innerR, Offset(cx, cy), style = Stroke(width = outerR * 0.06f))

    // Glossy acrylic reflection arcs along top-left & bottom-right of the thick ring
    val midR = (outerR + innerR) * 0.5f
    drawArc(
        color = Color.White.copy(alpha = 0.62f),
        startAngle = 195f,
        sweepAngle = 82f,
        useCenter = false,
        topLeft = Offset(cx - midR, cy - midR),
        size = Size(midR * 2f, midR * 2f),
        style = Stroke(width = outerR * 0.09f, cap = StrokeCap.Round)
    )
    drawArc(
        color = Color.White.copy(alpha = 0.25f),
        startAngle = 25f,
        sweepAngle = 55f,
        useCenter = false,
        topLeft = Offset(cx - midR, cy - midR),
        size = Size(midR * 2f, midR * 2f),
        style = Stroke(width = outerR * 0.06f, cap = StrokeCap.Round)
    )
}
