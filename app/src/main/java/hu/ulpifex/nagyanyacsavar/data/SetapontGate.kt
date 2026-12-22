package hu.ulpifex.nagyanyacsavar.data

import android.content.Context
import android.content.Intent
import hu.ulpifex.setapont.client.SetapontClient
import hu.ulpifex.setapont.client.SetapontLevelGate

/**
 * [LevelGate] on the phone: Sétapont's own client (SetapontClient.kt, copied unchanged from the Sétapont
 * repository). Its state is kept in the game's own preferences file [PREFS] (another name only in tests).
 */
class SetapontGate(context: Context, prefsName: String = PREFS) : LevelGate {
    private val client = SetapontClient(context)
    private val gate = SetapontLevelGate(context, client, freePerDay = Unlocker.FREE_PER_DAY, prefsName = prefsName)

    override val unlockedUpTo: Int get() = gate.unlockedUpTo

    override fun freeLeftToday(): Int = gate.freeLeftToday()

    override val hasPendingPurchase: Boolean get() = gate.hasPendingPurchase

    override fun openFreeLevel(): Boolean = gate.openFreeLevel()

    override fun status(): SetapontClient.Status? = client.status()

    override fun buyLevels(): SetapontClient.Spend = gate.buyLevels()

    override fun recoverPending(): SetapontClient.Spend? = gate.recoverPending()

    override fun adoptOpenLevelsOnce(highestOpen: Int) = gate.adoptOpenLevelsOnce(highestOpen)

    /** Opens Sétapont, or null if the genuine one is not installed. */
    fun openIntent(): Intent? = client.openIntent()

    companion object {
        const val PREFS = "setapont_gate"
    }
}
