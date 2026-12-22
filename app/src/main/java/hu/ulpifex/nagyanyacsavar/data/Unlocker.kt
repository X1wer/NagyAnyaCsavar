package hu.ulpifex.nagyanyacsavar.data

import hu.ulpifex.setapont.client.SetapontClient

/**
 * Which levels are open: the game's side of Sétapont's rules (SetapontLevelGate + SetapontClient, see
 * [SetapontGate]). An interface, so that the rules below can be tested without a phone.
 */
interface LevelGate {
    /** The highest open level (at least 1). */
    val unlockedUpTo: Int

    fun freeLeftToday(): Int

    /** An earlier purchase is not settled yet: no new one starts until Sétapont tells what became of it. */
    val hasPendingPurchase: Boolean

    /** Opens the next locked level with today's free allowance; false if none is left today. */
    fun openFreeLevel(): Boolean

    /** Blocking: Sétapont's balance and rules, or null if it is not installed (or not the genuine one). */
    fun status(): SetapontClient.Status?

    /** Blocking: spends one point for the levels after [unlockedUpTo]. Only after the player said yes. */
    fun buyLevels(): SetapontClient.Spend

    /** Blocking: settles a purchase that was interrupted earlier; null if there was none. */
    fun recoverPending(): SetapontClient.Spend?

    /** Keeps open the levels that could be played before the points came; only the very first call counts. */
    fun adoptOpenLevelsOnce(highestOpen: Int)
}

/** What happens when the player wants to play a level. */
sealed interface Access {
    /** Open (or a finished level, played again for free): start it. */
    data object Open : Access

    /** Locked, and not the next one: only the first locked level can be opened. */
    data object NotNext : Access

    /** Opened just now with today's free allowance; [leftToday] free ones are left for today. */
    data class Free(val leftToday: Int) : Access

    /** Nothing free is left today and Sétapont is not there: no more new levels today. */
    data object NoMoreToday : Access

    /** Sétapont cannot be reached while an earlier purchase is still unsettled: try again a little later. */
    data object PendingPurchase : Access

    /** Sétapont is there, but there is no point to spend yet. */
    data class NotEnoughPoints(val stepsToNextPoint: Int) : Access

    /** Ask the player (big Yes / No): open levels [first]–[last] for one point? [balance] points are there now. */
    data class Ask(val first: Int, val last: Int, val balance: Int) : Access
}

/** The outcome of a purchase the player said yes to. */
sealed interface Purchase {
    /** One point was spent (or an interrupted earlier purchase was found booked): [first]–[last] are open. */
    data class Opened(val first: Int, val last: Int, val balance: Int) : Purchase

    /** The points ran out meanwhile (for example in the other game). Nothing was taken. */
    data object NotEnoughPoints : Purchase

    /** Sétapont is not there, or refused the game. Nothing was taken. */
    data object Unavailable : Purchase

    /**
     * The purchase (this one, or an earlier one still pending) cannot be settled now: Sétapont is not reachable or
     * the call broke off. It stays pending, is never booked twice, and is settled at the next try.
     */
    data object TryLater : Purchase

    /** A program error (a bad request); nothing was taken. */
    data object Failed : Purchase
}

/**
 * The rules of opening levels, as the user set them: every day [FREE_PER_DAY] new levels open for free, also
 * without Sétapont; beyond that one Sétapont point opens the next ten, only after the player said yes. Open and
 * finished levels are always free to play. Calls marked blocking must run off the main thread.
 */
class Unlocker(private val gate: LevelGate) {
    val unlockedUpTo: Int get() = gate.unlockedUpTo

    fun isOpen(level: Int): Boolean = level <= gate.unlockedUpTo

    fun freeLeftToday(): Int = gate.freeLeftToday()

    /**
     * Blocking. At every start: keeps the levels reached before (only the first time matters) and settles an
     * interrupted purchase. Returns the levels such a purchase opened just now, if any.
     */
    fun start(highestOpenBefore: Int): Purchase.Opened? {
        gate.adoptOpenLevelsOnce(openAtFirstStart(highestOpenBefore))
        return gate.recoverPending()?.let(::purchase) as? Purchase.Opened
    }

    /** Blocking (it may ask Sétapont). Opens [level] with the free allowance if that is what it takes. */
    fun access(level: Int): Access {
        val next = gate.unlockedUpTo + 1
        return when {
            level < next -> Access.Open
            level != next -> Access.NotNext
            gate.openFreeLevel() -> Access.Free(gate.freeLeftToday())
            else -> {
                val status = gate.status()
                    ?: return if (gate.hasPendingPurchase) Access.PendingPurchase else Access.NoMoreToday
                if (status.balance < 1) {
                    Access.NotEnoughPoints(status.stepsToNextPoint.coerceAtLeast(0))
                } else {
                    Access.Ask(next, next + status.levelsPerPoint.coerceAtLeast(1) - 1, status.balance)
                }
            }
        }
    }

    /** Blocking. Only after the player said yes to [Access.Ask]. */
    fun buy(): Purchase {
        val outcome = purchase(gate.buyLevels())
        // Whatever the answer, while a purchase is still pending the point may be spent already: "try later".
        return if (outcome !is Purchase.Opened && gate.hasPendingPurchase) Purchase.TryLater else outcome
    }

    private fun purchase(r: SetapontClient.Spend): Purchase = when (r.result) {
        SetapontClient.Result.OK, SetapontClient.Result.ALREADY_DONE ->
            Purchase.Opened(r.firstLevel, r.lastLevel, r.balance)
        SetapontClient.Result.NOT_ENOUGH_POINTS -> Purchase.NotEnoughPoints
        SetapontClient.Result.NOT_INSTALLED, SetapontClient.Result.NOT_ALLOWED -> Purchase.Unavailable
        SetapontClient.Result.UNAVAILABLE -> Purchase.TryLater
        SetapontClient.Result.NOT_FOUND, SetapontClient.Result.BAD_REQUEST -> Purchase.Failed
    }

    companion object {
        /** New levels that open for free every day, in this game (the user's rule). */
        const val FREE_PER_DAY = 2

        /** The first start of 1.1.0 leaves at least this many levels open (the user's rule; they are easy ones). */
        const val FIRST_OPEN_LEVELS = 10

        /** The highest open level after the first start: what was reached in 1.0.0, but at least the first ten. */
        fun openAtFirstStart(highestOpenBefore: Int): Int = maxOf(highestOpenBefore, FIRST_OPEN_LEVELS)

        /**
         * The level the big Play button offers: the first one not finished yet, or the first locked one when
         * every open level is finished.
         */
        fun firstUnfinished(completed: Set<Int>, unlockedUpTo: Int): Int {
            var level = 1
            while (level <= unlockedUpTo && level in completed) level++
            return level
        }
    }
}
