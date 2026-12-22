package hu.ulpifex.nagyanyacsavar.data

import hu.ulpifex.setapont.client.SetapontClient
import hu.ulpifex.setapont.client.SetapontClient.Result
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A gate that keeps Sétapont's contract (INTEGRACIO.md in the Sétapont repository, client version 3): two free
 * levels a day, one point = [levelsPerPoint] levels, a purchase id booked only once, a pending purchase kept until
 * Sétapont gives a definite answer about it.
 */
private class FakeGate(
    var unlocked: Int = 1,
    var installed: Boolean = false,
    var balance: Int = 0,
    var levelsPerPoint: Int = 10,
    var stepsToNextPoint: Int = 1000,
) : LevelGate {
    var day = 1
    private var freeDay = 0
    private var freeUsed = 0
    private var adopted = false

    /** Sétapont booked the purchase, but the answer got lost on the way (the next call finds it). */
    var loseNextAnswer = false
    private var pendingBooked: SetapontClient.Spend? = null
    var forcedResult: Result? = null

    var spends = 0
        private set
    var statusCalls = 0
        private set

    override val unlockedUpTo get() = unlocked

    override val hasPendingPurchase get() = pendingBooked != null

    private fun usedToday() = if (freeDay == day) freeUsed else 0

    override fun freeLeftToday() = (Unlocker.FREE_PER_DAY - usedToday()).coerceAtLeast(0)

    override fun openFreeLevel(): Boolean {
        val used = usedToday()
        if (used >= Unlocker.FREE_PER_DAY) return false
        unlocked++
        freeDay = day
        freeUsed = used + 1
        return true
    }

    override fun status(): SetapontClient.Status? {
        statusCalls++
        return if (installed) SetapontClient.Status(balance, levelsPerPoint, 1000, stepsToNextPoint) else null
    }

    override fun buyLevels(): SetapontClient.Spend {
        recoverPending()?.let { return it }
        forcedResult?.let { return SetapontClient.Spend(it, balance, 0, 0) }
        if (!installed) return SetapontClient.Spend(Result.NOT_INSTALLED, 0, 0, 0)
        if (balance < 1) return SetapontClient.Spend(Result.NOT_ENOUGH_POINTS, balance, unlocked + 1, 0)
        spends++
        balance--
        val first = unlocked + 1
        if (loseNextAnswer) {
            loseNextAnswer = false
            pendingBooked = SetapontClient.Spend(Result.ALREADY_DONE, balance, first, levelsPerPoint)
            return SetapontClient.Spend(Result.UNAVAILABLE, 0, first, 0)
        }
        unlocked = maxOf(unlocked, first + levelsPerPoint - 1)
        return SetapontClient.Spend(Result.OK, balance, first, levelsPerPoint)
    }

    override fun recoverPending(): SetapontClient.Spend? {
        val booked = pendingBooked ?: return null
        // Sétapont is away (being updated, disabled): no definite answer, the purchase stays pending.
        if (!installed) return SetapontClient.Spend(Result.NOT_INSTALLED, 0, 0, 0)
        pendingBooked = null
        unlocked = maxOf(unlocked, booked.lastLevel)
        return booked
    }

    override fun adoptOpenLevelsOnce(highestOpen: Int) {
        if (adopted) return
        adopted = true
        unlocked = maxOf(unlocked, highestOpen)
    }
}

class UnlockerTest {
    @Test
    fun theLevelsReachedBeforeStayOpenOnlyOnce() {
        val gate = FakeGate()
        val unlocker = Unlocker(gate)
        assertNull(unlocker.start(37))
        assertEquals(37, unlocker.unlockedUpTo)
        unlocker.start(50) // a later start must not open anything for free
        assertEquals(37, unlocker.unlockedUpTo)
    }

    @Test
    fun theFirstStartLeavesAtLeastTenLevelsOpen() {
        // A brand-new player: 1–10 are open, the 11th takes one of today's free ones.
        val gate = FakeGate()
        val fresh = Unlocker(gate)
        fresh.start(1)
        assertEquals(10, fresh.unlockedUpTo)
        assertEquals(Access.Open, fresh.access(10))
        assertEquals(2, fresh.freeLeftToday())
        assertEquals(Access.Free(1), fresh.access(11))
        assertEquals(Access.Free(0), fresh.access(12))
        assertEquals(Access.NoMoreToday, fresh.access(13))
        fresh.start(1) // later starts give nothing more
        assertEquals(12, fresh.unlockedUpTo)
        // Somebody who had reached level 3 in 1.0.0 goes on with ten, too; further ones keep what they had.
        for ((before, open) in listOf(3 to 10, 10 to 10, 11 to 11, 37 to 37)) {
            val upgraded = Unlocker(FakeGate())
            upgraded.start(before)
            assertEquals("reached $before", open, upgraded.unlockedUpTo)
        }
    }

    @Test
    fun openAndFinishedLevelsAreFreeAndOnlyTheNextOneOpens() {
        val gate = FakeGate(unlocked = 5)
        val unlocker = Unlocker(gate)
        assertEquals(Access.Open, unlocker.access(1))
        assertEquals(Access.Open, unlocker.access(5))
        assertEquals(Access.NotNext, unlocker.access(7))
        assertEquals(Access.NotNext, unlocker.access(60))
        assertEquals(2, unlocker.freeLeftToday())
        assertEquals(5, unlocker.unlockedUpTo)
        assertEquals(0, gate.statusCalls)
    }

    @Test
    fun withoutSetapontOnlyTwoNewLevelsADay() {
        val gate = FakeGate(unlocked = 5, installed = false)
        val unlocker = Unlocker(gate)
        assertEquals(Access.Free(1), unlocker.access(6))
        assertEquals(Access.Free(0), unlocker.access(7))
        assertEquals(Access.NoMoreToday, unlocker.access(8))
        assertEquals(Access.NoMoreToday, unlocker.access(8))
        assertEquals(7, unlocker.unlockedUpTo)
        assertEquals(Purchase.Unavailable, unlocker.buy())
        assertEquals(7, unlocker.unlockedUpTo)
        // The next day two more.
        gate.day++
        assertEquals(2, unlocker.freeLeftToday())
        assertEquals(Access.Free(1), unlocker.access(8))
        assertEquals(Access.Free(0), unlocker.access(9))
        assertEquals(Access.NoMoreToday, unlocker.access(10))
        assertEquals(9, unlocker.unlockedUpTo)
    }

    @Test
    fun theFreeLevelsGoFirstThenOnePointOpensTen() {
        val gate = FakeGate(unlocked = 5, installed = true, balance = 3)
        val unlocker = Unlocker(gate)
        assertEquals(Access.Free(1), unlocker.access(6))
        assertEquals(Access.Free(0), unlocker.access(7))
        assertEquals(3, gate.balance) // the free ones cost nothing
        assertEquals(Access.Ask(8, 17, 3), unlocker.access(8))
        // Asking spends nothing; "No" is simply not buying.
        assertEquals(3, gate.balance)
        assertEquals(0, gate.spends)
        assertEquals(7, unlocker.unlockedUpTo)
        // "Yes".
        assertEquals(Purchase.Opened(8, 17, 2), unlocker.buy())
        assertEquals(17, unlocker.unlockedUpTo)
        assertEquals(2, gate.balance)
        assertEquals(1, gate.spends)
        assertEquals(Access.Open, unlocker.access(12))
        assertEquals(Access.Ask(18, 27, 2), unlocker.access(18))
    }

    @Test
    fun setapontDecidesHowManyLevelsAPointOpens() {
        val gate = FakeGate(unlocked = 7, installed = true, balance = 1, levelsPerPoint = 5)
        val unlocker = Unlocker(gate)
        unlocker.access(8) // the two free ones of today first
        unlocker.access(9)
        assertEquals(Access.Ask(10, 14, 1), unlocker.access(10))
        assertEquals(Purchase.Opened(10, 14, 0), unlocker.buy())
        assertEquals(14, unlocker.unlockedUpTo)
    }

    @Test
    fun withoutPointsItTellsTheStepsToTheNextPoint() {
        val gate = FakeGate(unlocked = 2, installed = true, balance = 0, stepsToNextPoint = 250)
        val unlocker = Unlocker(gate)
        unlocker.access(3)
        unlocker.access(4)
        assertEquals(Access.NotEnoughPoints(250), unlocker.access(5))
        assertEquals(4, unlocker.unlockedUpTo)
        assertEquals(0, gate.spends)
    }

    @Test
    fun aPurchaseThatLostItsAnswerIsNeverChargedTwice() {
        val gate = FakeGate(unlocked = 40, installed = true, balance = 2)
        val unlocker = Unlocker(gate)
        gate.loseNextAnswer = true
        assertEquals(Purchase.TryLater, unlocker.buy())
        assertEquals(40, unlocker.unlockedUpTo)
        assertEquals(1, gate.balance)
        // Trying again settles the earlier purchase instead of spending a new point.
        assertEquals(Purchase.Opened(41, 50, 1), unlocker.buy())
        assertEquals(50, unlocker.unlockedUpTo)
        assertEquals(1, gate.balance)
        assertEquals(1, gate.spends)
    }

    @Test
    fun anInterruptedPurchaseIsSettledAtTheNextStart() {
        val gate = FakeGate(unlocked = 40, installed = true, balance = 1)
        val unlocker = Unlocker(gate)
        gate.loseNextAnswer = true
        assertEquals(Purchase.TryLater, unlocker.buy())
        // The game was closed; at the next start the levels open without a new point.
        assertEquals(Purchase.Opened(41, 50, 0), Unlocker(gate).start(40))
        assertEquals(50, gate.unlocked)
        assertEquals(1, gate.spends)
        assertNull(Unlocker(gate).start(40))
    }

    @Test
    fun aBookedPurchaseSurvivesWhileSetapontIsAway() {
        val gate = FakeGate(unlocked = 40, installed = true, balance = 2)
        val unlocker = Unlocker(gate)
        gate.loseNextAnswer = true
        assertEquals(Purchase.TryLater, unlocker.buy())
        assertEquals(1, gate.balance)
        // The next start comes while Sétapont is being updated: nothing is opened, nothing is forgotten.
        gate.installed = false
        gate.day++ // a new day, so that the free levels do not hide the case
        assertNull(Unlocker(gate).start(40))
        assertTrue(gate.hasPendingPurchase)
        unlocker.access(41)
        unlocker.access(42)
        // No free level left and Sétapont still away: "try again a little later", not "no more today".
        assertEquals(Access.PendingPurchase, unlocker.access(43))
        assertEquals(Purchase.TryLater, unlocker.buy())
        assertEquals(1, gate.spends)
        // Sétapont is back: the earlier purchase opens its levels, still without a new point.
        gate.installed = true
        val reopened = unlocker.buy()
        assertTrue(reopened.toString(), reopened is Purchase.Opened)
        assertEquals(1, gate.balance)
        assertEquals(1, gate.spends)
        assertTrue(!gate.hasPendingPurchase)
        assertEquals(50, unlocker.unlockedUpTo) // the booked 41–50 (the free 41 and 42 fall inside it)
    }

    @Test
    fun everyAnswerOfSetapontHasItsOutcome() {
        val gate = FakeGate(unlocked = 3, installed = true, balance = 5)
        val unlocker = Unlocker(gate)
        val expected = mapOf(
            Result.NOT_ENOUGH_POINTS to Purchase.NotEnoughPoints,
            Result.NOT_INSTALLED to Purchase.Unavailable,
            Result.NOT_ALLOWED to Purchase.Unavailable,
            Result.UNAVAILABLE to Purchase.TryLater,
            Result.BAD_REQUEST to Purchase.Failed,
            Result.NOT_FOUND to Purchase.Failed,
        )
        for ((result, outcome) in expected) {
            gate.forcedResult = result
            assertEquals(result.name, outcome, unlocker.buy())
            assertEquals(3, unlocker.unlockedUpTo)
        }
        assertEquals(setOf(Result.OK, Result.ALREADY_DONE), Result.entries.toSet() - expected.keys)
    }

    @Test
    fun thePlayButtonOffersTheFirstUnfinishedLevel() {
        assertEquals(1, Unlocker.firstUnfinished(emptySet(), 1))
        assertEquals(6, Unlocker.firstUnfinished((1..5).toSet(), 7))
        assertEquals(3, Unlocker.firstUnfinished(setOf(1, 2, 4, 5), 7))
        // Every open level is finished: the first locked one (opening it asks).
        assertEquals(8, Unlocker.firstUnfinished((1..7).toSet(), 7))
        assertEquals(8, Unlocker.firstUnfinished((1..20).toSet(), 7))
    }
}
