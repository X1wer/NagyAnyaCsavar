package hu.ulpifex.nagyanyacsavar

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import android.os.LocaleList
import android.os.SystemClock
import android.util.Log
import android.view.Choreographer
import android.view.View
import android.view.ViewGroup
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import hu.ulpifex.nagyanyacsavar.data.Background
import hu.ulpifex.nagyanyacsavar.data.Settings
import hu.ulpifex.nagyanyacsavar.data.Store
import hu.ulpifex.nagyanyacsavar.game.Generator
import hu.ulpifex.nagyanyacsavar.game.SavedGame
import hu.ulpifex.nagyanyacsavar.ui.AppViewModel
import hu.ulpifex.nagyanyacsavar.ui.CsavarTheme
import hu.ulpifex.nagyanyacsavar.ui.GameScreen
import hu.ulpifex.nagyanyacsavar.ui.InfoLine
import hu.ulpifex.nagyanyacsavar.ui.Message
import hu.ulpifex.nagyanyacsavar.ui.MessageKind
import hu.ulpifex.nagyanyacsavar.ui.NutStyles
import hu.ulpifex.nagyanyacsavar.ui.Palettes
import hu.ulpifex.nagyanyacsavar.ui.messageText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * The bolts must not move while a level is played, whatever the line above them says. Before 1.1.2 a longer text
 * made that line taller and the board smaller, so on some phones level 2 jumped from two rows of bolts to one.
 *
 * The real game screen is drawn in the sizes of several phones, with several text sizes, in both languages.
 * It keeps its own preferences, so the game's progress on the emulator is not touched.
 *
 *     adb shell am instrument -w -e class hu.ulpifex.nagyanyacsavar.BoardStaysPutTest \
 *         hu.ulpifex.nagyanyacsavar.test/androidx.test.runner.AndroidJUnitRunner
 */
@RunWith(AndroidJUnit4::class)
class BoardStaysPutTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    /** A phone's screen in dp, the system's text size and the game's own size setting. */
    private data class Phone(val width: Int, val height: Int, val font: Float, val size: Float, val language: String)

    /** The app with preferences of its own. */
    private class TestApp(base: Context) : Application() {
        init {
            attachBaseContext(base)
        }

        override fun getApplicationContext(): Context = this
        override fun getSharedPreferences(name: String, mode: Int): SharedPreferences =
            baseContext.getSharedPreferences("test_board_$name", mode)
    }

    private val phones = buildList {
        for ((w, h) in listOf(320 to 568, 360 to 640, 360 to 780, 393 to 851)) {
            for (font in listOf(1f, 1.15f, 1.3f)) for (size in listOf(0.85f, 1f, 1.2f)) {
                for (language in listOf("hu", "en")) add(Phone(w, h, font, size, language))
            }
        }
    }

    private lateinit var root: View
    private var phone by mutableStateOf(phones.first())

    /** Draws [content] as if on [phone], at 2 pixels per dp, so that every size fits on the emulator's screen. */
    private fun MainActivity.showOnPhone(content: @Composable () -> Unit) {
        setContent {
            val config = Configuration(LocalConfiguration.current).apply {
                setLocales(LocaleList(Locale.forLanguageTag(phone.language)))
            }
            val context = LocalContext.current.createConfigurationContext(config)
            CompositionLocalProvider(
                LocalContext provides context,
                LocalConfiguration provides config,
                LocalResources provides context.resources,
                LocalDensity provides Density(2f * phone.size, phone.font),
            ) {
                CsavarTheme(Palettes.of(Background.BLUE)) {
                    val size = with(LocalDensity.current) {
                        Modifier.requiredSize((phone.width * 2f).toDp(), (phone.height * 2f).toDp())
                    }
                    Box(size) { content() }
                }
            }
        }
        root = window.decorView
    }

    /** Every text the line can show, the longest colour and symbol names included, at once. */
    @Test
    fun theInfoLineIsAlwaysAsTallAndShowsTheWholeText() {
        val problems = ArrayList<String>()
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.showOnPhone {
                    Column(Modifier.wrapContentHeight(Alignment.Top, unbounded = true)) {
                        val names = NutStyles.all.map {
                            stringResource(R.string.nut_name, stringResource(it.colorName), stringResource(it.symbolName))
                        }
                        val texts = MessageKind.entries.map { messageText(Message(it, 0, listOf(115, 124, 14))) } +
                            messageText(Message(MessageKind.FREE_LEVEL, 0, listOf(0))) +
                            messageText(Message(MessageKind.FREE_LEVEL, 0, listOf(1))) +
                            names.map { stringResource(R.string.info_lifted, 4, it) } +
                            stringResource(R.string.info_done, 10, 10) +
                            stringResource(R.string.info_dead_end) + stringResource(R.string.info_won)
                        for (text in texts) Box(Modifier.testTag("line")) { InfoLine(text, highlighted = false) }
                    }
                }
            }
            for (p in phones) {
                instrumentation.runOnMainSync { phone = p }
                settle()
                val all = nodes(root)
                val lines = all.filter { it.config.getOrNull(SemanticsProperties.TestTag) == "line" }
                assertTrue(lines.size > 20)
                val heights = lines.map { it.size.height }.distinct()
                if (heights.size != 1) problems += "$p: heights $heights"
                problems += cutTexts(all).map { "$p: cut off: $it" }
            }
        }
        report(problems)
    }

    @Test
    fun theBoltsStayWhereTheyAre() {
        val level = 2
        val app = TestApp(instrumentation.targetContext.applicationContext)
        val board = Generator.generate(level)
        val full = (1 until board.boltCount).first { board.bolts[it].size == board.capacity }
        Store(app).apply {
            saveSettings(Settings(sound = false, vibration = false))
            saveGame(SavedGame(level, board, board, emptyList()))
        }
        val moved = ArrayList<String>()

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            lateinit var vm: AppViewModel
            scenario.onActivity { activity ->
                vm = AppViewModel(app)
                activity.showOnPhone { GameScreen(vm) }
            }

            for (p in phones) {
                instrumentation.runOnMainSync { phone = p }
                settle()
                val before = bolts(root)
                assertEquals(board.boltCount, before.size)

                fun step(name: String, action: () -> Unit) {
                    instrumentation.runOnMainSync(action)
                    settle()
                    val now = bolts(root)
                    if (now != before) moved += "$p: $name, ${rows(before)} rows -> ${rows(now)}"
                }

                step("lifted") { vm.tap(0) }
                step("refused") { vm.tap(full) }
                step("put back") { vm.tap(0) }
                step("nothing to undo") { vm.undo() }
                step("already at the start") { vm.restart() }
                step("hint") { vm.hint() }
                waitUntil { vm.message?.kind == MessageKind.HINT }
                step("hint shown") {}
                step("hint put back") { vm.game!!.lifted?.let(vm::tap) }
            }
        }
        report(moved)
    }

    private fun report(problems: List<String>) {
        problems.forEach { Log.i("BoardStaysPut", it) }
        assertTrue("${problems.size} problems:\n" + problems.joinToString("\n"), problems.isEmpty())
    }

    private fun rows(bolts: List<Rect>) = bolts.map { it.top }.distinct().size

    /** A few frames: the new state is composed, laid out and drawn. */
    private fun settle() {
        val done = CountDownLatch(1)
        instrumentation.runOnMainSync {
            var left = 3
            val choreographer = Choreographer.getInstance()
            choreographer.postFrameCallback(object : Choreographer.FrameCallback {
                override fun doFrame(frameTimeNanos: Long) {
                    if (--left == 0) done.countDown() else choreographer.postFrameCallback(this)
                }
            })
        }
        assertTrue("no frames", done.await(10, TimeUnit.SECONDS))
    }

    private fun waitUntil(condition: () -> Boolean) {
        val end = SystemClock.uptimeMillis() + 10_000
        while (true) {
            var ok = false
            instrumentation.runOnMainSync { ok = condition() }
            if (ok) return
            assertTrue("timed out", SystemClock.uptimeMillis() < end)
            SystemClock.sleep(10)
        }
    }

    /** The bolts are the only buttons with a spoken description instead of a text. */
    private fun bolts(root: View): List<Rect> = nodes(root).filter {
        it.config.getOrNull(SemanticsProperties.ContentDescription) != null &&
            it.config.getOrNull(SemanticsActions.OnClick) != null
    }.map { it.boundsInRoot }

    /** Texts with more lines than they may have, or taller than the place they got. */
    private fun cutTexts(nodes: List<SemanticsNode>): List<String> = nodes.mapNotNull { node ->
        val layouts = ArrayList<TextLayoutResult>()
        instrumentation.runOnMainSync {
            node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(layouts)
        }
        layouts.firstOrNull()
            ?.takeIf { it.multiParagraph.didExceedMaxLines || it.multiParagraph.height > node.size.height + 1 }
            ?.layoutInput?.text?.text
    }

    private fun nodes(root: View): List<SemanticsNode> {
        val all = ArrayList<SemanticsNode>()
        fun visit(node: SemanticsNode) {
            all += node
            node.children.forEach(::visit)
        }
        instrumentation.runOnMainSync {
            compose(root)?.let { visit(it.semanticsOwner.unmergedRootSemanticsNode) }
        }
        return all
    }

    private fun compose(view: View): RootForTest? = when (view) {
        is RootForTest -> view
        is ViewGroup -> (0 until view.childCount).firstNotNullOfOrNull { compose(view.getChildAt(it)) }
        else -> null
    }
}
