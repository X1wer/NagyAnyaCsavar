package hu.ulpifex.nagyanyacsavar.ui

import hu.ulpifex.nagyanyacsavar.game.Levels
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BoardGeometryTest {
    // A small phone's board area in dp (360 x 640 screen, minus the bars), and a large one.
    private val areas = listOf(348f to 400f, 400f to 560f)

    @Test
    fun everyLevelFitsWithoutOverlapsAndWithLargeNuts() {
        for ((width, height) in areas) {
            for (level in 1..60) {
                val params = Levels.paramsFor(level)
                val g = BoardGeometry.compute(width, height, params.bolts, params.capacity, maxNutHeight = 84f)
                assertEquals(params.bolts, g.cells.size)
                for (cell in g.cells) {
                    assertTrue(cell.left >= -0.01f && cell.right <= width + 0.01f)
                    assertTrue(cell.top >= -0.01f && cell.bottom <= height + 0.01f)
                    // The bolt's head and the lifted nuts stay inside the cell.
                    assertTrue(g.nutWidth * 1.05f <= cell.width + 0.01f)
                }
                for (i in g.cells.indices) for (j in i + 1 until g.cells.size) {
                    val a = g.cells[i]
                    val b = g.cells[j]
                    val apart = a.right <= b.left + 0.01f || b.right <= a.left + 0.01f ||
                        a.bottom <= b.top + 0.01f || b.bottom <= a.top + 0.01f
                    assertTrue("cells $i and $j overlap on level $level", apart)
                }
                for (i in g.cells.indices) {
                    val liftedTop = g.nutTop(i, params.capacity - 1) - BoardGeometry.LIFT * g.nutHeight
                    assertTrue(liftedTop >= g.cells[i].top)
                }
                // Even with twelve bolts on a small phone, a nut stays about as tall as a fingertip is wide.
                assertTrue("level $level: nuts only ${g.nutHeight} dp tall", g.nutHeight >= 28f)
            }
        }
    }

    @Test
    fun findsTheBoltUnderAFinger() {
        val g = BoardGeometry.compute(400f, 560f, 6, 4, 84f)
        g.cells.forEachIndexed { i, c ->
            assertEquals(i, g.boltAt(c.centerX, c.top + c.height / 2))
        }
        assertEquals(null, g.boltAt(-5f, -5f))
    }

    @Test
    fun choosesMoreRowsOnlyWhenTheNutsGetLarger() {
        assertEquals(1, BoardGeometry.compute(400f, 560f, 3, 3, 84f).rows)
        assertEquals(2, BoardGeometry.compute(400f, 560f, 10, 4, 84f).rows)
    }
}
