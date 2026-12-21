package hu.ulpifex.nagyanyacsavar.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import hu.ulpifex.nagyanyacsavar.data.Settings
import hu.ulpifex.nagyanyacsavar.data.Store
import hu.ulpifex.nagyanyacsavar.game.Board
import hu.ulpifex.nagyanyacsavar.game.Generator
import hu.ulpifex.nagyanyacsavar.game.MoveProblem
import hu.ulpifex.nagyanyacsavar.game.SaveFormat
import hu.ulpifex.nagyanyacsavar.game.SavedGame
import hu.ulpifex.nagyanyacsavar.game.Solver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class Screen { HOME, LEVELS, GAME, SETTINGS, HELP }

data class GameState(
    val level: Int,
    val initial: Board,
    val board: Board,
    /** The bolt whose top nuts are lifted. */
    val lifted: Int? = null,
    /** Where the hint says the lifted nuts should go. */
    val hintTarget: Int? = null,
    /** The quiet check found that this position can no longer be sorted. */
    val deadEnd: Boolean = false,
    /** The last move, for its animation. */
    val flight: Flight? = null,
) {
    val won: Boolean get() = board.isSolved
}

enum class MessageKind {
    EMPTY_SOURCE, SOURCE_DONE, TARGET_FULL, WRONG_COLOR, NOTHING_TO_UNDO,
    THINKING, HINT, HINT_LOST, HINT_UNKNOWN, BOLT_DONE, RESTARTED, AT_START,
}

data class Message(val kind: MessageKind, val serial: Int)

sealed interface GameEvent {
    data object Lifted : GameEvent
    data class Refused(val bolt: Int) : GameEvent
    data class Placed(val finishedBolt: Boolean) : GameEvent
}

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val store = Store(app)
    private val sounds = Sounds(app)

    var screen by mutableStateOf(Screen.HOME)
        private set
    var settings by mutableStateOf(store.loadSettings())
        private set
    var unlocked by mutableIntStateOf(store.unlocked)
        private set
    var completed by mutableStateOf(store.completed)
        private set
    var game by mutableStateOf<GameState?>(null)
        private set

    /** The level being dealt, while the screen waits for it. */
    var loadingLevel by mutableStateOf<Int?>(null)
        private set
    var message by mutableStateOf<Message?>(null)
        private set
    var canUndo by mutableStateOf(false)
        private set

    private val history = ArrayList<Board>()
    private var serial = 0
    private var levelJob: Job? = null
    private var hintJob: Job? = null
    private var checkJob: Job? = null

    private val _events = MutableSharedFlow<GameEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<GameEvent> get() = _events

    init {
        sounds.enabled = settings.sound
        store.loadGame()?.let { saved ->
            game = GameState(saved.level, saved.initial, saved.current)
            history += saved.history
            canUndo = history.isNotEmpty()
            checkDeadEnd()
        }
    }

    /** The level the big button on the home screen opens. */
    val nextLevel: Int get() = loadingLevel ?: game?.takeIf { !it.won }?.level ?: unlocked

    val hasGameInProgress: Boolean get() = game?.let { !it.won } == true

    fun open(target: Screen) {
        screen = target
    }

    fun back() {
        game?.let { if (it.lifted != null) game = it.copy(lifted = null, hintTarget = null) }
        screen = Screen.HOME
    }

    fun updateSettings(new: Settings) {
        settings = new
        sounds.enabled = new.sound
        store.saveSettings(new)
    }

    fun continueGame() {
        if (hasGameInProgress || loadingLevel != null) screen = Screen.GAME else startLevel(unlocked)
    }

    fun playLevel(level: Int) {
        val current = game
        if (current != null && !current.won && current.level == level) screen = Screen.GAME else startLevel(level)
    }

    fun startLevel(level: Int) {
        levelJob?.cancel()
        hintJob?.cancel()
        checkJob?.cancel()
        history.clear()
        canUndo = false
        message = null
        game = null
        loadingLevel = level
        screen = Screen.GAME
        levelJob = viewModelScope.launch {
            val board = withContext(Dispatchers.Default) { Generator.generate(level) }
            game = GameState(level, board, board)
            loadingLevel = null
            persist()
        }
    }

    fun startNextLevel() = startLevel((game?.level ?: 0) + 1)

    fun tap(bolt: Int) {
        val g = game ?: return
        if (g.won) return
        hintJob?.cancel()
        val lifted = g.lifted
        if (lifted == null) {
            val problem = g.board.liftProblem(bolt)
            if (problem != null) {
                refuse(bolt, problem)
                return
            }
            game = g.copy(lifted = bolt, hintTarget = null)
            if (message?.kind != MessageKind.BOLT_DONE) message = null
            sounds.play(Sounds.Effect.LIFT)
            _events.tryEmit(GameEvent.Lifted)
            return
        }
        if (bolt == lifted) {
            game = g.copy(lifted = null, hintTarget = null)
            message = null
            sounds.play(Sounds.Effect.PLACE)
            return
        }
        val problem = g.board.moveProblem(lifted, bolt)
        if (problem != null) {
            refuse(bolt, problem)
            return
        }
        val count = g.board.movedCount(lifted, bolt)
        val color = g.board.top(lifted)!!
        history += g.board
        if (history.size > MAX_HISTORY) history.removeAt(0)
        val next = g.board.move(lifted, bolt)
        val finished = next.isComplete(bolt)
        game = g.copy(
            board = next,
            lifted = null,
            hintTarget = null,
            deadEnd = false,
            flight = Flight(lifted, bolt, count, color, ++serial),
        )
        _events.tryEmit(GameEvent.Placed(finished))
        if (next.isSolved) {
            message = null
            sounds.play(Sounds.Effect.WIN)
            history.clear()
            completeLevel(g.level)
        } else {
            if (finished) {
                show(MessageKind.BOLT_DONE)
                sounds.play(Sounds.Effect.DONE)
            } else {
                message = null
                sounds.play(Sounds.Effect.PLACE)
            }
            checkDeadEnd()
        }
        canUndo = history.isNotEmpty()
        persist()
    }

    private fun refuse(bolt: Int, problem: MoveProblem) {
        show(
            when (problem) {
                MoveProblem.EMPTY_SOURCE -> MessageKind.EMPTY_SOURCE
                MoveProblem.SOURCE_DONE -> MessageKind.SOURCE_DONE
                MoveProblem.TARGET_FULL -> MessageKind.TARGET_FULL
                MoveProblem.WRONG_COLOR, MoveProblem.SAME_BOLT -> MessageKind.WRONG_COLOR
            }
        )
        sounds.play(Sounds.Effect.WRONG)
        _events.tryEmit(GameEvent.Refused(bolt))
    }

    private fun completeLevel(level: Int) {
        completed = completed + level
        store.completed = completed
        if (level + 1 > unlocked) {
            unlocked = level + 1
            store.unlocked = unlocked
        }
    }

    fun undo() {
        val g = game ?: return
        if (g.won) return
        hintJob?.cancel()
        if (history.isEmpty()) {
            if (g.lifted != null) game = g.copy(lifted = null, hintTarget = null)
            show(MessageKind.NOTHING_TO_UNDO)
            return
        }
        val previous = history.removeAt(history.lastIndex)
        game = g.copy(board = previous, lifted = null, hintTarget = null, deadEnd = false, flight = null)
        canUndo = history.isNotEmpty()
        message = null
        sounds.play(Sounds.Effect.PLACE)
        checkDeadEnd()
        persist()
    }

    /** Back to the start of the level; the undo button can bring the position back. */
    fun restart() {
        val g = game ?: return
        if (g.won) return
        hintJob?.cancel()
        if (g.board == g.initial) {
            if (g.lifted != null) game = g.copy(lifted = null, hintTarget = null)
            show(MessageKind.AT_START)
            return
        }
        history += g.board
        game = g.copy(board = g.initial, lifted = null, hintTarget = null, deadEnd = false, flight = null)
        canUndo = true
        show(MessageKind.RESTARTED)
        sounds.play(Sounds.Effect.PLACE)
        checkDeadEnd()
        persist()
    }

    /** Lifts the nuts that should move next and points at their place. */
    fun hint() {
        val g = game ?: return
        if (g.won) return
        hintJob?.cancel()
        show(MessageKind.THINKING)
        val board = g.board
        hintJob = viewModelScope.launch {
            val result = withContext(Dispatchers.Default) { Solver.solve(board, Solver.HINT_BUDGET) { !isActive } }
            val now = game ?: return@launch
            if (now.board != board) return@launch // the position changed meanwhile
            when (result) {
                is Solver.Result.Solved -> {
                    val move = result.moves.first()
                    game = now.copy(lifted = move.from, hintTarget = move.to)
                    show(MessageKind.HINT)
                    sounds.play(Sounds.Effect.LIFT)
                    _events.tryEmit(GameEvent.Lifted)
                }
                Solver.Result.Unsolvable -> {
                    game = now.copy(lifted = null, hintTarget = null, deadEnd = true)
                    show(MessageKind.HINT_LOST)
                }
                Solver.Result.Unknown -> show(MessageKind.HINT_UNKNOWN)
            }
        }
    }

    /** Looks in the background whether the position can still be sorted, so a hopeless one is pointed out. */
    private fun checkDeadEnd() {
        checkJob?.cancel()
        val g = game ?: return
        if (g.won) return
        val board = g.board
        checkJob = viewModelScope.launch {
            val result = withContext(Dispatchers.Default) { Solver.solve(board, Solver.CHECK_BUDGET) { !isActive } }
            val now = game ?: return@launch
            if (result == Solver.Result.Unsolvable && now.board == board && !now.deadEnd) {
                game = now.copy(deadEnd = true)
            }
        }
    }

    fun clearMessage(shown: Message) {
        if (message == shown) message = null
    }

    private fun show(kind: MessageKind) {
        message = Message(kind, ++serial)
    }

    private fun persist() {
        val g = game
        store.saveGame(if (g == null || g.won) null else SavedGame(g.level, g.initial, g.board, history.toList()))
    }

    override fun onCleared() {
        sounds.release()
    }

    private companion object {
        const val MAX_HISTORY = SaveFormat.MAX_HISTORY
    }
}
