package hu.ulpifex.nagyanyacsavar.game

/** A level in progress, as it is kept between two sessions: where it started, where it is, and the undo steps. */
data class SavedGame(val level: Int, val initial: Board, val current: Board, val history: List<Board>)

/**
 * A short text form: "1|level|capacity|initial|current|history". A board is its bolts separated by '/', a bolt
 * its nuts from the bottom up as letters ('a' = colour 0); the history boards are separated by ';'.
 */
object SaveFormat {
    private const val VERSION = "1"

    /** Older undo steps are dropped beyond this many. */
    const val MAX_HISTORY = 200

    fun encode(game: SavedGame): String = listOf(
        VERSION,
        game.level.toString(),
        game.initial.capacity.toString(),
        encodeBoard(game.initial),
        encodeBoard(game.current),
        game.history.takeLast(MAX_HISTORY).joinToString(";", transform = ::encodeBoard),
    ).joinToString("|")

    fun decode(text: String): SavedGame? = runCatching {
        val parts = text.split('|')
        if (parts.size != 6 || parts[0] != VERSION) return null
        val level = parts[1].toInt()
        val capacity = parts[2].toInt()
        val initial = decodeBoard(parts[3], capacity)
        val current = decodeBoard(parts[4], capacity)
        val history = if (parts[5].isEmpty()) emptyList() else parts[5].split(';').map { decodeBoard(it, capacity) }
        require(level >= 1)
        val all = listOf(initial, current) + history
        require(all.all { it.isWellFormed && it.boltCount == initial.boltCount && it.colorCount == initial.colorCount })
        SavedGame(level, initial, current, history)
    }.getOrNull()

    fun encodeBoard(board: Board): String =
        board.bolts.joinToString("/") { nuts -> nuts.joinToString("") { ('a' + it).toString() } }

    fun decodeBoard(text: String, capacity: Int): Board =
        Board(capacity, text.split('/').map { bolt -> bolt.map { ch -> ch - 'a' } })
}
