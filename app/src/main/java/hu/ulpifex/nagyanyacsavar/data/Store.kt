package hu.ulpifex.nagyanyacsavar.data

import android.content.Context
import androidx.core.content.edit
import hu.ulpifex.nagyanyacsavar.game.SaveFormat
import hu.ulpifex.nagyanyacsavar.game.SavedGame

enum class Background { BLUE, DARK, LIGHT }

/** The size of the texts and buttons. The bolts always fill the space that is left. */
enum class UiSize(val scale: Float) { SMALLER(0.85f), NORMAL(1f), LARGER(1.2f) }

data class Settings(
    val size: UiSize = UiSize.NORMAL,
    /** Every colour also has its own symbol on the nuts. */
    val symbols: Boolean = true,
    /** Arrows over the bolts the lifted nuts may go to. */
    val showTargets: Boolean = true,
    val background: Background = Background.BLUE,
    val sound: Boolean = true,
    val vibration: Boolean = true,
)

/** Settings, progress and the level in progress, kept in the app's own preferences. */
class Store(context: Context) {
    private val prefs = context.getSharedPreferences("nagyanyacsavar", Context.MODE_PRIVATE)

    fun loadSettings(): Settings {
        val defaults = Settings()
        return Settings(
            size = enumOr(prefs.getString(KEY_SIZE, null), defaults.size),
            symbols = prefs.getBoolean(KEY_SYMBOLS, defaults.symbols),
            showTargets = prefs.getBoolean(KEY_TARGETS, defaults.showTargets),
            background = enumOr(prefs.getString(KEY_BACKGROUND, null), defaults.background),
            sound = prefs.getBoolean(KEY_SOUND, defaults.sound),
            vibration = prefs.getBoolean(KEY_VIBRATION, defaults.vibration),
        )
    }

    fun saveSettings(settings: Settings) = prefs.edit {
        putString(KEY_SIZE, settings.size.name)
        putBoolean(KEY_SYMBOLS, settings.symbols)
        putBoolean(KEY_TARGETS, settings.showTargets)
        putString(KEY_BACKGROUND, settings.background.name)
        putBoolean(KEY_SOUND, settings.sound)
        putBoolean(KEY_VIBRATION, settings.vibration)
    }

    /**
     * The highest level 1.0.0 let the player play (it opened the next level after each win). Since 1.1.0 the
     * open levels are kept by [SetapontGate]; this is read only once, to keep those levels open.
     */
    val unlockedBeforePoints: Int
        get() = prefs.getInt(KEY_UNLOCKED, 1).coerceAtLeast(1)

    var completed: Set<Int>
        get() = prefs.getString(KEY_COMPLETED, "").orEmpty()
            .split(',').mapNotNull { it.trim().toIntOrNull() }.toSet()
        set(value) = prefs.edit { putString(KEY_COMPLETED, value.sorted().joinToString(",")) }

    fun loadGame(): SavedGame? = prefs.getString(KEY_GAME, null)?.let(SaveFormat::decode)

    fun saveGame(game: SavedGame?) = prefs.edit {
        if (game == null) remove(KEY_GAME) else putString(KEY_GAME, SaveFormat.encode(game))
    }

    private inline fun <reified T : Enum<T>> enumOr(name: String?, default: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: default

    private companion object {
        const val KEY_SIZE = "size"
        const val KEY_SYMBOLS = "symbols"
        const val KEY_TARGETS = "showTargets"
        const val KEY_BACKGROUND = "background"
        const val KEY_SOUND = "sound"
        const val KEY_VIBRATION = "vibration"
        const val KEY_UNLOCKED = "unlocked"
        const val KEY_COMPLETED = "completed"
        const val KEY_GAME = "game"
    }
}
