package net.hoshmand.ramji

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import java.io.File
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import net.hoshmand.ramji.engine.Rules
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image

private object NoNet : Http {
    override suspend fun send(method: String, path: String, headers: Map<String, String>, body: String?): Reply = error("no network")
}

class MemoryStore : Store {
    val map = HashMap<String, String>()
    override fun get(key: String) = map[key]
    override fun put(key: String, value: String?) {
        if (value == null) map.remove(key) else map[key] = value
    }
}

/** برنامه را واقعاً می‌کشد و با لمس بازی می‌کند؛ عکس‌ها در build/shots. */
@OptIn(ExperimentalTestApi::class)
abstract class WholeGame {
    private var time = 1_000_000L

    // کشیدن تصویر بدون کارت گرافیک کُند است: زمان با گام‌های بزرگ جلو می‌رود
    private fun ComposeUiTest.pass(ms: Long, step: Long = 500) {
        var left = ms
        while (left > 0) {
            val d = minOf(step, left)
            time += d
            mainClock.advanceTimeBy(d, ignoreFrameDuration = true)
            left -= d
        }
        waitForIdle()
    }

    private fun ComposeUiTest.shot(name: String) {
        Zoom.now = 1f
        pass(600)
        val bytes = Image.makeFromBitmap(onRoot().captureToImage().asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)!!.bytes
        File("build/shots").mkdirs()
        File("build/shots/$name.png").writeBytes(bytes)
        narrowLook("$name")
        Zoom.now = Zoom.SMALL
        repeat(3) { mainClock.advanceTimeByFrame(); waitForIdle() }
    }

    private fun ComposeUiTest.has(tag: String) = onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
    private fun ComposeUiTest.tap(tag: String) {
        onNodeWithTag(tag).performClick()
        pass(400, 100) // تا کارت به جایش برسد
    }

    private fun ComposeUiTest.until(what: String, step: Long = 2500, done: () -> Boolean) {
        var n = 0
        while (!done()) { pass(step, step); assertTrue(++n < 400, "waited too long: $what") }
    }
    private fun words(state: AppState) = state.game!!.board.words

    protected fun play(fa: Boolean) = runComposeUiTest(testTimeout = 30.minutes) {
        val store = MemoryStore().apply { put("lang", if (fa) "fa" else "en"); put("goal", "50") }
        val state = AppState(Platform(store, { time }, NoNet, random = secure))
        mainClock.autoAdvance = false
        setContent {
            Small { App(state) }
        }
        val l = if (fa) "fa" else "en"
        pass(1000)
        tap("guest")
        tap("play")
        val game = assertNotNull(state.game as? Game)
        val board = game.board
        var rounds = 0
        while (rounds < 40) {
            until("the round starts") { board.arranging || game.view.stage == Stage.REST }
            if (board.arranging) {
                pass(600)
                val best = Rules.arrange(game.view.cards)
                if (best.size < 3) {
                    tap("minus")
                    assertTrue(board.minus == MinusButton.SURE && onAllNodesWithText(words(state).sure).fetchSemanticsNodes().isNotEmpty(), "minus asks first")
                    tap("minus")
                } else {
                    for (hand in best) for (card in hand) { touchCard(board, card); pass(60, 60) }
                    assertTrue(game.canReady && board.goOn, "hands on the table are accepted: ${game.trays}")
                    if (rounds == 0) shot("$l-built")
                    tap("go")
                    assertTrue(game.view.mine != null && !board.arranging, "my hands are laid down")
                }
            }
            until("the round ends") { game.view.stage == Stage.REST }
            until("the round has been shown") { board.current == null && board.goOn }
            rounds++
            assertTrue(board.total == game.table.total.toList(), "the seats show the totals")
            println("$l round $rounds: ${board.total} ${game.table.result?.kind} at ${System.currentTimeMillis() / 1000}")
            if (rounds == 1) {
                tap("scores"); shot("$l-scores")
                game.save()
                val before = store.map.filterKeys { it.startsWith("solo.") }
                val kept = game.table.total.toList()
                tap("quit"); pass(500)
                assertTrue(state.game == null && state.hasSaved, "the game can be continued")
                tap("play"); assertTrue(state.game == null && has("choice"), "continue or new is asked"); shot("$l-choice")
                tap("choiceBack"); assertTrue(!has("choice") && state.game == null, "back stays in the menu")
                tap("play"); tap("resume")
                assertTrue((state.game as Game).table.total.toList() == kept, "the same game")
                // ۹ دقیقه بیرون: همان میز؛ ۱۰ دقیقه: مینو
                fun away(ms: Long) { runOnIdle { state.hidden() }; time += ms; runOnIdle { state.shown() }; pass(200) }
                away(540_000); assertTrue(state.game != null, "9 minutes: still at the table")
                away(610_000); assertTrue(state.game == null && state.page == "menu", "10 minutes: menu")
                tap("play"); tap("newGame")
                assertTrue((state.game as Game).table.total.toList() == listOf(0, 0, 0), "a new game")
                runOnIdle { state.leave(); store.map.putAll(before) }; pass(500)
                tap("play"); tap("resume")
                return@runComposeUiTest again(state, l, rounds)
            }
        }
    }

    /** بازی ذخیره‌شده از صفحه خانه تا پایان. */
    private fun ComposeUiTest.again(state: AppState, l: String, first: Int) {
        var rounds = first
        val game = assertNotNull(state.game as? Game)
        val board = game.board
        until("the saved round is shown at once", 200) { board.goOn }
        while (!game.table.result!!.over) {
            assertTrue(rounds < 40)
            tap("go")
            until("the next round") { game.view.stage == Stage.BUILD }
            until("the cards") { board.arranging || game.view.stage == Stage.REST }
            if (board.arranging) {
                val best = Rules.arrange(game.view.cards)
                if (best.size < 3) { tap("minus"); tap("minus") } else {
                    for (hand in best) for (card in hand) { touchCard(board, card); pass(60, 60) }
                    tap("go")
                }
            }
            until("the round has been shown") { game.view.stage == Stage.REST && board.current == null && board.goOn }
            rounds++
            println("$l round $rounds: ${board.total} ${game.table.result?.kind} at ${System.currentTimeMillis() / 1000}")
        }
        until("the win page") { board.won }
        shot("$l-win")
        assertTrue(has("win") && has("again"))
        tap("again")
        until("a new game") { game.view.stage == Stage.BUILD && game.table.total.all { it == 0 } }
        assertTrue(!has("win"), "the win page closes")
        println("$l: a game finished in $rounds rounds")
    }
}

class EnglishGameTest : WholeGame() { @Test fun `a whole game`() = play(false) }
class PersianGameTest : WholeGame() { @Test fun `a whole game`() = play(true) }
