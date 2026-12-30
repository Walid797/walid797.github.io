package net.hoshmand.ramji

import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runDesktopComposeUiTest
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.runBlocking
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image

/** صفحه‌های بازی بدون انترنت با انگشت، و عکس‌شان کنار عکس سایت. */
@OptIn(ExperimentalTestApi::class)
class NearLookTest {
    private val four = listOf(Lens("0", LensKind.BACK), Lens("1", LensKind.FRONT), Lens("2", LensKind.BACK), Lens("3", LensKind.BACK))

    private val quiet = object : Http { override suspend fun send(method: String, path: String, headers: Map<String, String>, body: String?): Reply = error("no network") }

    private class Hand(val t: ComposeUiTest, val state: AppState, val l: String) {
        fun pass(ms: Long = 100) { t.mainClock.advanceTimeBy(ms, ignoreFrameDuration = true); Thread.sleep(20); t.waitForIdle() }
        fun until(what: String, more: () -> String = { "" }, done: () -> Boolean) {
            val end = System.currentTimeMillis() + 45_000
            while (!done()) { assertTrue(System.currentTimeMillis() < end, "waited too long: $what (note ${state.note}, page ${state.near!!.page}) ${more()}"); pass() }
        }
        fun has(tag: String) = t.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        fun tap(tag: String) { t.onNodeWithTag(tag).performClick(); repeat(3) { pass() } }
        fun shot(name: String) {
            Zoom.now = 1f
            repeat(4) { pass(150) }
            File("build/shots").mkdirs()
            File("build/shots/near-$l-$name.png").writeBytes(Image.makeFromBitmap(t.onRoot().captureToImage().asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)!!.bytes)
            t.narrowLook("near-$l-$name")
            Zoom.now = Zoom.SMALL
            repeat(3) { t.mainClock.advanceTimeByFrame(); t.waitForIdle() }
        }
    }

    private fun ui(fa: Boolean, name: String, gear: DeskNear, go: Hand.() -> Unit) = runDesktopComposeUiTest(412, 800, testTimeout = 3.minutes) {
        mainClock.autoAdvance = false
        val state = AppState(Platform(MemoryStore().apply { put("lang", if (fa) "fa" else "en"); put("guest", "1"); put("name", name) }, System::currentTimeMillis, quiet, near = gear, random = { n -> ByteArray(n).also { java.security.SecureRandom().nextBytes(it) } }))
        setContent { Small { App(state) } }
        Hand(this, state, if (fa) "fa" else "en").apply { pass(500); go() }
        gear.cut(spares = true)
    }

    @Test fun `the host in English`() = host(false, listOf("Ali", "Sara", "Parwiz"))
    @Test fun `the host in Persian`() = host(true, listOf("علی", "سارا", "پرویز"))

    private fun host(fa: Boolean, names: List<String>) {
        val gear = DeskNear(four)
        val b = NearTest.Phone(names[1]); val c = NearTest.Phone(names[2])
        val s = Strings(fa)
        try {
            ui(fa, names[0], gear) {
                val near = state.near!!
                tap("near"); shot("home")
                fun link(p: NearTest.Phone, first: Boolean) {
                    val old = near.shown
                    tap(if (first) "nrHost" else "nadd")
                    until("the code") { near.page is NearPage.Code && near.shown != old }
                    if (first) shot("h1")
                    runBlocking { p.on { p.near.join() } }
                    until("his camera") { p.near.page is NearPage.Scan }
                    runBlocking { p.on { p.read(near.shown) } }
                    until("his code") { p.near.page is NearPage.Code }
                    tap("nrScan")
                    until("my camera") { near.lenses.size == 4 }
                    if (first) {
                        assertEquals("0", near.lens)
                        gear.broken = setOf("3")
                        tap("lens2")
                        until("the camera that cannot open is left") { state.note == s.nrCamNo && near.lens == "0" && !near.changing }
                        tap("lens1")
                        until("another camera") { near.lens == "2" && !near.changing }
                        assertEquals("2", state.platform.store.get("near.cam"))
                        shot("h2")
                        near.eye.found("RL1|wrong")
                        until("told that it is another code") { (near.page as NearPage.Scan).wrong }
                        shot("wrong")
                    }
                    near.eye.found(p.near.shown)
                    until("connected") { near.page == null && p.game != null }
                }
                link(b, true)
                assertEquals(s.nrIn(names[1]), state.note)
                until("the note is gone") { state.note == null }
                shot("lobbyh")
                link(c, false)
                until("the cards are dealt") { listOf(state.game!!.view, b.view).all { it.stage == Stage.BUILD || it.stage == Stage.REST } }
                repeat(40) { pass(200) }
                shot("table")
                assertTrue(!has("nadd2"))
                // یکی رفت: نوار، و دکمه وصل در لیست دست‌ها
                c.gear.cut(spares = true)
                until("the bar") { near.off == listOf(names[2]) && has("net") }
                shot("net")
                tap("scores")
                until("the button in the list") { has("nadd2") }
                repeat(5) { pass(100) }
                shot("list")
                tap("nadd2")
                until("a new code") { near.page is NearPage.Code && has("pairx") }
                tap("pairx")
                assertEquals(null, near.page)
                tap("scores")
                tap("quit")
                shot("quit")
                tap("quit")
                until("the menu") { state.game == null && state.page == "menu" && !near.playing }
                until("the guest is told") { b.game == null }
            }
        } finally { b.end(); c.end() }
    }

    @Test fun `a guest phone that froze joins again`() { for (ms in listOf(0L, 8000L)) { println("frozen $ms"); guest(false, ms) } }
    @Test fun `a guest waits, then the whole game`() = guest(true)

    private fun guest(whole: Boolean, frozen: Long = 0) {
        val a = NearTest.Phone("Ali"); val c = NearTest.Phone("Parwiz")
        try {
            ui(false, "Sara", DeskNear()) {
                val near = state.near!!
                tap("near"); tap("nrGuest")
                until("the camera") { near.page is NearPage.Scan }
                shot("g1")
                runBlocking { a.on { a.near.host(false) } }
                until("his code") { a.near.page is NearPage.Code }
                near.eye.found(a.near.shown)
                until("my code") { near.page is NearPage.Code }
                shot("g2")
                runBlocking { a.on { (a.near.page as NearPage.Code).scan!!() }; NearTest.until("his camera") { a.near.page is NearPage.Scan }; a.on { a.read(near.shown) } }
                until("connected") { near.page == null && state.game != null }
                repeat(10) { pass(200) }
                shot("lobbyg")
                assertTrue(!has("nadd"))
                // گوشی مهمان چند ثانیه یخ می‌زند (صفحه خاموش، زنگ)
                Thread.sleep(frozen)
                runBlocking { NearTest.connect(a, c, again = true) }
                until("the cards", { "host ${a.view.stage} ${a.view.seats.map { it?.present }} ${a.near.off}, c ${c.view.stage}, me ${state.game?.view?.stage} ${near.off}" }) { state.game!!.view.stage.let { it == Stage.BUILD || it == Stage.REST } }
                if (!whole) return@ui
                var last = -1
                for (round in 1..40) {
                    val g = state.game as Online
                    until("cards of round $round") { listOf(g.view, a.view, c.view).all { it.round == a.view.round && it.round != last && (it.stage == Stage.BUILD || it.stage == Stage.REST) } }
                    last = a.view.round
                    // چهاروالی: دور بی چیدن تمام شده است
                    if (a.view.stage == Stage.BUILD) runBlocking {
                        assertEquals("", g.near!!.act("ready", kotlinx.serialization.json.buildJsonObject { put("rid", kotlinx.serialization.json.JsonPrimitive(g.view.round % 100_000)); put("h", kotlinx.serialization.json.JsonArray(net.hoshmand.ramji.engine.Rules.arrange(g.view.cards).map(::ints))) }).let { if (it == "net") "" else it })
                        a.ready(); c.ready()
                    }
                    until("the result") { listOf(g.view, a.view, c.view).all { it.stage == Stage.REST } }
                    if (g.view.result?.over == true) break
                    runBlocking { a.game!!.next(); c.game!!.next(); g.next() }
                }
                val end = System.currentTimeMillis()
                until("the end", { state.game!!.board.let { "${state.game!!.view.stage} ${state.game!!.view.result} won ${it.won} now ${it.current} go ${it.goOn} ${it.go} total ${it.total}" } }) { pass(300); has("win") }
                println("the win page after ${System.currentTimeMillis() - end} ms")
                repeat(20) { pass(200) }
                shot("win")
            }
        } finally { a.end(); c.end() }
    }
}
