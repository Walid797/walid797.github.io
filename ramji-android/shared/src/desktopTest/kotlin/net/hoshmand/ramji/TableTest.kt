package net.hoshmand.ramji

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.performTouchInput
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import net.hoshmand.ramji.engine.Rules
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image

/** یک دور کامل میز، با عکس هر لحظه برای مقایسه با سایت. */
@OptIn(ExperimentalTestApi::class)
abstract class OneRound {
    private val quiet = object : Http {
        override suspend fun send(method: String, path: String, headers: Map<String, String>, body: String?): Reply = error("no network")
    }

    protected fun round(fa: Boolean) = runDesktopComposeUiTest(412, 800, testTimeout = 10.minutes) {
        var time = 5_000_000L
        val l = if (fa) "fa" else "en"
        val state = AppState(Platform(MemoryStore().apply { put("lang", l); put("look", "9"); put("guest", "1"); put("name", if (fa) "مهمان ۵۲۵" else "Guest 587") }, { time }, quiet, random = secure))
        mainClock.autoAdvance = false
        setContent { Small { App(state) } }
        fun pass(ms: Long, step: Long = 100) {
            var left = ms
            while (left > 0) { val d = minOf(step, left); time += d; mainClock.advanceTimeBy(d, ignoreFrameDuration = true); left -= d }
            waitForIdle()
        }
        val began = System.currentTimeMillis()
        fun shot(name: String) {
            println("$l $name at ${(System.currentTimeMillis() - began) / 1000} s")
            Zoom.now = 1f
            repeat(3) { mainClock.advanceTimeByFrame(); waitForIdle() }
            File("build/shots").mkdirs()
            File("build/shots/table-$l-$name.png").writeBytes(Image.makeFromBitmap(onRoot().captureToImage().asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)!!.bytes)
            narrowLook("table-$l-$name")
            Zoom.now = Zoom.SMALL
            repeat(3) { mainClock.advanceTimeByFrame(); waitForIdle() }
        }
        fun until(what: String, step: Long = 700, done: () -> Boolean) { var n = 0; while (!done()) { pass(step, step); assertTrue(++n < 900, "waited too long: $what") } }
        fun tap(tag: String) { onNodeWithTag(tag).performClick(); pass(300) }
        pass(300)
        tap("play")
        val game = state.game as Game
        val board = game.board
        pass(2200); shot("mix")
        pass(1500); shot("mix2")
        until("the deal") { board.marks.any { it.value == Mark.LEAD } }
        pass(4000); shot("deal")
        until("the field card") { board.text.isNotEmpty() || game.view.stage == Stage.REST }
        pass(700); shot("owner")
        until("arranging") { board.arranging || game.view.stage == Stage.REST }
        if (!board.arranging) return@runDesktopComposeUiTest println("four of a kind was dealt; no arranging in this round")
        pass(600); shot("build")

        // کارت بزرگ: سه ردیف ۶، ۶ و باقی؛ گوشه پیدای هر کارت همان کارت را برمی‌دارد
        runOnIdle { state.cardSize(true) }
        pass(500); shot("large")
        val hand = board.play.order()
        assertEquals(listOf(6, 6, hand.size - 12), hand.groupBy { ((board.spot(it).y - 505) / 56).toInt() }.values.map { it.size })
        for (c in hand) {
            val p = board.spot(c)
            assertEquals(c, board.pick(p.x - 24, p.y - 36), "the visible corner of card $c")
            assertTrue(p.x - 29 * p.k > 0 && p.x + 29 * p.k < 412)
        }
        val low = hand.last().let { it to board.spot(it) }
        onNodeWithTag("hand").performTouchInput { down(Offset((low.second.x + 20) * Zoom.now, (low.second.y + 30 - 260) * Zoom.now)); up() }
        pass(300)
        assertEquals(listOf(low.first), game.trays[0], "the lowest row can be touched")
        touchCard(board, low.first); pass(300)
        assertTrue(game.trays.all { it.isEmpty() })
        runOnIdle { state.cardSize(false) }
        pass(500)

        // کشیدن: در خانه سوم می‌نشیند، بیرون که رها شود به دست برمی‌گردد
        val card = board.play.order()[4]
        val (x, y) = board.tray(2)
        dragCard(board, card, x, y + 22); pass(400)
        assertEquals(listOf(card), game.trays[2], "a card dropped on a hand stays there")
        dragCard(board, card, 206f, 640f); pass(400)
        assertTrue(game.trays.all { it.isEmpty() }, "a card dropped outside goes back")

        tap("minus"); shot("sure")
        assertEquals(MinusButton.SURE, board.minus)
        pass(4200)
        assertEquals(MinusButton.OPEN, board.minus, "minus forgets after 4 seconds")

        // اپ یک دقیقه پنهان می‌ماند: مهلت چیدن کم نمی‌شود
        val left = board.alarm!!.end - time
        runOnIdle { state.hidden() }
        time += 60_000
        runOnIdle { state.shown() }
        pass(200)
        assertTrue(board.arranging && left - (board.alarm!!.end - time) in 0..400, "the clock waits while the app is hidden")

        val best = Rules.arrange(game.view.cards)
        for (h in best) for (c in h) { touchCard(board, c); pass(50) }
        pass(400); shot("built")
        if (best.size < 3) { tap("minus"); tap("minus") } else tap("go")
        pass(600); shot("ready")
        until("the hands open") { game.view.stage == Stage.REST }
        if (game.view.result!!.kind == net.hoshmand.ramji.engine.SoloTable.Kind.SHOW) {
            until("a winner", 100) { board.points != null }
            pass(500); shot("show1")
            until("the fourth hand") { board.current?.won?.size == 4 }
            pass(500); shot("show4")
            tap("scores"); pass(300); shot("list"); tap("close")
        }
        until("the end of the round") { board.goOn }
        pass(1500); shot("rest")
        assertEquals(game.table.total.toList(), board.total)
    }
}

// هر زبان در کلاس خودش است تا همزمان آزموده شود
class PersianTableTest : OneRound() { @Test fun `one round`() = round(true) }
class EnglishTableTest : OneRound() { @Test fun `one round`() = round(false) }
