package hu.ulpifex.nagyanyacsavar.game

import java.util.PriorityQueue

/**
 * Finds a way to sort a board, or proves that there is none.
 *
 * A best-first search (weighted A*) over the positions; positions that differ only in the order of the bolts
 * count as the same. It only leaves out moves that cannot matter (taking from a finished bolt, moving a whole
 * one-coloured bolt onto an empty one, choosing between two empty bolts), so when it runs out of positions,
 * the board really cannot be sorted. The search stops after [solve]'s budget of examined positions.
 */
object Solver {
    /** Checking a newly dealt level: dealings that need more are dropped. */
    const val GENERATE_BUDGET = 40_000

    /** The hint button: the player waits for this one. */
    const val HINT_BUDGET = 120_000

    /** The quiet check after every move whether the level can still be finished. */
    const val CHECK_BUDGET = 50_000

    sealed interface Result {
        /** [moves] sorts the board; [effort] is the number of positions examined to find it. */
        data class Solved(val moves: List<Move>, val effort: Int) : Result

        data object Unsolvable : Result

        /** The budget ran out (or the search was cancelled) before an answer. */
        data object Unknown : Result
    }

    // A bolt is one Int: its nuts as base-13 digits (colour + 1), the top nut being the lowest digit.
    private const val BASE = 13

    fun solve(board: Board, budget: Int, isCancelled: () -> Boolean = { false }): Result {
        val cap = board.capacity
        val n = board.boltCount
        val start = IntArray(n) { encode(board.bolts[it]) }
        if (isSolved(start, cap)) return Result.Solved(emptyList(), 0)

        val seen = LongSet()
        seen.add(key(start))
        val open = PriorityQueue(64, NodeOrder)
        var serial = 0L
        open.add(Node(start, null, -1, -1, 0, heuristic(start), serial++))
        var expanded = 0
        while (true) {
            val node = open.poll() ?: return Result.Unsolvable
            if (expanded >= budget) return Result.Unknown
            if (expanded and 1023 == 0 && isCancelled()) return Result.Unknown
            expanded++

            val state = node.state
            var firstEmpty = -1
            for (i in 0 until n) {
                if (state[i] == 0) {
                    firstEmpty = i
                    break
                }
            }
            for (from in 0 until n) {
                val source = state[from]
                if (source == 0) continue
                val sourceLength = length(source)
                val group = groupSize(source)
                if (group == sourceLength && sourceLength == cap) continue // a finished bolt
                val color = source % BASE
                for (to in 0 until n) {
                    if (to == from) continue
                    val target = state[to]
                    if (target == 0) {
                        if (to != firstEmpty) continue // all empty bolts are alike
                        if (group == sourceLength) continue // the same position with the bolts swapped
                    } else if (target % BASE != color) {
                        continue
                    }
                    val free = cap - length(target)
                    if (free == 0) continue
                    var a = source
                    var b = target
                    repeat(minOf(group, free)) {
                        a /= BASE
                        b = b * BASE + color
                    }
                    val child = state.copyOf()
                    child[from] = a
                    child[to] = b
                    if (!seen.add(key(child))) continue
                    val next = Node(child, node, from, to, node.g + 1, heuristic(child), serial++)
                    if (isSolved(child, cap)) return Result.Solved(path(next), expanded)
                    open.add(next)
                }
            }
        }
    }

    private class Node(
        val state: IntArray,
        val parent: Node?,
        val from: Int,
        val to: Int,
        val g: Int,
        val h: Int,
        val serial: Long,
    ) {
        val f = g + 2 * h
    }

    private val NodeOrder = Comparator<Node> { x, y ->
        when {
            x.f != y.f -> x.f.compareTo(y.f)
            x.h != y.h -> x.h.compareTo(y.h)
            else -> x.serial.compareTo(y.serial)
        }
    }

    private fun path(last: Node): List<Move> {
        val moves = ArrayList<Move>()
        var node: Node? = last
        while (node?.parent != null) {
            moves += Move(node.from, node.to)
            node = node.parent
        }
        moves.reverse()
        return moves
    }

    private fun encode(nuts: List<Int>): Int {
        var code = 0
        for (color in nuts) code = code * BASE + color + 1
        return code
    }

    private fun length(code: Int): Int {
        var c = code
        var n = 0
        while (c != 0) {
            n++
            c /= BASE
        }
        return n
    }

    private fun groupSize(code: Int): Int {
        val top = code % BASE
        var c = code
        var n = 0
        while (c != 0 && c % BASE == top) {
            n++
            c /= BASE
        }
        return n
    }

    private fun isSolved(state: IntArray, cap: Int): Boolean =
        state.all { it == 0 || (length(it) == cap && groupSize(it) == cap) }

    /**
     * A lower bound of the moves still needed: every run of one colour on a bolt has to move, except, for each
     * colour, the largest run lying at the bottom of a bolt. A move carries one run, so it settles at most one.
     */
    private fun heuristic(state: IntArray): Int {
        var groups = 0
        val bottomRun = IntArray(BASE)
        for (code in state) {
            if (code == 0) continue
            var c = code
            var previous = -1
            var run = 0
            while (c != 0) {
                val digit = c % BASE
                if (digit != previous) {
                    groups++
                    previous = digit
                    run = 1
                } else {
                    run++
                }
                c /= BASE
            }
            if (run > bottomRun[previous]) bottomRun[previous] = run
        }
        var settled = 0
        for (run in bottomRun) if (run > 0) settled++
        return groups - settled
    }

    /** The same for every order of the bolts. A 64-bit hash: two positions sharing one is practically impossible. */
    private fun key(state: IntArray): Long {
        val sorted = state.copyOf()
        sorted.sort()
        var h = 0L
        for (v in sorted) h = mix(h + v + GOLDEN)
        return if (h == 0L) 1L else h
    }

    private const val GOLDEN = -0x61c8864680b583ebL

    private fun mix(value: Long): Long {
        var z = value
        z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
        z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
        return z xor (z ushr 31)
    }

    /** A set of non-zero longs, without boxing. */
    private class LongSet {
        private var table = LongArray(1 shl 12)
        private var size = 0

        /** Adds [value]; false if it was already there. */
        fun add(value: Long): Boolean {
            if (size * 2 >= table.size) grow()
            if (!insert(table, value)) return false
            size++
            return true
        }

        private fun insert(into: LongArray, value: Long): Boolean {
            val mask = into.size - 1
            var i = (value xor (value ushr 32)).toInt() and mask
            while (true) {
                val current = into[i]
                if (current == 0L) {
                    into[i] = value
                    return true
                }
                if (current == value) return false
                i = (i + 1) and mask
            }
        }

        private fun grow() {
            val bigger = LongArray(table.size * 2)
            for (v in table) if (v != 0L) insert(bigger, v)
            table = bigger
        }
    }
}
