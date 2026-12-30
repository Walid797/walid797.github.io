package net.hoshmand.ramji

import java.security.MessageDigest
import java.security.SecureRandom
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import net.hoshmand.ramji.engine.Rules
import net.hoshmand.ramji.engine.SoloTable.Kind

/** بازی بدون انترنت با اتصال‌های واقعی: اپ با اپ، و اپ با صفحه‌های واقعی سایت در هر دو نقش. */
class NearTest {
    /** یک گوشی: اپ بی‌صفحه. انترنت ندارد. */
    internal class Phone(val name: String, val store: Store = MemoryStore(), val gear: DeskNear = DeskNear()) {
        var ahead = 0L
        val scope = CoroutineScope(Dispatchers.Default.limitedParallelism(1))
        private val offline = object : Http { override suspend fun send(method: String, path: String, headers: Map<String, String>, body: String?): Reply = error("no internet") }
        val state = AppState(Platform(
            store.also { it.put("name", name); it.put("guest", "1") }, { System.currentTimeMillis() + ahead }, offline, near = gear,
            random = { n -> ByteArray(n).also { SecureRandom().nextBytes(it) } }, sha256 = { MessageDigest.getInstance("SHA-256").digest(it) },
        )).also { it.scope = scope }
        val near = state.near!!
        val game get() = state.game as? Online
        val view get() = game?.view ?: TableView()
        suspend fun code() = until("$name shows a code") { near.page is NearPage.Code }.let { near.shown }
        fun read(text: String) = (near.page as NearPage.Scan).read(text)
        suspend fun ready() = assertEquals("", game!!.near!!.act("ready", kotlinx.serialization.json.buildJsonObject { put("rid", kotlinx.serialization.json.JsonPrimitive(view.round % 100_000)); put("h", kotlinx.serialization.json.JsonArray(Rules.arrange(view.cards).map(::ints))) }))
        suspend fun on(what: () -> Unit) = kotlinx.coroutines.withContext(scope.coroutineContext) { what() }
        fun end() { scope.cancel(); gear.cut(spares = true) }
    }

    companion object {
        suspend fun until(what: String, seconds: Int = 20, done: suspend () -> Boolean) {
            val start = System.currentTimeMillis()
            while (!done()) { assertTrue(System.currentTimeMillis() - start < seconds * 1000, "waited too long: $what"); delay(50) }
            println("$what: ${System.currentTimeMillis() - start} ms")
        }

        /** تا کارت‌ها پخش شود. اگر چهاروالی بیاید دور همان دم تمام است و چیدن ندارد؛ پس همه دور بعدی را می‌خواهند. */
        internal suspend fun dealt(what: String, view: () -> TableView, next: suspend () -> Unit, all: suspend () -> Boolean) {
            fun begun() = view().stage == Stage.BUILD || view().stage == Stage.REST && view().result?.kind == Kind.FOUR
            until(what) { begun() }
            while (view().stage != Stage.BUILD) {
                val r = view().round
                println("four of a kind in round $r")
                next()
                until("the round after it") { view().round != r && begun() }
            }
            until("$what, on every phone") { all() }
        }

        /** دو اپ با دو کد وصل می‌شوند؛ [open] صفحه کد میزبان را باز می‌کند. */
        internal suspend fun connect(host: Phone, guest: Phone, again: Boolean = false) {
            val before = host.near.shown
            host.on { if (again) host.near.fix() else host.near.host(more = false) }
            until("${host.name} makes a new code") { host.near.shown != before }
            val one = host.code()
            guest.on { if (guest.near.playing) guest.near.fix() else guest.near.join() }
            until("${guest.name} opens the camera") { guest.near.page is NearPage.Scan }
            guest.on { guest.read(one) }
            until("${guest.name} answers") { guest.near.page is NearPage.Code && guest.near.shown.startsWith("RL1|a|${one.split('|')[2]}|") }
            val two = guest.near.shown
            host.on { (host.near.page as NearPage.Code).scan!!() }
            until("${host.name} opens the camera") { host.near.page is NearPage.Scan }
            host.on { host.read("RL1|a|xxxx|abcd|abcdefghijklmnopqrstuvwx|${"A".repeat(43)}|"); assertTrue((host.near.page as NearPage.Scan).wrong, "another code is refused"); host.read(two) }
            until("connected") { host.near.page == null && guest.near.page == null && guest.game != null }
        }
    }

    @Test fun `three apps play, a link breaks, the host closes and continues`() = runBlocking {
        val a = Phone("Ali"); val b = Phone("سارا"); val c = Phone("Parwiz")
        try {
            connect(a, b)
            assertEquals(Stage.LOBBY, b.view.stage)
            assertTrue(a.near.free); assertTrue(!b.near.free && !b.view.boss && !a.view.boss)
            connect(a, c, again = true)
            dealt("the game begins by itself", { a.view }, { for (p in listOf(a, b, c)) p.game!!.next() }) { listOf(a, b, c).all { it.view.stage == Stage.BUILD } }
            assertEquals(listOf("Ali", "سارا", "Parwiz"), a.view.seats.map { it!!.name })
            assertEquals(listOf("سارا", "Parwiz", "Ali"), b.view.seats.map { it!!.name })
            assertEquals(52, (a.view.cards + b.view.cards + c.view.cards).toSet().size, "every phone has its own cards")
            assertTrue(listOf(a, b, c).all { it.view.result == null })

            assertEquals("", b.game!!.write("hello <all>"))
            until("the message reaches both") { listOf(a, c).all { p -> p.game!!.said.any { it.text == "hello all" } } }
            assertEquals("", c.game!!.throwFace("🔥", 1))
            assertEquals("no", b.game!!.substitute(1).let { if (it == "bad") "no" else it }, "a guest cannot seat a computer")

            // یکی ناگهان قطع شد: بی‌کد وصل می‌شود، دست و جایش همان است
            until("spare links are ready") { delay(1500); true }
            val hand = b.view.cards
            b.gear.cut(1)
            until("the link is broken") { b.gear.opened == 0 }
            until("connected again without a code", 40) { b.gear.opened == 1 && b.game!!.write("back") == "" }
            assertNull(b.near.page)
            assertEquals(hand, b.view.cards)
            until("a hears it") { a.game!!.said.any { it.text == "back" } }

            for (p in listOf(a, b, c)) p.ready()
            until("all three see the result") { listOf(a, b, c).all { it.view.stage == Stage.REST } }
            assertEquals(a.view.total, b.view.total.let { listOf(it[2], it[0], it[1]) })
            assertEquals(a.view.log.map { it.points.sum() }, c.view.log.map { it.points.sum() })
            assertTrue(a.view.result!!.hands.all { it.isNotEmpty() })

            // گوشی میزبان بسته شد و همان میز را ادامه می‌دهد
            val total = a.view.total
            a.end()
            val a2 = Phone("Ali", a.store)
            assertEquals(listOf("سارا", "Parwiz"), a2.near.unfinished())
            a2.on { a2.near.host(more = true) }
            a2.code()
            assertEquals(total, a2.view.total)
            until("b and c see that the host is gone") { b.near.off.isNotEmpty() && c.near.off.isNotEmpty() }
            connect(a2, b, again = true)
            connect(a2, c, again = true)
            until("nobody is missing") { a2.near.off.isEmpty() && a2.view.seats.all { it!!.present } }
            assertEquals(a2.view.total, b.view.total.let { listOf(it[2], it[0], it[1]) })
            for (p in listOf(a2, b, c)) p.game!!.next()
            dealt("the next round", { a2.view }, { for (p in listOf(a2, b, c)) p.game!!.next() }) { listOf(a2, b, c).all { it.view.stage == Stage.BUILD } }

            // مهمان خداحافظی می‌کند، سپس میزبان میز را می‌بندد
            c.game!!.leave()
            until("c is at the menu") { c.game == null && c.state.page == "menu" }
            until("a computer plays for c") { a2.view.seats[2]!!.bot > 0 && b.view.seats[1]!!.bot > 0 }
            a2.game!!.leave()
            until("b is told") { b.game == null && b.state.note == Strings(false).nrEnd }
            assertNull(Phone("Ali", a2.store).near.unfinished())
            a2.end()
        } finally { listOf(a, b, c).forEach { it.end() } }
    }

    @Test fun `a guest who is away for two minutes`() = runBlocking {
        val a = Phone("Ali"); val b = Phone("Sara")
        try {
            connect(a, b)
            a.game!!.addComputer(2)
            dealt("cards", { a.view }, { a.game!!.next(); b.game!!.next() }) { a.view.stage == Stage.BUILD && b.view.stage == Stage.BUILD }
            b.gear.cut(spares = true)
            until("Ali sees it") { a.near.off == listOf("Sara") }
            // دو دقیقه بعد، قدم به قدم تا ساعت میزبان «خواب» به شمار نرود
            repeat(22) { a.ahead += 6000; delay(1100) }
            until("a computer sits for Sara") { a.view.seats[1]!!.bot > 0 && a.near.off.isEmpty() }
            connect(a, b, again = true)
            until("the same seat again") { a.view.seats[1]!!.name == "Sara" && b.view.seats[0]!!.name == "Sara" }
        } finally { a.end(); b.end() }
    }

    @Test fun `codes are the same as on the site`() {
        val sdp = "v=0\r\na=ice-ufrag:Ab+/\r\na=ice-pwd:0123456789abcdef01234567\r\na=fingerprint:sha-256 " + List(32) { "%02X".format(it * 7 and 255) }.joinToString(":") +
            "\r\na=candidate:1 1 udp 2 100.64.0.9 5000 typ host\r\na=candidate:2 1 udp 2 x-y.local 5001 typ host\r\na=candidate:3 1 UDP 2 192.168.43.1 5002 typ host generation 0\r\na=candidate:5 1 udp 2 127.0.0.1 5003 typ host\r\na=candidate:6 1 udp 2 ::1 5004 typ host\r\na=candidate:4 1 tcp 2 192.168.43.1 9 typ host\r\n"
        val code = NearCode.of(sdp, 'o', "ab12")
        assertEquals("RL1|o|ab12|Ab+/|0123456789abcdef01234567|AAcOFRwjKjE4P0ZNVFtiaXB3foWMk5qhqK-2vcTL0tk|192.168.43.1~5002,100.64.0.9~5000,x-y.local~5001", code.toString())
        val back = assertNotNull(NearCode.parse(code.toString()))
        assertEquals(code.sdp(true), back.sdp(true))
        assertEquals(listOf("192.168.43.1", "100.64.0.9"), back.numbers)
        for (bad in listOf("", "RL1", "RL2" + code.toString().drop(3), code.toString().replace("ab12", "ab1"), "https://example.com")) assertNull(NearCode.parse(bad), bad)
    }

    @Test fun `a refused camera and a table that is full`() = runBlocking {
        val a = Phone("Ali", gear = DeskNear(granted = false))
        try {
            a.on { a.near.host(false) }
            until("told about the camera") { (a.near.page as? NearPage.Say)?.again == true }
            assertNull(a.game)
            a.gear.granted = true
            a.on { a.near.again() }
            assertTrue(a.near.page is NearPage.Home)
            a.on { a.near.stop() }
            assertNull(a.near.page)
        } finally { a.end() }
    }
}
