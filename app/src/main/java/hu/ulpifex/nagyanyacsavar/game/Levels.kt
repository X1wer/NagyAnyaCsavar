package hu.ulpifex.nagyanyacsavar.game

import kotlin.random.Random

/** Which of the checked dealings a level gets: the one that took the solver the least or the most work. */
enum class Pick { EASIEST, MIDDLE, HARDEST }

data class LevelParams(
    val colors: Int,
    val capacity: Int,
    val emptyBolts: Int,
    /** How many solvable dealings are compared before one is chosen. */
    val candidates: Int,
    val pick: Pick,
) {
    val bolts: Int get() = colors + emptyBolts
}

/**
 * The levels get harder slowly: first more colours (and so more bolts), later taller bolts and dealings that need
 * more thinking. At most 12 bolts, so that the nuts stay large even on a small phone.
 *
 * With two empty bolts every dealing can be sorted and there is always room to try things. From level 35 every
 * fifth level is a tight one with a single empty bolt: most dealings cannot be sorted then, and the ones that can
 * need some planning ahead.
 */
object Levels {
    /** How many levels the level list shows at least. */
    const val LISTED = 60

    fun isTight(level: Int): Boolean = level >= 35 && level % 5 == 0

    fun paramsFor(level: Int): LevelParams {
        require(level >= 1)
        if (isTight(level)) {
            return LevelParams(
                colors = if (level < 60) 6 else 7,
                capacity = 4,
                emptyBolts = 1,
                candidates = 3,
                pick = Pick.HARDEST,
            )
        }
        val (colors, capacity) = when {
            level == 1 -> 2 to 3
            level == 2 -> 3 to 3
            level <= 4 -> 3 to 4
            level <= 7 -> 4 to 4
            level <= 11 -> 5 to 4
            level <= 16 -> 6 to 4
            level <= 22 -> 7 to 4
            level <= 30 -> 8 to 4
            level <= 40 -> 9 to 4
            // From here on, in every ten levels: seven with ten colours, then three with taller bolts.
            (level - 41) % 10 < 7 -> 10 to 4
            else -> 7 to 5
        }
        return LevelParams(
            colors = colors,
            capacity = capacity,
            emptyBolts = if (level == 1) 1 else 2,
            candidates = when {
                level <= 30 -> 3
                level <= 60 -> 6
                else -> 10
            },
            pick = when {
                level <= 10 -> Pick.EASIEST
                level <= 30 -> Pick.MIDDLE
                else -> Pick.HARDEST
            },
        )
    }
}

/**
 * Deals the nuts of a level at random and keeps only dealings the [Solver] can sort, so every level can be
 * finished. The same level number always gives the same dealing.
 */
object Generator {
    private const val MAX_ATTEMPTS = 300

    fun generate(level: Int): Board {
        val params = Levels.paramsFor(level)
        val random = Random(seedFor(level))
        val found = ArrayList<Pair<Board, Int>>()
        var attempts = 0
        while (found.size < params.candidates && attempts < MAX_ATTEMPTS) {
            attempts++
            val board = deal(params, random)
            if (board.bolts.indices.any(board::isComplete)) continue
            val result = Solver.solve(board, Solver.GENERATE_BUDGET)
            if (result is Solver.Result.Solved) found += board to result.effort
        }
        if (found.isEmpty()) return fallback(params)
        found.sortBy { it.second }
        val index = when (params.pick) {
            Pick.EASIEST -> 0
            Pick.MIDDLE -> found.size / 2
            Pick.HARDEST -> found.lastIndex
        }
        return found[index].first
    }

    /** The full bolts first, the empty ones at the end. */
    fun deal(params: LevelParams, random: Random): Board {
        val cap = params.capacity
        val nuts = MutableList(params.colors * cap) { it / cap }
        nuts.shuffle(random)
        val bolts = List(params.colors) { b -> nuts.subList(b * cap, (b + 1) * cap).toList() } +
            List(params.emptyBolts) { emptyList() }
        return Board(cap, bolts)
    }

    /**
     * Never needed in practice (the tests check the levels), but always solvable: each bolt has its own colour
     * with the next colour's nut on top; with one empty bolt the chain sorts itself.
     */
    fun fallback(params: LevelParams): Board {
        val cap = params.capacity
        val n = params.colors
        val bolts = List(n) { b -> List(cap - 1) { b } + ((b + 1) % n) } + List(params.emptyBolts) { emptyList() }
        return Board(cap, bolts)
    }

    private fun seedFor(level: Int): Long = 0x4E41_4759_4353_5641L xor (level.toLong() * 0x9E37_79B9L)
}
