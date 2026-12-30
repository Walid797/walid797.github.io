package net.hoshmand.ramji

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import kotlin.math.abs
import kotlin.math.floor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

/** فشرده‌ساز صدا بیت به بیت مثل سایت است؛ دو هش از کود خود سایت ساخته شده. */
class PackerTest {
    private fun hash(all: List<ByteArray>) = MessageDigest.getInstance("SHA-256").apply { all.forEach(::update) }.digest().joinToString("") { "%02x".format(it) }

    @Test fun `the packets are the same as on the site`() {
        val packer = Packer()
        val packets = (0..3).map { k -> packer.pack(ShortArray(2400) { i -> ((if (i / (20 + k * 7) % 2 == 1) 1 else -1) * ((i * 37 + k * 911) % 9000) + (i * i) % 3001).toShort() }) }
        assertEquals("7b76551f68c98f589b61fbf7e6680529ed10addb82ad4fb0f30eb98ee82d8335", hash(packets))
        val sound = packets.map { p -> Packer.unpack(p).let { x -> ByteBuffer.allocate(x.size * 2).order(ByteOrder.LITTLE_ENDIAN).apply { asShortBuffer().put(x) }.array() } }
        assertEquals("1771e60de4a1b2ae65112c6299520de44142c829c2fe03c31ca0dd22ba726481", hash(sound))
        assertEquals(0, Packer.unpack(ByteArray(3)).size)
    }

    @Test fun `speech goes and silence does not`() {
        val parts = mutableListOf<ByteArray>()
        val tap = Tap { parts += it }
        repeat(100) { tap.take(ShortArray(480), 48000) }
        assertEquals(0, parts.size, "silence")
        repeat(90) { n -> tap.take(ShortArray(480) { i -> (9000 * kotlin.math.sin((n * 480 + i) * .05)).toInt().toShort() }, 48000) }
        assertEquals(3, parts.size, "0.9 seconds of speech")
        repeat(300) { tap.take(ShortArray(480), 48000) }
        assertEquals(6, parts.size, "the end of a word is not cut, then silence")
    }
}

/** اپ با صفحه‌های واقعی سایت (Chromium) سر یک میز: هر دو راه صدا، هر دو نقش، بی‌صدا کردن، و خبر فوری. */
class VoiceTest {
    private class Pages(script: String, base: String) {
        private val p = ProcessBuilder("node", script, base).redirectError(ProcessBuilder.Redirect.INHERIT).start()
        private val out = p.inputStream.bufferedReader()
        private val into = p.outputStream.bufferedWriter()
        fun ask(line: String): String {
            into.write(line + "\n"); into.flush()
            while (true) {
                val r = out.readLine() ?: error("the browser is gone: $line")
                if (r.startsWith("= ")) return r.drop(2)
                if (r.startsWith("! ")) error("$line: $r")
                println("page: $r")
            }
        }
        fun heard(n: String, hz: Int) = parse(ask("info $n"))!!["hz"].obj()!![hz.toString()].int() ?: 0
        fun info(n: String, k: String) = parse(ask("info $n"))!![k].text().orEmpty()
        fun end() { p.destroy() }
    }

    private suspend fun until(what: String, seconds: Int = 25, done: suspend () -> Boolean) {
        val start = System.currentTimeMillis()
        while (!done()) { assertTrue(System.currentTimeMillis() - start < seconds * 1000, "waited too long: $what"); delay(100) }
        println("$what: ${System.currentTimeMillis() - start} ms")
    }

    private val base = System.getenv("RAMJI_SERVER")
    private val script = System.getenv("RAMJI_PAGES")

    @Test fun `app leads - direct voice with a page`() = runBlocking {
        if (base == null || script == null) return@runBlocking println("RAMJI_PAGES is not set: voice test skipped")
        val http = LocalHttp(base)
        val scope = CoroutineScope(Dispatchers.Default.limitedParallelism(1))
        val web = Pages(script, base)
        try {
            val seat = (Lobby.create(http, "App", 1, 50) as Lobby.Answer.Sat).seat
            val gear = DeskVoice(1100)
            val me = Online(seat, http, scope, MemoryStore(), System::currentTimeMillis, gear)
            val mutes = Mutes(MemoryStore())
            me.mutes = mutes
            scope.launch { me.run() }
            until("table") { me.view.seats[0] != null }
            assertTrue(me.view.alone.not() || me.view.watchers.isEmpty())
            web.ask("open A 500 direct"); web.ask("join A ${seat.code}")
            until("the page sits") { me.view.seats.count { it != null } == 2 }
            val p = (1..2).first { me.view.seats[it] != null }
            me.addComputer(3 - p)
            web.ask("play A")
            until("connected before any microphone") { me.voice!!.linked && web.info("A", "pc").contains("connected") }
            assertEquals(false, me.view.seats[p]!!.mic)

            me.voice!!.press()
            assertTrue(me.voice!!.on)
            until("the page sees my microphone", 5) { web.info("A", "mics") == "1" }
            until("the page hears me directly", 8) { web.heard("A", 1100) > 3 }

            web.ask("mic A")
            until("I see the page's microphone", 5) { me.view.seats[p]!!.mic }
            until("I hear the page directly", 8) { (gear.direct[500] ?: 0) > 30 }
            assertTrue(gear.relayed.isEmpty(), "nothing over the server: ${gear.relayed}")

            // بی‌صدا
            me.view.seats[p]!!.let { mutes.toggle(it.uid, it.name) }
            delay(1500); val n = gear.direct[500]; delay(1000)
            assertEquals(n, gear.direct[500], "a muted player is not heard")
            me.view.seats[p]!!.let { mutes.toggle(it.uid, it.name) }
            until("heard again", 5) { gear.direct[500]!! > n!! + 20 }

            // خبر فوری از راه مستقیم
            web.ask("clear A")
            val before = gear.messages.get()
            me.write("hello")
            until("my message nudges the page", 3) { web.info("A", "poke").toInt() > 0 }
            println("nudges from the page: ${gear.messages.get()} (before $before)")

            // تلفن زنگ خورد
            gear.lost!!()
            until("a phone call turns the button off", 3) { !me.voice!!.on }
            until("the page sees it", 6) { web.info("A", "mics") == "0" }
            web.ask("mic A")
            until("the page is silent", 6) { !me.view.seats[p]!!.mic }
        } finally { scope.cancel(); web.end() }
    }

    @Test fun `page leads - one direct and one over the server`() = runBlocking {
        if (base == null || script == null) return@runBlocking println("RAMJI_PAGES is not set: voice test skipped")
        val http = LocalHttp(base)
        val scope = CoroutineScope(Dispatchers.Default.limitedParallelism(1))
        val web = Pages(script, base)
        try {
            web.ask("open A 500 direct"); web.ask("open B 800 relay")
            val code = web.ask("create A").trim()
            val gear = DeskVoice(1100)
            val me = Online((Lobby.join(http, "App", 1, code) as Lobby.Answer.Sat).seat, http, scope, MemoryStore(), System::currentTimeMillis, gear)
            scope.launch { me.run() }
            web.ask("join B $code")
            until("the cards are dealt", 30) { me.view.stage != Stage.LOBBY }
            web.ask("play A"); web.ask("play B")
            val a = (1..2).first { me.place(it) == 0 }
            until("connected with A") { web.info("A", "pc").contains("connected") }
            assertFalse(me.voice!!.linked, "B has no direct way")
            me.voice!!.press()
            until("A hears me", 8) { web.heard("A", 1100) > 3 }
            until("B hears me over the server", 8) { web.heard("B", 1100) > 2 }
            web.ask("mic B")
            until("I hear B over the server", 8) { (gear.relayed[800] ?: 0) > 3 }
            web.ask("mic A")
            until("I hear A directly", 8) { (gear.direct[500] ?: 0) > 30 }
            assertEquals(null, gear.relayed[500], "A is not heard twice")
            assertEquals(setOf(500), gear.direct.keys.toSet())
            assertTrue(me.view.seats[a]!!.mic)
            me.voice!!.press()
            until("both see my microphone off", 6) { web.info("A", "mics") == "1" && web.info("B", "mics") == "1" }
            delay(1500)
            web.ask("clear A"); web.ask("clear B"); delay(1500)
            assertEquals(0, web.heard("A", 1100) + web.heard("B", 1100), "nothing is sent when the button is off")
        } finally { scope.cancel(); web.end() }
    }

    @Test fun `no permission`() = runBlocking {
        if (base == null) return@runBlocking
        val http = LocalHttp(base)
        val scope = CoroutineScope(Dispatchers.Default.limitedParallelism(1))
        try {
            val seat = (Lobby.create(http, "App", 1, 50) as Lobby.Answer.Sat).seat
            val me = Online(seat, http, scope, MemoryStore(), System::currentTimeMillis, DeskVoice(1100, granted = false, straight = false))
            scope.launch { me.run() }
            until("table") { me.view.seats[0] != null }
            me.voice!!.press()
            assertFalse(me.voice!!.on)
            assertEquals(me.board.words.micNo, me.board.toast)
        } finally { scope.cancel() }
    }
}
