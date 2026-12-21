package hu.ulpifex.nagyanyacsavar.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import hu.ulpifex.nagyanyacsavar.R
import hu.ulpifex.nagyanyacsavar.data.Settings
import hu.ulpifex.nagyanyacsavar.game.Board
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/** Nuts on their way from one bolt to another, after [Board.move]: they are already on [to] in the board. */
data class Flight(val from: Int, val to: Int, val count: Int, val color: Int, val serial: Int)

/** The bolts and nuts. Every bolt is one large tap target, with a spoken description for TalkBack. */
@Composable
fun BoardView(
    board: Board,
    lifted: Int?,
    hintTarget: Int?,
    liftProgress: Float,
    flight: Flight?,
    flightProgress: Float,
    shakeBolt: Int?,
    shakeProgress: Float,
    settings: Settings,
    onTap: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalPalette.current
    val pulse by rememberInfiniteTransition(label = "hint").animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(550), RepeatMode.Reverse),
        label = "hintPulse",
    )
    val names = NutStyles.all.map { stringResource(R.string.nut_name, stringResource(it.colorName), stringResource(it.symbolName)) }
    val emptyText = stringResource(R.string.bolt_empty)
    val descText = stringResource(R.string.bolt_desc)
    val doneText = stringResource(R.string.bolt_state_done)
    val liftedText = stringResource(R.string.bolt_state_lifted)
    val hintText = stringResource(R.string.bolt_state_hint_target)

    BoxWithConstraints(modifier) {
        val density = LocalDensity.current
        val widthPx = constraints.maxWidth.toFloat()
        val heightPx = constraints.maxHeight.toFloat()
        val maxNut = with(density) { 84.dp.toPx() }
        val geometry = remember(widthPx, heightPx, board.boltCount, board.capacity, maxNut) {
            BoardGeometry.compute(widthPx, heightPx, board.boltCount, board.capacity, maxNut)
        }

        Canvas(Modifier.fillMaxSize()) {
            val h = geometry.nutHeight
            val w = geometry.nutWidth
            val flying = flight?.takeIf { flightProgress < 1f }
            for (i in 0 until board.boltCount) {
                val cell = geometry.cells[i]
                val shake = if (i == shakeBolt && shakeProgress < 1f) {
                    sin(shakeProgress * 6 * PI).toFloat() * (1 - shakeProgress) * h * 0.35f
                } else {
                    0f
                }
                val cx = cell.centerX + shake
                if (i == hintTarget) {
                    val inset = h * 0.08f
                    drawRoundRect(
                        p.hint.copy(alpha = pulse),
                        Offset(cell.left + inset, cell.top + inset),
                        Size(cell.width - 2 * inset, cell.height - 2 * inset),
                        CornerRadius(h * 0.3f),
                        style = Stroke(h * 0.14f),
                    )
                }
                drawBolt(cx, geometry.shaftTop(i), geometry.baseY(i), w, h)

                val nuts = board.bolts[i]
                val hidden = if (flying?.to == i) flying.count else 0
                val liftedCount = if (i == lifted) board.topGroupSize(i) else 0
                val rise = GEOMETRY_LIFT * h * liftProgress
                for (k in 0 until nuts.size - hidden) {
                    val up = if (k >= nuts.size - liftedCount) rise else 0f
                    drawNut(NutStyles.of(nuts[k]), Offset(cx - w / 2, geometry.nutTop(i, k) - up), w, h, settings.symbols, p.halo)
                }
                if (liftedCount > 0) {
                    val top = geometry.nutTop(i, nuts.size - 1) - rise
                    val bottom = geometry.nutTop(i, nuts.size - liftedCount) + h - rise
                    val pad = h * 0.1f
                    drawRoundRect(
                        p.select,
                        Offset(cx - w / 2 - pad, top - pad),
                        Size(w + 2 * pad, bottom - top + 2 * pad),
                        CornerRadius(h * 0.3f),
                        style = Stroke(h * 0.13f),
                    )
                }
                if (board.isComplete(i)) {
                    drawDoneBadge(Offset(cx, cell.top + h * 0.45f), h * 0.38f, p.done, p.onDone)
                }
                val arrowTop = cell.top + h * 0.06f
                val arrowBottom = geometry.shaftTop(i) - h * 0.04f
                if (i == hintTarget) {
                    drawDownArrow(cx, arrowTop, arrowBottom, p.hint.copy(alpha = 0.4f + 0.6f * pulse))
                } else if (lifted != null && settings.showTargets && board.canMove(lifted, i)) {
                    drawDownArrow(cx, arrowTop, arrowBottom, p.target)
                }
            }

            if (flying != null) {
                val t = FastOutSlowInEasing.transform(flightProgress.coerceIn(0f, 1f))
                val fromX = geometry.cells[flying.from].centerX
                val toX = geometry.cells[flying.to].centerX
                val fromBase = board.bolts[flying.from].size
                val toBase = board.bolts[flying.to].size - flying.count
                val arc = sin(t * PI).toFloat() * h * 1.1f
                for (k in 0 until flying.count) {
                    val startY = geometry.nutTop(flying.from, fromBase + k) - GEOMETRY_LIFT * h
                    val endY = geometry.nutTop(flying.to, toBase + k)
                    val x = fromX + (toX - fromX) * t
                    val y = startY + (endY - startY) * t - arc
                    drawNut(NutStyles.of(flying.color), Offset(x - w / 2, y), w, h, settings.symbols, p.halo)
                }
            }
        }

        // The tap targets: one per bolt, the size of its whole cell.
        geometry.cells.forEachIndexed { i, cell ->
            val nuts = board.bolts[i]
            val description = buildString {
                if (nuts.isEmpty()) {
                    append(emptyText.format(i + 1))
                } else {
                    append(descText.format(i + 1, nuts.joinToString(", ") { names[it] }))
                    if (board.isComplete(i)) append(", ").append(doneText)
                    if (i == lifted) append(", ").append(liftedText)
                }
                if (i == hintTarget) append(", ").append(hintText)
            }
            Box(
                Modifier
                    .offset { IntOffset(cell.left.roundToInt(), cell.top.roundToInt()) }
                    .size(with(density) { cell.width.toDp() }, with(density) { cell.height.toDp() })
                    .semantics { contentDescription = description }
                    .clickable(interactionSource = null, indication = null, role = Role.Button) { onTap(i) },
            )
        }
    }
}

private const val GEOMETRY_LIFT = BoardGeometry.LIFT
