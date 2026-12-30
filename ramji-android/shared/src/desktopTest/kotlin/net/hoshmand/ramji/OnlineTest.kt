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
import java.net.HttpURLConnection
import java.net.URI
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import net.hoshmand.ramji.engine.Rules
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image

/** سرور محلی بازی؛ با RAMJI_SERVER (مثلاً http://localhost:3100) روشن می‌شود. */
internal class LocalHttp(private val base: String) : Http {
    override suspend fun send(method: String, path: String, headers: Map<String, String>, body: String?): Reply =
        bytes(method, path, headers, body?.toByteArray()).let { Reply(it.status, it.body.decodeToString()) }

    override suspend fun bytes(method: String, path: String, headers: Map<String, String>, body: ByteArray?): Bytes =
        withContext(Dispatchers.IO) {
            val c = URI(base + path).toURL().openConnection() as HttpURLConnection
            c.requestMethod = method
            c.connectTimeout = 4000
            c.readTimeout = 8000
            headers.forEach { (k, v) -> c.setRequestProperty(k, v) }
            if (body != null) {
                c.doOutput = true
                c.outputStream.use { it.write(body) }
            }
            val status = c.responseCode
            val stream = if (status < 400) c.inputStream else c.errorStream
            Bytes(status, stream?.use { it.readBytes() } ?: ByteArray(0))
        }
}

/** دو بازیکن واقعی روی سرور: یکی برنامه با صفحه، دیگری بی‌صفحه. */
@OptIn(ExperimentalTestApi::class)
abstract class PlayOnline {
    private val server: String? = System.getenv("RAMJI_SERVER")
    private fun clock() = System.currentTimeMillis()

    private fun ComposeUiTest.pass(ms: Long = 100) {
        mainClock.advanceTimeBy(ms, ignoreFrameDuration = true)
        Thread.sleep(20)
        waitForIdle()
    }

    private fun ComposeUiTest.until(what: String, seconds: Int = 60, done: () -> Boolean) {
        val end = clock() + seconds * 1000
        while (!done()) {
            assertTrue(clock() < end, "waited too long: $what")
            pass()
        }
    }

    private fun ComposeUiTest.has(tag: String) = onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
    private fun ComposeUiTest.sees(text: String) = onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
    private fun ComposeUiTest.tap(tag: String) {
        onNodeWithTag(tag).performClick()
        repeat(4) { pass() }
    }

    private fun ComposeUiTest.shot(name: String) {
        Zoom.now = 1f
        repeat(4) { pass(150) }
        val bytes = Image.makeFromBitmap(onRoot().captureToImage().asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)!!.bytes
        File("build/shots").mkdirs()
        File("build/shots/online-$name.png").writeBytes(bytes)
        narrowLook("online-$name")
        Zoom.now = Zoom.SMALL
        repeat(3) { mainClock.advanceTimeByFrame(); waitForIdle() }
    }

    protected fun play(fa: Boolean) {
        val base = server ?: return println("RAMJI_SERVER is not set: online test skipped")
        val http = LocalHttp(base)
        val strings = Strings(fa)
        val other = CoroutineScope(Dispatchers.Default)
        try {
            runComposeUiTest(testTimeout = 20.minutes) {
                val store = MemoryStore().apply { put("lang", if (fa) "fa" else "en"); put("goal.table", "50") }
                var state = AppState(Platform(store, ::clock, http, share = { true }, random = secure))
                val shown = androidx.compose.runtime.mutableStateOf(state)
                mainClock.autoAdvance = false
                setContent {
                    Small { App(shown.value) }
                }
                pass(500)
                tap("guest")
                // نام تازه از صفحه «من» می‌آید
                runOnIdle { state.command("guest?4." + (if (fa) "مریم" else "Maryam").encodeToByteArray().joinToString("") { "%02x".format(it) }) }
                pass()
                tap("friends")
                assertTrue(has("goal50") && !has("purse"), "the page for making a table")
                tap("stakefalse")
                tap("make")
                until("the table opens") { (state.game as? Online)?.view?.seats?.get(0) != null }
                val mine = state.game as Online
                shot("${if (fa) "fa" else "en"}-lobby")

                val answer = runBlocking { Lobby.join(http, "Sara", 3, mine.seat.code) }
                assertTrue(answer is Lobby.Answer.Sat, "a friend joins with the code: $answer")
                val friend = Online(answer.seat, http, other, MemoryStore(), ::clock)
                other.launch { friend.run() }
                other.launch {
                    while (true) {
                        friend.tick()
                        val v = friend.view
                        if (v.stage == Stage.BUILD && v.mine == null && v.cards.isNotEmpty()) {
                            delay(1500)
                            friend.clear()
                            for (hand in Rules.arrange(friend.view.cards)) for (card in hand) friend.tapCard(card)
                            if (friend.canReady) friend.ready() else friend.minus()
                        } else if (v.stage == Stage.REST && !v.waitingNext) {
                            delay(1500)
                            friend.next()
                        }
                        delay(300)
                    }
                }
                until("the friend is seen") { mine.view.seats.count { it != null } == 2 }
                until("the friend's name is on the table", 5) { sees("Sara") }
                tap("open")
                until("friends may watch") { mine.view.open }
                tap("open")
                until("nobody may watch") { !mine.view.open }
                shot("${if (fa) "fa" else "en"}-two")
                val free = (1..2).first { mine.view.seats[it] == null }
                tap("bot$free")
                until("the cards are dealt") { mine.view.stage != Stage.LOBBY }

                val board = mine.board
                var rounds = 0
                while (rounds < 2) {
                    until("a new round") { mine.view.stage != Stage.LOBBY && (mine.view.stage == Stage.BUILD || rounds == 0) }
                    until("arranging or the end") { board.arranging || mine.view.stage == Stage.REST }
                    if (board.arranging) {
                        repeat(4) { pass(200) }
                        val best = Rules.arrange(mine.view.cards)
                        if (best.size < 3) { tap("minus"); tap("minus") } else {
                            for (hand in best) for (card in hand) { touchCard(board, card); pass() }
                            assertTrue(mine.canReady, "hands accepted: ${mine.trays}")
                            if (rounds == 0) shot("${if (fa) "fa" else "en"}-built")
                            tap("go")
                        }
                    }
                    until("the round ends") { mine.view.stage == Stage.REST }
                    if (rounds == 0) {
                        // با چهاروالی، دور پیش از کشیده شدن میز تمام می‌شود
                        until("the table is on screen") { has("chat") }
                        tap("chat")
                        shot("${if (fa) "fa" else "en"}-talk")
                        tap("quick1")
                        until("the friend hears me") { friend.bubbles.any { it.quick == 1 } }
                        other.launch { friend.throwFace("🔥", -1) }
                        until("I see the friend's face") { mine.flying.any { it.face == "🔥" } }
                        shot("${if (fa) "fa" else "en"}-bubble")
                    }
                    until("the round has been shown", 90) { board.goOn && board.current == null }
                    assertTrue(board.total == mine.view.total, "the seats show the totals")
                    if (rounds == 0) shot("${if (fa) "fa" else "en"}-summary")
                    assertTrue(mine.view.total == mine.view.total.indices.map { seat -> mine.view.log.sumOf { it.points[seat] } }, "totals match the log")
                    val names = mine.view.seats.map { it!!.name }
                    val friendSeat = names.indexOf("Sara")
                    until("both phones have the same scores") { friend.view.total.sorted() == mine.view.total.sorted() }
                    assertTrue(friend.view.total[0] == mine.view.total[friendSeat], "the friend's score is the same on both")
                    val round = mine.view.round
                    tap("go")
                    until("the next round", 90) { mine.view.round != round }
                    rounds++
                }

                // برنامه بسته و دوباره باز می‌شود
                state = AppState(Platform(store, ::clock, http, random = secure))
                shown.value = state
                pass(500)
                until("the app returns to the table by itself") { (state.game as? Online)?.view?.cards?.isNotEmpty() == true }
                until("the table is drawn") { has("scores") }

                tap("scores")
                tap("quit")
                assertTrue(state.game != null && sees(state.game!!.board.words.sure), "leaving asks first")
                tap("quit")
                until("home again") { state.game == null }
                assertTrue(state.table == null && has("friends"), "the table is forgotten")
                until("a computer took the chair") { friend.view.seats.count { it != null && it.bot > 0 } == 2 }

                // کدی که وجود ندارد
                runOnIdle { state.openLink("https://ramji.hoshmand.net/t/abcdefghjk") }
                until("told the table is gone") { sees(strings.error("gone")) }
            }
        } finally {
            other.cancel()
        }
    }
}

class EnglishOnlineTest : PlayOnline() { @Test fun `friends play online`() = play(false) }
class PersianOnlineTest : PlayOnline() { @Test fun `friends play online`() = play(true) }
