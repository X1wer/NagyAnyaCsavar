package hu.ulpifex.nagyanyacsavar.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class BoardTest {
    private fun board(cap: Int, vararg bolts: String) =
        Board(cap, bolts.map { b -> b.map { it - 'a' } })

    @Test
    fun liftsTheWholeTopGroupOfOneColour() {
        val b = board(4, "abbb", "a", "")
        assertEquals(3, b.topGroupSize(0))
        val after = b.move(0, 2)
        assertEquals(listOf(0), after.bolts[0])
        assertEquals(listOf(1, 1, 1), after.bolts[2])
    }

    @Test
    fun movesOnlyAsManyAsFit() {
        val b = board(4, "abbb", "aab", "c")
        assertEquals(1, b.movedCount(0, 1))
        val after = b.move(0, 1)
        assertEquals(listOf(0, 1, 1), after.bolts[0])
        assertEquals(listOf(0, 0, 1, 1), after.bolts[1])
    }

    @Test
    fun refusesWrongColourFullTargetAndFinishedBolts() {
        val b = board(3, "aab", "abb", "ccc", "", "a")
        assertEquals(MoveProblem.WRONG_COLOR, b.moveProblem(0, 4))
        assertEquals(MoveProblem.TARGET_FULL, b.moveProblem(0, 1))
        assertEquals(MoveProblem.SOURCE_DONE, b.moveProblem(2, 3))
        assertEquals(MoveProblem.EMPTY_SOURCE, b.moveProblem(3, 0))
        assertEquals(MoveProblem.SAME_BOLT, b.moveProblem(0, 0))
        assertNull(b.moveProblem(0, 3))
        assertNull(b.moveProblem(4, 3))
        assertEquals(listOf(3), b.targetsFor(0))
    }

    @Test
    fun solvedWhenEveryBoltIsEmptyOrFullOfOneColour() {
        assertTrue(board(3, "aaa", "", "bbb").isSolved)
        assertFalse(board(3, "aa", "a", "bbb").isSolved)
        assertFalse(board(3, "aab", "abb", "").isSolved)
        assertEquals(1, board(3, "aaa", "abb", "b").completeCount)
    }

    @Test
    fun wellFormedOnlyWithFullSetsOfEachColour() {
        assertTrue(board(3, "aab", "abb", "").isWellFormed)
        assertFalse(board(3, "aab", "ab", "").isWellFormed)
        assertFalse(board(3, "aac", "acc", "").isWellFormed) // colour 1 is missing
    }
}

class SolverTest {
    private fun board(cap: Int, vararg bolts: String) =
        Board(cap, bolts.map { b -> b.map { it - 'a' } })

    private fun replay(start: Board, moves: List<Move>): Board =
        moves.fold(start) { b, m ->
            assertTrue("illegal move $m on ${b.bolts}", b.canMove(m.from, m.to))
            b.move(m)
        }

    @Test
    fun solvesSmallBoardsWithLegalMoves() {
        val start = board(3, "aba", "bab", "")
        val result = Solver.solve(start, 10_000)
        assertTrue(result is Solver.Result.Solved)
        assertTrue(replay(start, (result as Solver.Result.Solved).moves).isSolved)
    }

    @Test
    fun recognisesASolvedBoard() {
        val result = Solver.solve(board(3, "aaa", "bbb", ""), 10)
        assertEquals(Solver.Result.Solved(emptyList(), 0), result)
    }

    @Test
    fun provesThatAStuckBoardCannotBeSorted() {
        // No empty bolt, every top differs from the others and every bolt is full: no move at all.
        val stuck = board(2, "ab", "bc", "ca")
        assertFalse(stuck.hasAnyMove())
        assertEquals(Solver.Result.Unsolvable, Solver.solve(stuck, 10_000))
        // Boards with moves that still lead nowhere are covered by the comparison with the exhaustive search.
    }

    @Test
    fun answersUnknownWhenTheBudgetRunsOut() {
        val params = Levels.paramsFor(40)
        val board = Generator.deal(params, Random(5))
        assertEquals(Solver.Result.Unknown, Solver.solve(board, 1))
    }

    @Test
    fun agreesWithAnExhaustiveSearchOnSmallRandomBoards() {
        val random = Random(42)
        var solvable = 0
        var unsolvable = 0
        repeat(300) {
            val colors = 2 + random.nextInt(3)
            val cap = 2 + random.nextInt(3)
            val empty = random.nextInt(2)
            val b = Generator.deal(LevelParams(colors, cap, empty, 1, Pick.EASIEST), random)
            val expected = bruteForceSolvable(b)
            when (val result = Solver.solve(b, 1_000_000)) {
                is Solver.Result.Solved -> {
                    assertTrue("solver found a solution for an unsolvable board ${b.bolts}", expected)
                    assertTrue(replay(b, result.moves).isSolved)
                    solvable++
                }
                Solver.Result.Unsolvable -> {
                    assertFalse("solver gave up on a solvable board ${b.bolts}", expected)
                    unsolvable++
                }
                Solver.Result.Unknown -> error("budget too small for ${b.bolts}")
            }
        }
        assertTrue(solvable > 50 && unsolvable > 20)
    }

    /** Plain breadth-first search over every legal move, no tricks. */
    private fun bruteForceSolvable(start: Board): Boolean {
        val seen = HashSet<List<List<Int>>>()
        val queue = ArrayDeque<Board>()
        queue += start
        seen += start.bolts
        while (queue.isNotEmpty()) {
            val b = queue.removeFirst()
            if (b.isSolved) return true
            for (from in b.bolts.indices) for (to in b.bolts.indices) {
                if (!b.canMove(from, to)) continue
                val next = b.move(from, to)
                if (seen.add(next.bolts)) queue += next
            }
        }
        return false
    }
}

class GeneratorTest {
    @Test
    fun theSameLevelIsAlwaysDealtTheSameWay() {
        assertEquals(Generator.generate(12), Generator.generate(12))
    }

    @Test
    fun levelsUseTheirParametersAndCanBeFinished() {
        for (level in 1..80) {
            val params = Levels.paramsFor(level)
            val board = Generator.generate(level)
            assertEquals(params.bolts, board.boltCount)
            assertEquals(params.capacity, board.capacity)
            assertEquals(params.colors, board.colorCount)
            assertTrue(board.isWellFormed)
            assertFalse("level $level starts with a finished bolt", board.bolts.indices.any(board::isComplete))
            assertNotFallback(level, board, params)
            val result = Solver.solve(board, Solver.HINT_BUDGET * 4)
            assertTrue("level $level is not solvable", result is Solver.Result.Solved)
            val moves = (result as Solver.Result.Solved).moves
            assertTrue(moves.fold(board) { b, m -> b.move(m) }.isSolved)
        }
    }

    private fun assertNotFallback(level: Int, board: Board, params: LevelParams) {
        assertFalse("level $level needed the fallback", board == Generator.fallback(params))
    }

    @Test
    fun levelsGetHarderStepByStep() {
        var previousBolts = 0
        for (level in 1..40) {
            val p = Levels.paramsFor(level)
            if (Levels.isTight(level)) continue
            assertTrue(p.bolts >= previousBolts)
            assertTrue(p.bolts <= 12)
            previousBolts = p.bolts
        }
        for (level in 41..200) assertTrue(Levels.paramsFor(level).bolts <= 12)
        assertTrue((1..34).none(Levels::isTight))
        assertEquals(1, Levels.paramsFor(35).emptyBolts)
    }

    @Test
    fun theFallbackIsSolvable() {
        for (colors in 2..10) for (cap in 3..5) {
            val b = Generator.fallback(LevelParams(colors, cap, 1, 1, Pick.EASIEST))
            assertTrue(b.isWellFormed)
            assertTrue(Solver.solve(b, 200_000) is Solver.Result.Solved)
        }
    }

    @Test
    fun laterLevelsAreGeneratedQuickly() {
        val started = System.nanoTime()
        for (level in 100..110) assertNotNull(Generator.generate(level))
        val perLevelMs = (System.nanoTime() - started) / 1_000_000 / 11
        assertTrue("a level took $perLevelMs ms on average", perLevelMs < 1500)
    }
}

class SaveFormatTest {
    @Test
    fun roundTrip() {
        val initial = Generator.generate(5)
        val moves = (Solver.solve(initial, 100_000) as Solver.Result.Solved).moves
        val history = moves.take(3).runningFold(initial) { b, m -> b.move(m) }
        val current = history.last()
        val game = SavedGame(5, initial, current, history.dropLast(1))
        assertEquals(game, SaveFormat.decode(SaveFormat.encode(game)))
    }

    @Test
    fun emptyBoltsAndEmptyHistorySurvive() {
        val b = Board(3, listOf(listOf(0, 1, 0), emptyList(), listOf(1, 0, 1), emptyList()))
        val game = SavedGame(2, b, b, emptyList())
        assertEquals(game, SaveFormat.decode(SaveFormat.encode(game)))
    }

    @Test
    fun rejectsDamagedText() {
        assertNull(SaveFormat.decode(""))
        assertNull(SaveFormat.decode("1|x|3|a|a|"))
        assertNull(SaveFormat.decode("1|2|3|aab/abb|aab/ab|")) // a nut went missing
        assertNull(SaveFormat.decode("9|2|3|aab/abb/|aab/abb/|"))
    }
}
