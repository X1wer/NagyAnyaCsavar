package hu.ulpifex.nagyanyacsavar.ui

import androidx.annotation.StringRes
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import hu.ulpifex.nagyanyacsavar.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/** Besides its colour, every nut colour has its own symbol, for eyes that tell colours apart poorly. */
enum class NutSymbol { DOT, SQUARE, TRIANGLE, STAR, HEART, DIAMOND, PLUS, CROSS, MOON, RING, BARS, CHEVRON }

class NutStyle(
    val fill: Color,
    /** The symbol's colour: black or white, whichever stands out more from [fill]. */
    val ink: Color,
    val symbol: NutSymbol,
    @StringRes val colorName: Int,
    @StringRes val symbolName: Int,
)

/** In the order the levels bring them in: the most different colours first. */
object NutStyles {
    private val white = Color.White
    private val black = Color(0xFF111111)

    val all = listOf(
        NutStyle(Color(0xFFD32F2F), white, NutSymbol.DOT, R.string.color_red, R.string.symbol_dot),
        NutStyle(Color(0xFF1E5BD8), white, NutSymbol.SQUARE, R.string.color_blue, R.string.symbol_square),
        NutStyle(Color(0xFFFFD600), black, NutSymbol.TRIANGLE, R.string.color_yellow, R.string.symbol_triangle),
        NutStyle(Color(0xFF1B8A2E), white, NutSymbol.STAR, R.string.color_green, R.string.symbol_star),
        NutStyle(Color(0xFFFF8F00), black, NutSymbol.HEART, R.string.color_orange, R.string.symbol_heart),
        NutStyle(Color(0xFF8E3CC8), white, NutSymbol.DIAMOND, R.string.color_purple, R.string.symbol_diamond),
        NutStyle(Color(0xFF4FC3F7), black, NutSymbol.PLUS, R.string.color_light_blue, R.string.symbol_plus),
        NutStyle(Color(0xFFF48FB1), black, NutSymbol.CROSS, R.string.color_pink, R.string.symbol_cross),
        NutStyle(Color(0xFF8D5A2B), white, NutSymbol.MOON, R.string.color_brown, R.string.symbol_moon),
        NutStyle(Color(0xFFF5F5F5), black, NutSymbol.RING, R.string.color_white, R.string.symbol_ring),
        NutStyle(Color(0xFF546E7A), white, NutSymbol.BARS, R.string.color_grey, R.string.symbol_bars),
        NutStyle(Color(0xFFC6E03A), black, NutSymbol.CHEVRON, R.string.color_lime, R.string.symbol_chevron),
    )

    fun of(color: Int): NutStyle = all[color]
}

/**
 * A hexagonal nut seen from the side: three faces, the side ones a little darker, a thick dark outline and
 * the colour's symbol on the front face. [halo] is an extra light ring for dark backgrounds.
 */
fun DrawScope.drawNut(style: NutStyle, topLeft: Offset, width: Float, height: Float, symbol: Boolean, halo: Color?) {
    val bodyTop = topLeft.y + height * 0.05f
    val bodyHeight = height * 0.9f
    val left = topLeft.x
    val outline = max(1.5f, height * 0.07f)
    val corner = CornerRadius(bodyHeight * 0.2f)
    val offset = Offset(left, bodyTop)
    val size = Size(width, bodyHeight)

    if (halo != null) drawRoundRect(halo, offset, size, corner, style = Stroke(outline * 2.6f))
    drawRoundRect(style.fill, offset, size, corner)

    val face = width * 0.22f
    val body = Path().apply { addRoundRect(RoundRect(Rect(offset, size), corner)) }
    clipPath(body) {
        drawRect(Color.Black.copy(alpha = 0.22f), offset, Size(face, bodyHeight))
        drawRect(Color.Black.copy(alpha = 0.12f), Offset(left + width - face, bodyTop), Size(face, bodyHeight))
        drawRect(
            Color.White.copy(alpha = 0.35f),
            Offset(left + face, bodyTop + bodyHeight * 0.08f),
            Size(width - 2 * face, bodyHeight * 0.1f),
        )
    }
    drawLine(Steel.outline, Offset(left + face, bodyTop), Offset(left + face, bodyTop + bodyHeight), outline * 0.7f)
    drawLine(
        Steel.outline,
        Offset(left + width - face, bodyTop),
        Offset(left + width - face, bodyTop + bodyHeight),
        outline * 0.7f,
    )
    drawRoundRect(Steel.outline, offset, size, corner, style = Stroke(outline))

    if (symbol) drawSymbol(style.symbol, Offset(left + width / 2, bodyTop + bodyHeight / 2), bodyHeight * 0.33f, style.ink)
}

/** [r] is half the symbol's height. */
fun DrawScope.drawSymbol(symbol: NutSymbol, c: Offset, r: Float, ink: Color) {
    val x = c.x
    val y = c.y
    when (symbol) {
        NutSymbol.DOT -> drawCircle(ink, r * 0.8f, c)
        NutSymbol.SQUARE -> drawRoundRect(
            ink, Offset(x - r * 0.75f, y - r * 0.75f), Size(r * 1.5f, r * 1.5f), CornerRadius(r * 0.15f),
        )
        NutSymbol.TRIANGLE -> drawPath(
            Path().apply {
                moveTo(x, y - r * 0.95f)
                lineTo(x + r * 1.0f, y + r * 0.8f)
                lineTo(x - r * 1.0f, y + r * 0.8f)
                close()
            },
            ink,
        )
        NutSymbol.STAR -> drawPath(
            Path().apply {
                for (i in 0 until 10) {
                    val radius = if (i % 2 == 0) r * 1.05f else r * 0.45f
                    val angle = -PI / 2 + i * PI / 5
                    val px = x + (radius * cos(angle)).toFloat()
                    val py = y + r * 0.08f + (radius * sin(angle)).toFloat()
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            },
            ink,
        )
        NutSymbol.HEART -> drawPath(
            Path().apply {
                moveTo(x, y + r * 0.9f)
                cubicTo(x - r * 1.35f, y + r * 0.05f, x - r * 0.8f, y - r * 1.1f, x, y - r * 0.42f)
                cubicTo(x + r * 0.8f, y - r * 1.1f, x + r * 1.35f, y + r * 0.05f, x, y + r * 0.9f)
                close()
            },
            ink,
        )
        NutSymbol.DIAMOND -> drawPath(
            Path().apply {
                moveTo(x, y - r)
                lineTo(x + r * 0.78f, y)
                lineTo(x, y + r)
                lineTo(x - r * 0.78f, y)
                close()
            },
            ink,
        )
        NutSymbol.PLUS -> plus(c, r, ink)
        NutSymbol.CROSS -> rotate(45f, c) { plus(c, r * 1.05f, ink) }
        NutSymbol.MOON -> {
            val disc = Path().apply { addOval(Rect(c, r * 0.9f)) }
            val bite = Path().apply { addOval(Rect(Offset(x + r * 0.5f, y - r * 0.25f), r * 0.75f)) }
            drawPath(Path().apply { op(disc, bite, PathOperation.Difference) }, ink)
        }
        NutSymbol.RING -> drawCircle(ink, r * 0.66f, c, style = Stroke(r * 0.34f))
        NutSymbol.BARS -> for (k in -1..1) {
            drawRoundRect(
                ink, Offset(x - r * 0.9f, y + k * r * 0.62f - r * 0.16f), Size(r * 1.8f, r * 0.32f),
                CornerRadius(r * 0.08f),
            )
        }
        NutSymbol.CHEVRON -> drawPath(
            Path().apply {
                moveTo(x - r * 0.85f, y + r * 0.45f)
                lineTo(x, y - r * 0.45f)
                lineTo(x + r * 0.85f, y + r * 0.45f)
            },
            ink,
            style = Stroke(r * 0.42f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

private fun DrawScope.plus(c: Offset, r: Float, ink: Color) {
    val t = r * 0.26f
    drawRect(ink, Offset(c.x - r * 0.9f, c.y - t), Size(r * 1.8f, t * 2))
    drawRect(ink, Offset(c.x - t, c.y - r * 0.9f), Size(t * 2, r * 1.8f))
}

/** The bolt itself: a threaded shaft standing on a hexagonal head. [baseY] is the top of the head. */
fun DrawScope.drawBolt(centerX: Float, shaftTop: Float, baseY: Float, nutWidth: Float, nutHeight: Float) {
    val outline = max(1.5f, nutHeight * 0.07f)
    val shaftWidth = nutWidth * 0.26f
    val shaftLeft = centerX - shaftWidth / 2
    drawRoundRect(
        Steel.shaft, Offset(shaftLeft, shaftTop), Size(shaftWidth, baseY - shaftTop + outline),
        CornerRadius(shaftWidth * 0.3f),
    )
    // The thread: short slanting lines all the way down (mostly hidden behind the nuts).
    val step = nutHeight * 0.22f
    var ty = shaftTop + step
    while (ty < baseY) {
        drawLine(
            Steel.thread, Offset(shaftLeft + outline * 0.5f, ty + step * 0.3f),
            Offset(shaftLeft + shaftWidth - outline * 0.5f, ty - step * 0.3f), outline * 0.6f,
        )
        ty += step
    }
    drawRoundRect(
        Steel.outline, Offset(shaftLeft, shaftTop), Size(shaftWidth, baseY - shaftTop + outline),
        CornerRadius(shaftWidth * 0.3f), style = Stroke(outline),
    )

    val headWidth = nutWidth * 1.0f
    val headHeight = nutHeight * 0.42f
    val headLeft = centerX - headWidth / 2
    val headCorner = CornerRadius(headHeight * 0.25f)
    drawRoundRect(Steel.head, Offset(headLeft, baseY), Size(headWidth, headHeight), headCorner)
    val face = headWidth * 0.22f
    drawLine(Steel.outline, Offset(headLeft + face, baseY), Offset(headLeft + face, baseY + headHeight), outline * 0.7f)
    drawLine(
        Steel.outline, Offset(headLeft + headWidth - face, baseY),
        Offset(headLeft + headWidth - face, baseY + headHeight), outline * 0.7f,
    )
    drawRoundRect(Steel.outline, Offset(headLeft, baseY), Size(headWidth, headHeight), headCorner, style = Stroke(outline))
}

/** A round badge with a tick: the bolt is finished. */
fun DrawScope.drawDoneBadge(center: Offset, radius: Float, color: Color, tick: Color) {
    drawCircle(Steel.outline, radius + max(1.5f, radius * 0.12f), center)
    drawCircle(color, radius, center)
    drawPath(
        Path().apply {
            moveTo(center.x - radius * 0.5f, center.y + radius * 0.02f)
            lineTo(center.x - radius * 0.12f, center.y + radius * 0.4f)
            lineTo(center.x + radius * 0.55f, center.y - radius * 0.38f)
        },
        tick,
        style = Stroke(radius * 0.24f, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}

/** A thick arrow pointing down at a bolt, from [top] to [bottom]. */
fun DrawScope.drawDownArrow(centerX: Float, top: Float, bottom: Float, color: Color) {
    val h = bottom - top
    val half = h * 0.45f
    val arrow = Path().apply {
        moveTo(centerX - h * 0.14f, top)
        lineTo(centerX + h * 0.14f, top)
        lineTo(centerX + h * 0.14f, top + h * 0.45f)
        lineTo(centerX + half, top + h * 0.45f)
        lineTo(centerX, bottom)
        lineTo(centerX - half, top + h * 0.45f)
        lineTo(centerX - h * 0.14f, top + h * 0.45f)
        close()
    }
    drawPath(arrow, color)
    drawPath(arrow, Steel.outline, style = Stroke(max(1.5f, h * 0.06f), join = StrokeJoin.Round))
}
