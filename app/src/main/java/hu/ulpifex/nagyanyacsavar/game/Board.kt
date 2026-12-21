package hu.ulpifex.nagyanyacsavar.game

/** Moving nuts from one bolt to another. */
data class Move(val from: Int, val to: Int)

/** Why the nuts of a bolt cannot be lifted, or cannot be put on another bolt. */
enum class MoveProblem {
    /** There is nothing on the bolt. */
    EMPTY_SOURCE,

    /** The bolt is already finished: full, and all of one colour. */
    SOURCE_DONE,

    /** The nuts would go back where they came from. */
    SAME_BOLT,

    /** There is no room on the other bolt. */
    TARGET_FULL,

    /** The top nut of the other bolt has a different colour. */
    WRONG_COLOR,
}

/**
 * The bolts and the nuts on them. Each bolt lists its nuts from the bottom up; a nut is the number of its
 * colour (0, 1, 2…). Every colour has exactly [capacity] nuts, so the puzzle is solved when each bolt is either
 * empty or full with nuts of one colour.
 *
 * The rules: the top nut of a bolt can be lifted, together with the nuts of the same colour right under it.
 * They can be put on another bolt that is empty or whose top nut has the same colour, as many of them as fit.
 */
data class Board(val capacity: Int, val bolts: List<List<Int>>) {
    init {
        require(capacity in MIN_CAPACITY..MAX_CAPACITY) { "capacity $capacity" }
        require(bolts.isNotEmpty() && bolts.all { it.size <= capacity && it.all { c -> c in 0 until MAX_COLORS } })
    }

    val boltCount: Int get() = bolts.size

    /** The number of different colours on the board. */
    val colorCount: Int get() = bolts.flatten().toSet().size

    fun top(bolt: Int): Int? = bolts[bolt].lastOrNull()

    /** How many nuts of the top colour lie on top of each other at the top of [bolt]. */
    fun topGroupSize(bolt: Int): Int {
        val nuts = bolts[bolt]
        if (nuts.isEmpty()) return 0
        val color = nuts.last()
        var count = 0
        for (i in nuts.indices.reversed()) {
            if (nuts[i] != color) break
            count++
        }
        return count
    }

    fun freeSpace(bolt: Int): Int = capacity - bolts[bolt].size

    /** A finished bolt: full, and all of one colour. */
    fun isComplete(bolt: Int): Boolean {
        val nuts = bolts[bolt]
        return nuts.size == capacity && nuts.all { it == nuts[0] }
    }

    val completeCount: Int get() = bolts.indices.count(::isComplete)

    val isSolved: Boolean get() = bolts.indices.all { bolts[it].isEmpty() || isComplete(it) }

    /** Whether the nuts on top of [bolt] may be lifted; null if they may. */
    fun liftProblem(bolt: Int): MoveProblem? = when {
        bolts[bolt].isEmpty() -> MoveProblem.EMPTY_SOURCE
        isComplete(bolt) -> MoveProblem.SOURCE_DONE
        else -> null
    }

    /** Whether the nuts on top of [from] may be put on [to]; null if they may. */
    fun moveProblem(from: Int, to: Int): MoveProblem? {
        liftProblem(from)?.let { return it }
        if (from == to) return MoveProblem.SAME_BOLT
        if (freeSpace(to) == 0) return MoveProblem.TARGET_FULL
        val target = top(to)
        if (target != null && target != top(from)) return MoveProblem.WRONG_COLOR
        return null
    }

    fun canMove(from: Int, to: Int): Boolean = moveProblem(from, to) == null

    /** How many nuts go over: the whole group of the same colour on top of [from], or as many as fit on [to]. */
    fun movedCount(from: Int, to: Int): Int = minOf(topGroupSize(from), freeSpace(to))

    fun move(from: Int, to: Int): Board {
        require(canMove(from, to)) { "illegal move $from -> $to: ${moveProblem(from, to)}" }
        val count = movedCount(from, to)
        val color = bolts[from].last()
        return Board(
            capacity,
            bolts.mapIndexed { i, nuts ->
                when (i) {
                    from -> nuts.subList(0, nuts.size - count).toList()
                    to -> nuts + List(count) { color }
                    else -> nuts
                }
            },
        )
    }

    fun move(move: Move): Board = move(move.from, move.to)

    /** The bolts on which the nuts lifted from [from] may be put. */
    fun targetsFor(from: Int): List<Int> = bolts.indices.filter { canMove(from, it) }

    fun hasAnyMove(): Boolean = bolts.indices.any { from -> bolts.indices.any { to -> canMove(from, to) } }

    /** Every colour from 0 up has exactly [capacity] nuts: a board a game can be played on. */
    val isWellFormed: Boolean
        get() {
            val counts = bolts.flatten().groupingBy { it }.eachCount()
            return counts.isNotEmpty() &&
                counts.keys == (0 until counts.size).toSet() &&
                counts.values.all { it == capacity }
        }

    companion object {
        const val MIN_CAPACITY = 2
        const val MAX_CAPACITY = 5

        /** As many as there are colours with their own symbol. */
        const val MAX_COLORS = 12
    }
}
