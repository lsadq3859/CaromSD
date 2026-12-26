package com.example.ui.screens.ceramic

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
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
import kotlin.math.hypot
import kotlin.math.sin

// Realistic boric-powder micro-specks dusted unevenly across the glossy ceramic slab
private val powderSpecks = List(78) { idx ->
    val sx = ((idx * 173 + 91) % 790) + 105f
    val sy = ((idx * 257 + 47) % 790) + 105f
    val r = 0.9f + (idx % 4) * 0.65f
    val a = 0.08f + (idx % 5) * 0.025f
    floatArrayOf(sx, sy, r, a)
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

        // 1. Deep multi-layered ambient shadow beneath wooden ceramic table frame
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.42f),
            topLeft = Offset(ox + 2f * s, oy + 20f * s),
            size = Size(boardPx, boardPx),
            cornerRadius = CornerRadius(30f * s, 30f * s)
        )
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.65f),
            topLeft = Offset(ox + 3f * s, oy + 11f * s),
            size = Size(boardPx, boardPx),
            cornerRadius = CornerRadius(24f * s, 24f * s)
        )

        // 2. Thick polished mahogany/teak outer rails with realistic wood grain
        val outerPath = Path().apply {
            addRoundRect(
                RoundRect(
                    left = ox,
                    top = oy,
                    right = ox + boardPx,
                    bottom = oy + boardPx,
                    cornerRadius = CornerRadius(24f * s, 24f * s)
                )
            )
        }
        drawRoundRect(
            brush = Brush.linearGradient(
                listOf(theme.railHighlight, theme.railMid, theme.railDark, theme.railMid),
                start = Offset(ox, oy),
                end = Offset(ox + boardPx, oy + boardPx)
            ),
            topLeft = Offset(ox, oy),
            size = Size(boardPx, boardPx),
            cornerRadius = CornerRadius(24f * s, 24f * s)
        )
        clipPath(outerPath) {
            // Subtle wood-grain streaks running across the rails
            for (g in 0 until 24) {
                val pos = (g + 0.5f) * (boardPx / 24f)
                drawLine(
                    color = Color.Black.copy(alpha = if (g % 3 == 0) 0.14f else 0.06f),
                    start = Offset(ox, oy + pos),
                    end = Offset(ox + boardPx, oy + pos),
                    strokeWidth = (if (g % 4 == 0) 2.8f else 1.5f) * s
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.045f),
                    start = Offset(ox + pos, oy),
                    end = Offset(ox + pos, oy + boardPx),
                    strokeWidth = 1.4f * s
                )
            }
            // Top-left bevel highlight along wooden rail
            drawLine(
                color = Color.White.copy(alpha = 0.24f),
                start = Offset(ox + 20f * s, oy + 4f * s),
                end = Offset(ox + boardPx - 20f * s, oy + 4f * s),
                strokeWidth = 3.2f * s,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White.copy(alpha = 0.16f),
                start = Offset(ox + 4f * s, oy + 20f * s),
                end = Offset(ox + 4f * s, oy + boardPx - 20f * s),
                strokeWidth = 3.0f * s,
                cap = StrokeCap.Round
            )
        }

        // Mitered rail corner seams
        val miterAlpha = 0.45f
        drawLine(Color.Black.copy(alpha = miterAlpha), Offset(ox + 12f * s, oy + 12f * s), Offset(ox + framePx, oy + framePx), 2.2f * s)
        drawLine(Color.Black.copy(alpha = miterAlpha), Offset(ox + boardPx - 12f * s, oy + 12f * s), Offset(ox + boardPx - framePx, oy + framePx), 2.2f * s)
        drawLine(Color.Black.copy(alpha = miterAlpha), Offset(ox + 12f * s, oy + boardPx - 12f * s), Offset(ox + framePx, oy + boardPx - framePx), 2.2f * s)
        drawLine(Color.Black.copy(alpha = miterAlpha), Offset(ox + boardPx - 12f * s, oy + boardPx - 12f * s), Offset(ox + boardPx - framePx, oy + boardPx - framePx), 2.2f * s)

        // Recessed brass fillet trim around frame perimeter
        drawRoundRect(
            color = theme.bracketColor.copy(alpha = 0.72f),
            topLeft = Offset(ox + 7f * s, oy + 7f * s),
            size = Size(boardPx - 14f * s, boardPx - 14f * s),
            cornerRadius = CornerRadius(20f * s, 20f * s),
            style = Stroke(width = 2.4f * s)
        )

        // Brushed metallic corner reinforcement brackets with 3D brass rivets
        val strapLen = 84f * s
        val strapStroke = 7.2f * s
        val corners = listOf(
            Offset(ox + 9f * s, oy + 9f * s) to Pair(1f, 1f),
            Offset(ox + boardPx - 9f * s, oy + 9f * s) to Pair(-1f, 1f),
            Offset(ox + 9f * s, oy + boardPx - 9f * s) to Pair(1f, -1f),
            Offset(ox + boardPx - 9f * s, oy + boardPx - 9f * s) to Pair(-1f, -1f)
        )
        corners.forEach { (pt, dir) ->
            val endH = Offset(pt.x + dir.first * strapLen, pt.y)
            val endV = Offset(pt.x, pt.y + dir.second * strapLen)
            drawLine(Color.Black.copy(alpha = 0.45f), Offset(pt.x, pt.y + 2.5f * s), Offset(endH.x, endH.y + 2.5f * s), strapStroke + 1f * s, StrokeCap.Round)
            drawLine(theme.bracketColor, pt, endH, strapStroke, StrokeCap.Round)
            drawLine(theme.bracketColor, pt, endV, strapStroke, StrokeCap.Round)
            drawLine(Color.White.copy(alpha = 0.55f), pt, endH, 2.0f * s, StrokeCap.Round)
            drawLine(Color.White.copy(alpha = 0.45f), pt, endV, 2.0f * s, StrokeCap.Round)
            // Corner brass rivets
            listOf(
                Offset(pt.x + dir.first * 26f * s, pt.y),
                Offset(pt.x + dir.first * 62f * s, pt.y),
                Offset(pt.x, pt.y + dir.second * 26f * s),
                Offset(pt.x, pt.y + dir.second * 62f * s)
            ).forEach { rv ->
                drawCircle(Color(0xFF4A3310), 4.2f * s, rv)
                drawCircle(Color(0xFFFFE082), 2.4f * s, Offset(rv.x - 0.8f * s, rv.y - 0.8f * s))
            }
        }

        // 3. Recessed ultra-glossy glazed ceramic / glass playing slab
        val tileTL = Offset(ox + framePx, oy + framePx)
        val slabPath = Path().apply {
            addRoundRect(
                RoundRect(
                    left = tileTL.x,
                    top = tileTL.y,
                    right = tileTL.x + innerSize,
                    bottom = tileTL.y + innerSize,
                    cornerRadius = CornerRadius(14f * s, 14f * s)
                )
            )
        }
        drawRoundRect(
            brush = Brush.radialGradient(
                colors = listOf(theme.tileLight, theme.tileMid, theme.tileDark),
                center = Offset(tx(CERAMIC_BOARD_SIZE * 0.42f), ty(CERAMIC_BOARD_SIZE * 0.34f)),
                radius = innerSize * 0.90f
            ),
            topLeft = tileTL,
            size = Size(innerSize, innerSize),
            cornerRadius = CornerRadius(14f * s, 14f * s)
        )

        clipPath(slabPath) {
            // Soft overhead lamp glow on ceramic glaze
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(tx(430f), ty(330f)),
                    radius = innerSize * 0.50f
                ),
                radius = innerSize * 0.50f,
                center = Offset(tx(430f), ty(330f))
            )

            // Twin diagonal glazed glass specular sheen bands
            rotate(degrees = -22f, pivot = Offset(tx(500f), ty(500f))) {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.10f),
                            Color.White.copy(alpha = 0.03f),
                            Color.Transparent
                        ),
                        start = Offset(tx(220f), ty(0f)),
                        end = Offset(tx(500f), ty(1000f))
                    ),
                    topLeft = Offset(tx(200f), ty(20f)),
                    size = Size(300f * s, 960f * s)
                )
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.055f),
                            Color.Transparent
                        ),
                        start = Offset(tx(620f), ty(0f)),
                        end = Offset(tx(730f), ty(1000f))
                    ),
                    topLeft = Offset(tx(610f), ty(20f)),
                    size = Size(120f * s, 960f * s)
                )
            }

            // Realistic recessed inner wall shadows cast by all 4 thick wooden cushions
            drawRect(
                brush = Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.42f), Color.Transparent)),
                topLeft = tileTL,
                size = Size(innerSize, 34f * s)
            )
            drawRect(
                brush = Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.34f), Color.Transparent)),
                topLeft = tileTL,
                size = Size(30f * s, innerSize)
            )
            drawRect(
                brush = Brush.horizontalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.28f))),
                topLeft = Offset(tileTL.x + innerSize - 26f * s, tileTL.y),
                size = Size(26f * s, innerSize)
            )
            drawRect(
                brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.28f))),
                topLeft = Offset(tileTL.x, tileTL.y + innerSize - 26f * s),
                size = Size(innerSize, 26f * s)
            )

            // Fine boric-powder dusting specks
            powderSpecks.forEach { sp ->
                drawCircle(
                    color = Color.White.copy(alpha = sp[3]),
                    radius = sp[2] * s,
                    center = Offset(tx(sp[0]), ty(sp[1]))
                )
            }
        }

        // Crisp inner bevel frame rim right where wood meets ceramic
        drawRoundRect(
            color = theme.bracketColor.copy(alpha = 0.32f),
            topLeft = tileTL,
            size = Size(innerSize, innerSize),
            cornerRadius = CornerRadius(14f * s, 14f * s),
            style = Stroke(width = 2.0f * s)
        )

        // 4. Crisp enameled white geometric markings with subtle engraved under-shadow
        val lineCol = theme.lineColor.copy(alpha = 0.90f)
        val lineShadow = Color.Black.copy(alpha = 0.28f)
        val thinLine = 2.8f * s
        val boldLine = 4.0f * s

        // Outer square painted border inside slab
        drawRoundRect(
            color = lineCol.copy(alpha = 0.48f),
            topLeft = Offset(tx(CERAMIC_FRAME_MARGIN + 22f), ty(CERAMIC_FRAME_MARGIN + 22f)),
            size = Size(
                (CERAMIC_BOARD_SIZE - (CERAMIC_FRAME_MARGIN + 22f) * 2f) * s,
                (CERAMIC_BOARD_SIZE - (CERAMIC_FRAME_MARGIN + 22f) * 2f) * s
            ),
            cornerRadius = CornerRadius(10f * s, 10f * s),
            style = Stroke(width = 2.2f * s)
        )

        // Center double target circles (expanded to frame the bigger 26f realistic coins!)
        val cx = tx(CERAMIC_BOARD_SIZE / 2f)
        val cy = ty(CERAMIC_BOARD_SIZE / 2f)
        drawCircle(lineShadow, 152f * s, Offset(cx, cy + 1.5f * s), style = Stroke(boldLine + 1f * s))
        drawCircle(lineCol, 152f * s, Offset(cx, cy), style = Stroke(boldLine))
        drawCircle(lineCol.copy(alpha = 0.58f), 138f * s, Offset(cx, cy), style = Stroke(thinLine))
        drawCircle(lineCol.copy(alpha = 0.30f), 145f * s, Offset(cx, cy), style = Stroke(1.4f * s))
        drawCircle(lineCol, 38f * s, Offset(cx, cy), style = Stroke(boldLine))
        drawCircle(Color(0xFFE53935).copy(alpha = 0.78f), 29f * s, Offset(cx, cy), style = Stroke(2.6f * s))

        // 4 crisp white horizontal & vertical baselines with open circular end caps
        val bMin = CERAMIC_BASELINE_MIN_X
        val bMax = CERAMIC_BASELINE_MAX_X
        val bandHalf = 23f
        listOf(CERAMIC_BASELINE_Y, CERAMIC_OPPONENT_BASELINE_Y).forEach { by ->
            drawLine(lineShadow, Offset(tx(bMin), ty(by - bandHalf + 1.5f)), Offset(tx(bMax), ty(by - bandHalf + 1.5f)), boldLine)
            drawLine(lineCol, Offset(tx(bMin), ty(by - bandHalf)), Offset(tx(bMax), ty(by - bandHalf)), boldLine)
            drawLine(lineShadow, Offset(tx(bMin), ty(by + bandHalf + 1.5f)), Offset(tx(bMax), ty(by + bandHalf + 1.5f)), boldLine)
            drawLine(lineCol, Offset(tx(bMin), ty(by + bandHalf)), Offset(tx(bMax), ty(by + bandHalf)), boldLine)
            listOf(bMin, bMax).forEach { bx ->
                val endC = Offset(tx(bx), ty(by))
                drawCircle(theme.tileMid, bandHalf * s, endC)
                drawCircle(lineShadow, bandHalf * s, Offset(endC.x, endC.y + 1.5f * s), style = Stroke(boldLine))
                drawCircle(lineCol, bandHalf * s, endC, style = Stroke(boldLine))
                drawCircle(Color(0xFFE53935), (bandHalf * 0.48f) * s, endC)
                drawCircle(Color.White.copy(alpha = 0.45f), (bandHalf * 0.16f) * s, Offset(endC.x - 3f * s, endC.y - 3f * s))
            }
        }
        listOf(CERAMIC_OPPONENT_BASELINE_Y, CERAMIC_BASELINE_Y).forEach { bx ->
            drawLine(lineCol.copy(alpha = 0.52f), Offset(tx(bx - bandHalf), ty(bMin)), Offset(tx(bx - bandHalf), ty(bMax)), thinLine)
            drawLine(lineCol.copy(alpha = 0.52f), Offset(tx(bx + bandHalf), ty(bMin)), Offset(tx(bx + bandHalf), ty(bMax)), thinLine)
        }

        // Crisp white diagonal corner arrows pointing cleanly into all 4 wide pockets
        val arrows = listOf(
            Pair(Offset(315f, 315f), Offset(146f, 146f)),
            Pair(Offset(685f, 315f), Offset(854f, 146f)),
            Pair(Offset(315f, 685f), Offset(146f, 854f)),
            Pair(Offset(685f, 685f), Offset(854f, 854f))
        )
        arrows.forEach { (start, end) ->
            val sp = Offset(tx(start.x), ty(start.y))
            val ep = Offset(tx(end.x), ty(end.y))
            drawLine(lineShadow, Offset(sp.x, sp.y + 1.5f * s), Offset(ep.x, ep.y + 1.5f * s), thinLine + 0.6f * s, StrokeCap.Round)
            drawLine(lineCol.copy(alpha = 0.85f), sp, ep, thinLine, StrokeCap.Round)
            val dx = end.x - start.x
            val dy = end.y - start.y
            val len = hypot(dx, dy).coerceAtLeast(1f)
            val ux = dx / len
            val uy = dy / len
            val px = -uy
            val py = ux
            val headLen = 28f * s
            val headW = 15f * s
            val left = Offset(ep.x - ux * headLen + px * headW, ep.y - uy * headLen + py * headW)
            val right = Offset(ep.x - ux * headLen - px * headW, ep.y - uy * headLen - py * headW)
            val arrowPath = Path().apply {
                moveTo(left.x, left.y)
                lineTo(ep.x, ep.y)
                lineTo(right.x, right.y)
            }
            drawPath(arrowPath, lineCol, style = Stroke(thinLine, cap = StrokeCap.Round))
            // Mid diagonal decorative circle target
            drawCircle(
                lineCol.copy(alpha = 0.78f),
                22f * s,
                Offset(tx((start.x + end.x) * 0.56f), ty((start.y + end.y) * 0.56f)),
                style = Stroke(thinLine)
            )
            drawCircle(
                Color(0xFFE53935).copy(alpha = 0.55f),
                8f * s,
                Offset(tx((start.x + end.x) * 0.56f), ty((start.y + end.y) * 0.56f))
            )
        }

        // 5. Four wide deep corner pockets with brass collar & recessed inner rim
        CeramicCarromEngine.pockets.forEach { (px, py) ->
            val c = Offset(tx(px), ty(py))
            val pr = CERAMIC_POCKET_RADIUS * s
            drawCircle(theme.railDark, pr + 8f * s, c)
            drawCircle(
                brush = Brush.linearGradient(
                    listOf(theme.bracketColor, Color(0xFF7D581B), theme.bracketColor.copy(alpha = 0.65f)),
                    start = Offset(c.x - pr, c.y - pr),
                    end = Offset(c.x + pr, c.y + pr)
                ),
                radius = pr + 5.5f * s,
                center = c,
                style = Stroke(3.2f * s)
            )
            drawCircle(
                Brush.radialGradient(
                    listOf(Color(0xFF000000), Color(0xFF070709), Color(0xFF1D1511)),
                    center = Offset(c.x - pr * 0.1f, c.y - pr * 0.1f),
                    radius = pr * 1.1f
                ),
                radius = pr,
                center = c
            )
        }

        // 6. Silky boric powder ring trail behind moving giant striker
        trailPoints.forEachIndexed { idx, pt ->
            val frac = (idx + 1f) / trailPoints.size.coerceAtLeast(1)
            drawCircle(
                color = theme.ringHighlight.copy(alpha = frac * 0.25f),
                radius = (22f + frac * 22f) * s,
                center = Offset(tx(pt.x), ty(pt.y)),
                style = Stroke(width = (3f + frac * 4.5f) * s)
            )
        }

        // 7. Crisp aim prediction line + ghost giant hollow ring preview
        if (isAiming && aimPower > 0.05f && aimGuideEnabled && state.isPlayerTurn) {
            val striker = state.discs.firstOrNull { it.type == CeramicDiscType.RING_STRIKER && !it.pocketed }
            if (striker != null) {
                val pred = CeramicCarromEngine.predictAim(state, aimAngle)
                val dash = PathEffect.dashPathEffect(floatArrayOf(14f * s, 10f * s), 0f)
                drawLine(
                    color = Color.White.copy(alpha = 0.94f),
                    start = Offset(tx(striker.x), ty(striker.y)),
                    end = Offset(tx(pred.endX), ty(pred.endY)),
                    strokeWidth = 3.8f * s,
                    pathEffect = dash,
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = theme.ringHighlight.copy(alpha = 0.82f),
                    radius = CERAMIC_STRIKER_RADIUS * s,
                    center = Offset(tx(pred.endX), ty(pred.endY)),
                    style = Stroke(width = 3.5f * s, pathEffect = dash)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.50f),
                    radius = CERAMIC_STRIKER_RADIUS * 0.62f * s,
                    center = Offset(tx(pred.endX), ty(pred.endY)),
                    style = Stroke(width = 1.8f * s)
                )
                if (pred.targetDiscId != null) {
                    val arrowLen = 140f
                    drawLine(
                        color = Color(0xFFFFE082),
                        start = Offset(tx(pred.endX), ty(pred.endY)),
                        end = Offset(tx(pred.endX + pred.targetDirX * arrowLen), ty(pred.endY + pred.targetDirY * arrowLen)),
                        strokeWidth = 4.2f * s,
                        cap = StrokeCap.Round
                    )
                }
                drawCircle(
                    color = theme.ringHighlight.copy(alpha = 0.48f + aimPower * 0.35f),
                    radius = (CERAMIC_STRIKER_RADIUS + 10f + aimPower * 40f) * s,
                    center = Offset(tx(striker.x), ty(striker.y)),
                    style = Stroke(width = 3.4f * s)
                )
            }
        }

        // 8. Draw hyper-realistic 3D lathe-turned Carrom coins
        state.discs.forEach { d ->
            if (d.pocketed || d.type == CeramicDiscType.RING_STRIKER) return@forEach
            val dx = tx(d.x)
            val dy = ty(d.y)
            val r = d.radius * s
            // Dual-layer realistic shadow (soft ambient + tight grounded contact)
            drawCircle(Color.Black.copy(alpha = 0.24f), r * 1.12f, Offset(dx + 5.5f * s, dy + 9.0f * s))
            drawCircle(Color.Black.copy(alpha = 0.44f), r * 1.02f, Offset(dx + 2.5f * s, dy + 4.5f * s))
            when (d.type) {
                CeramicDiscType.CREAM -> drawCeramicCreamDisc(dx, dy, r)
                CeramicDiscType.DARK -> drawCeramicDarkDisc(dx, dy, r)
                CeramicDiscType.QUEEN -> drawCeramicQueenDisc(dx, dy, r)
                CeramicDiscType.RING_STRIKER -> Unit
            }
        }

        // Draw signature Giant Hollow Ring Striker cleanly on top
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
    // 3D beveled side thickness rim (gives solid wooden/ivory coin height!)
    drawCircle(Color(0xFF8E7334), r, Offset(cx + r * 0.04f, cy + r * 0.09f))
    // Main polished ivory-cream face
    drawCircle(
        Brush.radialGradient(
            colors = listOf(Color(0xFFFFFFF2), Color(0xFFFFF2B8), Color(0xFFE3C87B), Color(0xFFAE8F46)),
            center = Offset(cx - r * 0.30f, cy - r * 0.30f),
            radius = r * 1.48f
        ),
        radius = r * 0.99f,
        center = Offset(cx, cy)
    )
    // Outer chamfer highlight
    drawCircle(Color(0xFFFFF8DC).copy(alpha = 0.72f), r * 0.93f, Offset(cx, cy), style = Stroke(r * 0.045f))
    // Lathe-turned concentric double grooves (shadow + bright ridge)
    drawCircle(Color(0xFF9C7B32).copy(alpha = 0.85f), r * 0.74f, Offset(cx, cy), style = Stroke(r * 0.09f))
    drawCircle(Color(0xFFFFF6CF).copy(alpha = 0.65f), r * 0.68f, Offset(cx, cy), style = Stroke(r * 0.032f))
    drawCircle(Color(0xFF9C7B32).copy(alpha = 0.78f), r * 0.42f, Offset(cx, cy), style = Stroke(r * 0.075f))
    // Center turned dimple dot
    drawCircle(Color(0xFFB59449), r * 0.14f, Offset(cx, cy))
    // Glossy overhead enamel reflection arc
    drawArc(
        color = Color.White.copy(alpha = 0.78f),
        startAngle = 200f,
        sweepAngle = 72f,
        useCenter = false,
        topLeft = Offset(cx - r * 0.62f, cy - r * 0.62f),
        size = Size(r * 1.24f, r * 1.24f),
        style = Stroke(width = r * 0.10f, cap = StrokeCap.Round)
    )
}

internal fun DrawScope.drawCeramicDarkDisc(cx: Float, cy: Float, r: Float) {
    // 3D beveled ebony side thickness rim
    drawCircle(Color(0xFF04070A), r, Offset(cx + r * 0.04f, cy + r * 0.09f))
    // Main obsidian-slate polished face
    drawCircle(
        Brush.radialGradient(
            colors = listOf(Color(0xFF6A8594), Color(0xFF2C3B43), Color(0xFF141C21), Color(0xFF060A0C)),
            center = Offset(cx - r * 0.30f, cy - r * 0.30f),
            radius = r * 1.48f
        ),
        radius = r * 0.99f,
        center = Offset(cx, cy)
    )
    // Crisp metallic chamfer rim
    drawCircle(Color(0xFFB0BEC5).copy(alpha = 0.55f), r * 0.93f, Offset(cx, cy), style = Stroke(r * 0.045f))
    // Concentric lathe-turned silver-gray grooves
    drawCircle(Color(0xFF90A4AE).copy(alpha = 0.72f), r * 0.74f, Offset(cx, cy), style = Stroke(r * 0.08f))
    drawCircle(Color(0xFF0A1014).copy(alpha = 0.85f), r * 0.67f, Offset(cx, cy), style = Stroke(r * 0.04f))
    drawCircle(Color(0xFFB0BEC5).copy(alpha = 0.55f), r * 0.42f, Offset(cx, cy), style = Stroke(r * 0.065f))
    drawCircle(Color(0xFF78909C), r * 0.13f, Offset(cx, cy))
    // Specular enamel crescent
    drawArc(
        color = Color.White.copy(alpha = 0.45f),
        startAngle = 200f,
        sweepAngle = 72f,
        useCenter = false,
        topLeft = Offset(cx - r * 0.62f, cy - r * 0.62f),
        size = Size(r * 1.24f, r * 1.24f),
        style = Stroke(width = r * 0.09f, cap = StrokeCap.Round)
    )
}

internal fun DrawScope.drawCeramicQueenDisc(cx: Float, cy: Float, r: Float) {
    // 3D beveled deep crimson thickness rim
    drawCircle(Color(0xFF470006), r, Offset(cx + r * 0.04f, cy + r * 0.09f))
    // Royal ruby jewel radial body
    drawCircle(
        Brush.radialGradient(
            colors = listOf(Color(0xFFFF8095), Color(0xFFE5283B), Color(0xFFB0081B), Color(0xFF5D0009)),
            center = Offset(cx - r * 0.30f, cy - r * 0.30f),
            radius = r * 1.48f
        ),
        radius = r * 0.99f,
        center = Offset(cx, cy)
    )
    // Raised gold filigree rings + crown star emblem
    drawCircle(Color(0xFFFFE082), r * 0.92f, Offset(cx, cy), style = Stroke(r * 0.055f))
    drawCircle(Color(0xFFFFD54F), r * 0.72f, Offset(cx, cy), style = Stroke(r * 0.095f))
    drawCircle(Color(0xFF7A000A).copy(alpha = 0.65f), r * 0.64f, Offset(cx, cy), style = Stroke(r * 0.03f))
    drawCircle(Color(0xFFFFE082), r * 0.30f, Offset(cx, cy))
    drawCircle(Color(0xFF8E0010), r * 0.14f, Offset(cx, cy))
    // Brilliant glass reflection glint
    drawArc(
        color = Color.White.copy(alpha = 0.72f),
        startAngle = 200f,
        sweepAngle = 72f,
        useCenter = false,
        topLeft = Offset(cx - r * 0.62f, cy - r * 0.62f),
        size = Size(r * 1.24f, r * 1.24f),
        style = Stroke(width = r * 0.10f, cap = StrokeCap.Round)
    )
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

    // Soft elevated ambient shadow ring + crisp bottom-right 3D edge thickness
    val shadowPath = Path().apply {
        fillType = PathFillType.EvenOdd
        val sx = cx + outerR * 0.08f
        val sy = cy + outerR * 0.14f
        addOval(Rect(sx - outerR * 1.03f, sy - outerR * 1.03f, sx + outerR * 1.03f, sy + outerR * 1.03f))
        addOval(Rect(sx - innerR * 0.97f, sy - innerR * 0.97f, sx + innerR * 0.97f, sy + innerR * 0.97f))
    }
    drawPath(shadowPath, Color.Black.copy(alpha = 0.44f))

    val hi = if (invalid) Color(0xFFFF8A80) else theme.ringHighlight
    val mid = if (invalid) Color(0xFFD32F2F) else theme.ringBody
    val lo = if (invalid) Color(0xFF7B0000) else theme.ringShadow

    // 3D beveled lower wall showing real acrylic ring height
    val rimWallPath = Path().apply {
        fillType = PathFillType.EvenOdd
        val wy = cy + outerR * 0.06f
        addOval(Rect(cx - outerR, wy - outerR, cx + outerR, wy + outerR))
        addOval(Rect(cx - innerR, wy - innerR, cx + innerR, wy + innerR))
    }
    drawPath(rimWallPath, lo)

    // Main glossy hollow acrylic/ceramic ring face (EvenOdd keeps hole completely open!)
    val ringPath = Path().apply {
        fillType = PathFillType.EvenOdd
        addOval(Rect(cx - outerR, cy - outerR, cx + outerR, cy + outerR))
        addOval(Rect(cx - innerR, cy - innerR, cx + innerR, cy + innerR))
    }
    drawPath(
        path = ringPath,
        brush = Brush.linearGradient(
            colors = listOf(hi, mid, lo, mid),
            start = Offset(cx - outerR, cy - outerR),
            end = Offset(cx + outerR, cy + outerR)
        )
    )

    // Machined outer & inner chamfered bevel rims + decorative center grip groove
    val midR = (outerR + innerR) * 0.5f
    drawCircle(hi.copy(alpha = 0.96f), outerR, Offset(cx, cy), style = Stroke(width = outerR * 0.055f))
    drawCircle(Color.Black.copy(alpha = 0.30f), midR, Offset(cx, cy), style = Stroke(width = outerR * 0.032f))
    drawCircle(Color.White.copy(alpha = 0.32f), midR + outerR * 0.025f, Offset(cx, cy), style = Stroke(width = outerR * 0.018f))
    drawCircle(lo.copy(alpha = 0.95f), innerR, Offset(cx, cy), style = Stroke(width = outerR * 0.062f))
    drawCircle(hi.copy(alpha = 0.45f), innerR + outerR * 0.028f, Offset(cx, cy), style = Stroke(width = outerR * 0.02f))

    // Twin studio specular acrylic reflection arcs
    drawArc(
        color = Color.White.copy(alpha = 0.72f),
        startAngle = 192f,
        sweepAngle = 86f,
        useCenter = false,
        topLeft = Offset(cx - midR, cy - midR),
        size = Size(midR * 2f, midR * 2f),
        style = Stroke(width = outerR * 0.095f, cap = StrokeCap.Round)
    )
    drawArc(
        color = Color.White.copy(alpha = 0.30f),
        startAngle = 22f,
        sweepAngle = 60f,
        useCenter = false,
        topLeft = Offset(cx - midR, cy - midR),
        size = Size(midR * 2f, midR * 2f),
        style = Stroke(width = outerR * 0.065f, cap = StrokeCap.Round)
    )
}
