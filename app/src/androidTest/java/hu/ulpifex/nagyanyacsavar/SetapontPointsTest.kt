package hu.ulpifex.nagyanyacsavar

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import hu.ulpifex.nagyanyacsavar.data.Access
import hu.ulpifex.nagyanyacsavar.data.Purchase
import hu.ulpifex.nagyanyacsavar.data.SetapontGate
import hu.ulpifex.nagyanyacsavar.data.Unlocker
import hu.ulpifex.setapont.client.SetapontClient
import hu.ulpifex.setapont.client.SetapontClient.Result
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.FileInputStream
import java.util.UUID

/**
 * The game's level gate against the real Sétapont on the same emulator: needs Sétapont's DEBUG build installed
 * (it trusts debug-signed games and has the adb step simulation). Uses its own preferences files, not the game's.
 *
 *     adb install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
 *     adb shell am instrument -w -e class hu.ulpifex.nagyanyacsavar.SetapontPointsTest \
 *         hu.ulpifex.nagyanyacsavar.test/androidx.test.runner.AndroidJUnitRunner
 *
 * It spends the emulator's Sétapont points.
 */
@RunWith(AndroidJUnit4::class)
class SetapontPointsTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val client = SetapontClient(context)

    private fun shell(command: String): String {
        val pfd = InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(command)
        return FileInputStream(pfd.fileDescriptor).use { it.readBytes().toString(Charsets.UTF_8) }.also { pfd.close() }
    }

    private fun gift(points: Int) {
        val out = shell(
            "am broadcast -a hu.ulpifex.setapont.debug.GIFT -n hu.ulpifex.setapont/.debug.DebugStepsReceiver --ei points $points"
        )
        assertTrue(out, out.contains("balance="))
    }

    private fun balance() = client.status()!!.balance

    /** Spends every point, so that a test starts from 0. */
    private fun drain() {
        repeat(10_000) {
            if (client.spendForLevels(UUID.randomUUID().toString(), 1).result != Result.OK) return
        }
    }

    private fun freshUnlocker(prefsName: String): Unlocker {
        context.getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit().clear().commit()
        return Unlocker(SetapontGate(context, prefsName))
    }

    @Before
    fun setapontIsThere() {
        // The <queries> entry and the debug certificate check of the copied client both have to work for this.
        assertTrue("Sétapont (debug build) must be installed", client.isAvailable())
        assertNotNull(client.status())
    }

    @Test
    fun freeLevelsFirstThenOnePointOpensTen() {
        val unlocker = freshUnlocker("test_gate_rules")
        assertNull(unlocker.start(37)) // the levels reached in 1.0.0 stay open...
        unlocker.start(50) // ...but only the first start counts
        assertEquals(37, unlocker.unlockedUpTo)
        assertEquals(Access.Open, unlocker.access(20))
        assertEquals(Access.NotNext, unlocker.access(40))

        drain()
        assertEquals(Access.Free(1), unlocker.access(38))
        assertEquals(Access.Free(0), unlocker.access(39))
        val noPoints = unlocker.access(40)
        assertTrue(noPoints.toString(), noPoints is Access.NotEnoughPoints)
        assertEquals(39, unlocker.unlockedUpTo)

        gift(2)
        assertEquals(Access.Ask(40, 49, 2), unlocker.access(40))
        assertEquals(2, balance()) // asking (and answering No) spends nothing
        assertEquals(39, unlocker.unlockedUpTo)

        assertEquals(Purchase.Opened(40, 49, 1), unlocker.buy())
        assertEquals(49, unlocker.unlockedUpTo)
        assertEquals(1, balance())
        assertEquals(Access.Open, unlocker.access(45))
    }

    @Test
    fun aBookedPurchaseIsKeptWhileSetapontIsAway() {
        val prefsName = "test_gate_away"
        val unlocker = freshUnlocker(prefsName)
        unlocker.start(80)
        drain()
        gift(1)
        val booked = UUID.randomUUID().toString()
        assertEquals(Result.OK, client.spendForLevels(booked, 81).result)
        context.getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit().putString("pendingId", booked).commit()
        try {
            // Sétapont is away (for example being updated) at the next start and at the next Yes.
            shell("pm disable-user --user 0 ${SetapontClient.PACKAGE}")
            val restarted = Unlocker(SetapontGate(context, prefsName))
            assertNull(restarted.start(80))
            assertEquals(80, restarted.unlockedUpTo)
            assertEquals(Purchase.TryLater, restarted.buy())
            assertEquals(80, restarted.unlockedUpTo)
        } finally {
            shell("pm enable ${SetapontClient.PACKAGE}")
        }
        // Back again: the booked purchase opens its levels, and no second point is taken.
        val back = Unlocker(SetapontGate(context, prefsName))
        assertEquals(Purchase.Opened(81, 90, 0), back.start(80))
        assertEquals(90, back.unlockedUpTo)
        assertEquals(0, balance())
    }

    /**
     * Not a check: leaves the GAME's own gate in the state of a purchase interrupted after Sétapont booked it, so
     * that the next start of the game can be watched settling it (once, without a second point). Runs only with
     * `-e leaveInterruptedPurchase true`.
     */
    @Test
    fun leaveAnInterruptedPurchaseInTheGame() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("leaveInterruptedPurchase") == "true")
        val prefs = context.getSharedPreferences(SetapontGate.PREFS, Context.MODE_PRIVATE)
        val first = prefs.getInt("unlockedUpTo", 1) + 1
        val id = UUID.randomUUID().toString()
        prefs.edit().putString("pendingId", id).commit() // the game saves the id before it calls Sétapont...
        assertEquals(Result.OK, client.spendForLevels(id, first).result) // ...Sétapont books it, the game dies
    }

    @Test
    fun anInterruptedPurchaseIsNotChargedTwice() {
        val prefsName = "test_gate_interrupted"
        val unlocker = freshUnlocker(prefsName)
        unlocker.start(52)
        drain()
        gift(1)
        // The game saved the purchase id and Sétapont booked it, then the game died before opening the levels.
        val booked = UUID.randomUUID().toString()
        assertEquals(Result.OK, client.spendForLevels(booked, 53).result)
        assertEquals(0, balance())
        context.getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit().putString("pendingId", booked).commit()

        // Saying yes again (before any restart) settles the earlier purchase instead of spending a new point.
        gift(1)
        assertEquals(Purchase.Opened(53, 62, 1), unlocker.buy())
        assertEquals(62, unlocker.unlockedUpTo)
        assertEquals(1, balance())

        // The same at the next start.
        val again = UUID.randomUUID().toString()
        assertEquals(Result.OK, client.spendForLevels(again, 63).result)
        context.getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit().putString("pendingId", again).commit()
        val restarted = Unlocker(SetapontGate(context, prefsName))
        assertEquals(Purchase.Opened(63, 72, 0), restarted.start(52))
        assertEquals(72, restarted.unlockedUpTo)
        assertNull(restarted.start(52))
        assertEquals(0, balance())
    }
}
