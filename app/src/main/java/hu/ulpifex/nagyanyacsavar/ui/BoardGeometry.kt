package hu.ulpifex.nagyanyacsavar.ui

import kotlin.math.ceil
import kotlin.math.min

/**
 * Where the bolts go in the board's area, in pixels. The bolts are laid out in one to three rows, whichever
 * gives the largest nuts. Plain arithmetic, so it is tested on the JVM.
 *
 * A bolt's cell, from the top, in nut heights: room for the lifted nuts and the arrows ([LIFT_ROOM]), the
 * bare end of the shaft ([SHAFT_EXTRA]), the nuts, the head ([HEAD]) and a little space ([BOTTOM_PAD]).
 */
class BoardGeometry private constructor(
    val capacity: Int,
    val nutWidth: Float,
    val nutHeight: Float,
    val cells: List<Cell>,
    val rows: Int,
) {
    data class Cell(val left: Float, val top: Float, val width: Float, val height: Float) {
        val centerX: Float get() = left + width / 2
        val right: Float get() = left + width
        val bottom: Float get() = top + height
        fun contains(x: Float, y: Float) = x >= left && x < right && y >= top && y < bottom
    }

    fun shaftTop(bolt: Int): Float = cells[bolt].top + nutHeight * LIFT_ROOM

    /** The top of the head: the bottom of the lowest nut. */
    fun baseY(bolt: Int): Float = cells[bolt].top + nutHeight * (LIFT_ROOM + SHAFT_EXTRA + capacity)

    /** The top of the nut at [index] (0 = the lowest). */
    fun nutTop(bolt: Int, index: Int): Float = baseY(bolt) - nutHeight * (index + 1)

    fun boltAt(x: Float, y: Float): Int? = cells.indexOfFirst { it.contains(x, y) }.takeIf { it >= 0 }

    companion object {
        const val LIFT_ROOM = 0.9f
        const val SHAFT_EXTRA = 0.3f
        const val HEAD = 0.45f
        const val BOTTOM_PAD = 0.15f

        /** How far the lifted nuts rise. */
        const val LIFT = 0.85f

        /** Width : height of a nut. */
        const val NUT_ASPECT = 1.5f

        /** A cell's width in nut widths: the rest is the gap between two bolts. */
        const val CELL_WIDTH = 1.1f

        /** The smallest gap between two rows, in nut heights. */
        const val ROW_GAP = 0.3f

        const val MAX_COLUMNS = 6
        const val MAX_ROWS = 3

        fun cellHeightUnits(capacity: Int): Float = LIFT_ROOM + SHAFT_EXTRA + capacity + HEAD + BOTTOM_PAD

        /** [maxNutHeight] keeps the nuts of the first, small levels from becoming huge. */
        fun compute(width: Float, height: Float, bolts: Int, capacity: Int, maxNutHeight: Float): BoardGeometry {
            require(bolts > 0 && width > 0 && height > 0)
            var bestRows = 1
            var bestHeight = 0f
            for (rows in 1..MAX_ROWS) {
                val columns = ceil(bolts / rows.toFloat()).toInt()
                if (columns > MAX_COLUMNS && rows < MAX_ROWS) continue
                if (rows > 1 && columns * (rows - 1) >= bolts) continue // a row would stay empty
                val byWidth = width / (columns * NUT_ASPECT * CELL_WIDTH)
                val byHeight = height / (rows * cellHeightUnits(capacity) + (rows - 1) * ROW_GAP)
                val h = min(min(byWidth, byHeight), maxNutHeight)
                // One more row only if it makes the nuts clearly larger.
                if (bestHeight == 0f || h > bestHeight * 1.04f) {
                    bestRows = rows
                    bestHeight = h
                }
            }
            val rows = bestRows
            val nutHeight = bestHeight
            val nutWidth = nutHeight * NUT_ASPECT
            val columns = ceil(bolts / rows.toFloat()).toInt()
            // Wider cells where there is room: larger places to tap.
            val cellWidth = min(width / columns, nutWidth * CELL_WIDTH * 1.5f)
            val cellHeight = nutHeight * cellHeightUnits(capacity)
            val spare = height - rows * cellHeight
            val gap = if (rows > 1) {
                (spare / (rows + 1)).coerceIn(nutHeight * ROW_GAP, nutHeight * 1.5f)
            } else {
                0f
            }
            val blockHeight = rows * cellHeight + (rows - 1) * gap
            var top = (height - blockHeight) / 2
            val cells = ArrayList<Cell>(bolts)
            val base = bolts / rows
            val extra = bolts % rows
            for (row in 0 until rows) {
                val count = base + if (row < extra) 1 else 0
                var left = (width - count * cellWidth) / 2
                repeat(count) {
                    cells += Cell(left, top, cellWidth, cellHeight)
                    left += cellWidth
                }
                top += cellHeight + gap
            }
            return BoardGeometry(capacity, nutWidth, nutHeight, cells, rows)
        }
    }
}
