package net.hoshmand.ramji

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.concurrent.Volatile
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/*
 * گپ صوتی میز؛ همان دو راه سایت، پس اپ و سایت سر یک میز با هم گپ می‌زنند:
 * ۱. مستقیم گوشی به گوشی (WebRTC). از آغاز میز وصل می‌شود، نه هنگام روشن شدن میکروفون، و خبر هر حرکت هم از آن می‌رسد.
 * ۲. پشتیبان از سرور، وقتی شبکه راه مستقیم را می‌بندد: ۸ کیلوهرتز، ۴ بیت.
 * صدا هیچ‌جا ضبط نمی‌شود. تنها کسی که میکروفون را روشن کند صدایش می‌رود.
 */

/** میکروفون، بلندگو و اتصال مستقیم؛ هر سکو پیاده‌سازی خود را می‌دهد. */
interface VoiceGear {
    /** اجازه میکروفون؛ اگر لازم باشد از کاربر می‌پرسد. */
    suspend fun allow(): Boolean
    /** میکروفون باز می‌شود. [heard] در نخ صدا صدا زده می‌شود: نمونه‌ها و شمار آن در ثانیه. [lost]: گوشی میکروفون را گرفت. */
    suspend fun open(heard: (ShortArray, Int) -> Unit, lost: () -> Unit): Boolean
    fun shut()
    /** صدای راه پشتیبان، ۸۰۰۰ نمونه در ثانیه؛ پیش از آن [wait] میلی‌ثانیه خاموشی. */
    fun relay(speaker: Int, samples: ShortArray, wait: Int)
    /** اتصال تازه به یک گوشی؛ null یعنی این سکو راه مستقیم ندارد. */
    suspend fun peer(servers: List<IceServer>, news: PeerNews): Peer?
    /** میز بسته شد. */
    fun close()
}

class IceServer(val urls: List<String>, val user: String = "", val key: String = "") {
    val turn get() = user.isNotEmpty()
}

enum class Link { TRYING, UP, SHAKY, FAILED }

/** خبرهای یک اتصال؛ از هر نخی می‌آید. */
interface PeerNews {
    fun state(now: Link)
    fun message(text: String)
}

interface Peer {
    /** پیشنهاد اتصال، با همه نشانی‌های شبکه در آن. */
    suspend fun offer(): String
    suspend fun answer(offer: String): String
    suspend fun accept(answer: String)
    /** صدای من به این گوشی برود یا نه. */
    fun talk(on: Boolean)
    /** صدای او شنیده شود یا نه. */
    fun hear(on: Boolean)
    fun send(text: String)
    /** راه خبر باز است. */
    val open: Boolean
    fun close()
}

/** منتظر نشانی‌های شبکه: همین که راه خوبی یافت شد، دیگر انتظار نمی‌کشد (gathered در سایت). */
class Gathering(private val turn: Boolean) {
    private val good = CompletableDeferred<Long>()
    fun candidate(line: String) {
        if (" relay " in line) good.complete(120) else if (" srflx " in line) good.complete(if (turn) 1500 else 300)
    }
    fun done() { full.complete(Unit) }
    private val full = CompletableDeferred<Unit>()
    suspend fun wait() {
        withTimeoutOrNull(5000) {
            coroutineScope {
                val soon = launch { val ms = good.await(); delay(ms); full.complete(Unit) }
                full.await()
                soon.cancel()
            }
        }
    }
}

/** فشرده‌ساز صدای راه پشتیبان (IMA ADPCM)؛ بیت به بیت مثل سایت. */
internal class Packer {
    private var index = 30

    fun pack(x: ShortArray): ByteArray {
        val s = Step(x[0].toInt(), index)
        val out = ByteArray(4 + (x.size shr 1))
        out[0] = s.value.toByte()
        out[1] = (s.value shr 8).toByte()
        out[2] = s.index.toByte()
        for (k in x.indices) {
            val step = STEPS[s.index]
            var d = x[k] - s.value
            var c = 0
            if (d < 0) { c = 8; d = -d }
            if (d >= step) { c = c or 4; d -= step }
            if (d >= step shr 1) { c = c or 2; d -= step shr 1 }
            if (d >= step shr 2) c = c or 1
            s.move(c)
            val at = 4 + (k shr 1)
            out[at] = (out[at].toInt() or if (k and 1 == 1) c shl 4 else c).toByte()
        }
        index = s.index
        return out
    }

    private class Step(var value: Int, var index: Int) {
        fun move(c: Int): Int {
            val s = STEPS[index]
            var d = s shr 3
            if (c and 4 != 0) d += s
            if (c and 2 != 0) d += s shr 1
            if (c and 1 != 0) d += s shr 2
            value = (value + if (c and 8 != 0) -d else d).coerceIn(-32768, 32767)
            index = (index + MOVES[c and 7]).coerceIn(0, 88)
            return value
        }
    }

    companion object {
        private val MOVES = intArrayOf(-1, -1, -1, -1, 2, 4, 6, 8)
        private val STEPS = intArrayOf(
            7, 8, 9, 10, 11, 12, 13, 14, 16, 17, 19, 21, 23, 25, 28, 31, 34, 37, 41, 45, 50, 55, 60, 66, 73, 80, 88, 97, 107, 118, 130, 143, 157, 173, 190, 209, 230, 253,
            279, 307, 337, 371, 408, 449, 494, 544, 598, 658, 724, 796, 876, 963, 1060, 1166, 1282, 1411, 1552, 1707, 1878, 2066, 2272, 2499, 2749, 3024, 3327, 3660, 4026,
            4428, 4871, 5358, 5894, 6484, 7132, 7845, 8630, 9493, 10442, 11487, 12635, 13899, 15289, 16818, 18500, 20350, 22385, 24623, 27086, 29794, 32767,
        )

        fun unpack(b: ByteArray): ShortArray {
            if (b.size < 5) return ShortArray(0)
            val s = Step(((b[0].toInt() and 255) or (b[1].toInt() shl 8)).toShort().toInt(), (b[2].toInt() and 255).coerceAtMost(88))
            return ShortArray((b.size - 4) * 2) { k -> b[4 + (k shr 1)].toInt().let { s.move(if (k and 1 == 1) it shr 4 and 15 else it and 15) }.toShort() }
        }
    }
}

/** صدای میکروفون را به تکه‌های ۰٫۳ ثانیه‌ای ۸ کیلوهرتزی می‌برد و خاموشی را دور می‌اندازد. تنها در نخ صدا کار می‌کند. */
internal class Tap(private val ready: (ByteArray) -> Unit) {
    private val packer = Packer()
    private val part = ShortArray(PART)
    private var filled = 0
    private var pos = 0.0
    private var sum = 0.0
    private var count = 0
    private var quiet = 9
    private var rate = 0
    // lowpass در ۳۴۰۰ هرتز، مثل BiquadFilterNode سایت
    private var b0 = 0.0; private var b1 = 0.0; private var a1 = 0.0; private var a2 = 0.0
    private var x1 = 0.0; private var x2 = 0.0; private var y1 = 0.0; private var y2 = 0.0

    fun reset() { filled = 0; pos = 0.0; sum = 0.0; count = 0 }

    fun take(x: ShortArray, now: Int) {
        if (now != rate) {
            rate = now
            val w = 2 * PI * minOf(3400.0, now * .45) / now
            val alpha = sin(w) / (2 * 10.0.pow(.7 / 20))
            val a0 = 1 + alpha
            b0 = (1 - cos(w)) / 2 / a0; b1 = (1 - cos(w)) / a0; a1 = -2 * cos(w) / a0; a2 = (1 - alpha) / a0
        }
        val ratio = now / RATE.toDouble()
        for (s in x) {
            val v = s.toDouble()
            val y = b0 * v + b1 * x1 + b0 * x2 - a1 * y1 - a2 * y2
            x2 = x1; x1 = v; y2 = y1; y1 = y
            sum += y; count++
            if (++pos < ratio) continue
            pos -= ratio
            part[filled++] = (sum / count).roundToInt().coerceIn(-32768, 32767).toShort()
            sum = 0.0; count = 0
            if (filled < PART) continue
            filled = 0
            var power = 0.0
            for (p in part) power += (p / 32767.0).let { it * it }
            quiet = if (sqrt(power / PART) > .006) 0 else quiet + 1
            if (quiet < 3) ready(packer.pack(part))
        }
    }

    companion object { const val RATE = 8000; const val PART = 2400 }
}

/** هنگام سکوت تقریباً هیچ نمی‌فرستد. */
private fun thin(sdp: String) = sdp.replace("useinbandfec=1", "useinbandfec=1;usedtx=1")

/** گپ یک میز. همه چیز در نخ [scope] است، جز شنیدن از میکروفون. */
class Voice internal constructor(private val game: Online, private val gear: VoiceGear, private val http: Http, private val clock: () -> Long, private val scope: CoroutineScope) {
    /** میکروفون من روشن است. */
    var on by mutableStateOf(false)
        private set
    private var asking = false

    private class Wire(val key: String, val at: Long) {
        var peer: Peer? = null
        var state = Link.TRYING
        var shaky = 0L
        /** پیشنهاد من رفته و جواب آن نرسیده است. */
        var offered = false
    }
    private val wires = arrayOfNulls<Wire>(3)
    private val tryAt = LongArray(3)
    private val tries = IntArray(3)
    private var ice: List<IceServer>? = null
    private var iceAt = 0L
    @Volatile private var relaying = false

    private fun direct(p: Int) = p in 0..2 && wires[p]?.state == Link.UP
    /** همه آدم‌های میز مستقیم وصل‌اند و خبرها را به هم می‌دهند: پرسیدن تند از سرور لازم نیست. */
    val linked: Boolean get() {
        val v = game.view
        return !v.watching && v.stage != Stage.LOBBY && v.watchers.isEmpty() && (1..2).any { key(it).isNotEmpty() } &&
            (1..2).all { v.seats[it].let { s -> s == null || s.bot > 0 } || direct(it) && wires[it]?.peer?.open == true }
    }

    private fun key(p: Int): String {
        val s = game.view.seats[p] ?: return ""
        return if (!game.view.watching && s.bot == 0 && s.present) "${s.name}|${s.uid}" else ""
    }

    suspend fun run() = try {
        coroutineScope {
            launch { listen() }
            while (true) {
                if (!game.hidden) mesh()
                changed()
                delay(1000)
            }
        }
    } finally {
        stopMic()
        for (p in 0..2) cut(p)
        gear.close()
    }

    /** پس از هر خبر میز: صدای چه کسی شنیده شود و راه پشتیبان لازم است یا نه. */
    internal fun changed() {
        val v = game.view
        relaying = v.watching || v.mix && v.watchers.isNotEmpty() || (1..2).any { p -> v.seats[p].let { it != null && it.bot == 0 && it.present } && !direct(p) }
        for (p in 1..2) wires[p]?.peer?.hear(v.seats[p].let { it != null && it.mic && game.mutes?.has(it.uid, it.name) != true })
        if (on && (v.alone || v.watching && v.myself?.mayTalk != true)) off(quiet = v.watching)
    }

    /* ---------- دکمه میکروفون ---------- */
    /** پاسخ: می‌خواهد از لیدر اجازه بپرسد. */
    suspend fun press(): Boolean {
        val w = game.board.words
        if (asking) return false
        if (on) { off(); return false }
        if (game.view.watching && game.view.myself?.mayTalk != true) {
            if (game.board.sure(MIC)) return true
            game.board.tell(w.micAsk)
            return false
        }
        asking = true
        val tap = Tap { part -> scope.launch { push(part) } }
        try {
            on = gear.allow() && gear.open({ x, rate -> if (relaying) tap.take(x, rate) else tap.reset() }) { scope.launch { off() } }
        } finally { asking = false }
        if (!on) { game.board.tell(w.micNo); return false }
        game.board.tell(w.micOn)
        for (p in 1..2) {
            wires[p]?.peer?.talk(true)
            if (!direct(p)) again(p)
        }
        game.talk(true)
        mesh()
        return false
    }

    fun off(quiet: Boolean = false) {
        if (!on) return
        stopMic()
        if (quiet) return
        game.board.tell(game.board.words.micOff)
        scope.launch { game.talk(false) }
    }

    private fun stopMic() {
        if (!on) return
        on = false
        for (w in wires) w?.peer?.talk(false)
        gear.shut()
    }

    /** انترنت برگشت: بی‌درنگ دوباره. */
    internal fun online() { tries.fill(0); tryAt.fill(0) }
    private fun again(p: Int) { cut(p); tries[p] = 0; tryAt[p] = 0 }

    /* ---------- راه مستقیم ---------- */
    internal fun nudge() { for (w in wires) w?.peer?.let { if (it.open) it.send("p") } }

    private fun cut(p: Int) {
        val w = wires[p] ?: return
        wires[p] = null
        w.peer?.close()
    }

    /** از هر دو نفر، آن که شماره جایش کوچک‌تر است پیشنهاد می‌دهد. */
    private fun mesh() {
        val v = game.view
        if (!game.began || v.arena > 0 && v.stage == Stage.LOBBY) return
        val now = clock()
        for (p in 1..2) {
            val q = wires[p]
            val k = key(p)
            val mineFirst = game.place(0) < game.place(p)
            if (q != null && (q.key != k || q.shaky > 0 && now - q.shaky > 6000 || !direct(p) && q.shaky == 0L && now - q.at > 20_000)) {
                val other = q.key != k
                cut(p)
                if (other) { tries[p] = 0; tryAt[p] = 0 }
            }
            if (k.isEmpty()) { tryAt[p] = 0; continue }
            if (wires[p] != null) continue
            val first = tryAt[p] == 0L
            if (now < tryAt[p]) continue
            if (first && !mineFirst) { tryAt[p] = now + 2500; continue }
            tryAt[p] = now + RETRY[minOf(3, tries[p]++)]
            if (mineFirst) scope.launch { offer(p) } else scope.launch { game.signal(p, """{"r2":1}""", false, 1) }
        }
    }

    private suspend fun servers(): List<IceServer> {
        ice?.let { if (clock() - iceAt < 3_600_000) return it }
        try {
            val r = http.send("GET", "/g/ice?c=${game.seat.code}", game.auth, null)
            val list = parse(r.body)?.get("l").arr().mapNotNull { it.obj() }.map { x -> IceServer(x["urls"].arr().mapNotNull { it.text() }, x["username"].text().orEmpty(), x["credential"].text().orEmpty()) }
            if (r.status == 200 && list.isNotEmpty()) { ice = list; iceAt = clock() }
        } catch (e: CancellationException) { throw e } catch (_: Exception) {}
        return ice ?: STUN
    }

    private suspend fun wire(p: Int): Wire? {
        val list = servers()
        val k = key(p)
        if (k.isEmpty()) return null
        cut(p)
        val q = Wire(k, clock())
        wires[p] = q
        q.peer = gear.peer(list, object : PeerNews {
            override fun state(now: Link) { scope.launch { if (wires[p] === q) turned(p, q, now) } }
            override fun message(text: String) { if (text == "p") scope.launch { game.poke() } }
        })
        val peer = q.peer
        if (peer == null) { if (wires[p] === q) wires[p] = null; return null }
        if (wires[p] !== q) { peer.close(); return null }
        return q
    }

    private fun turned(p: Int, q: Wire, now: Link) {
        q.state = now
        when (now) {
            Link.UP -> { tries[p] = 0; q.shaky = 0; ends[p] = 0 }
            Link.SHAKY -> q.shaky = clock()
            Link.FAILED -> { cut(p); mesh() }
            Link.TRYING -> {}
        }
        changed()
    }

    private suspend fun offer(p: Int) {
        if (wires[p] != null) return
        val q = wire(p) ?: return
        work(p, q) { peer ->
            peer.talk(on)
            val sdp = peer.offer()
            if (wires[p] !== q) return@work
            q.offered = true
            game.signal(p, buildJsonObject { put("o2", sdp) }.toString(), false, 3)
        }
    }

    private suspend fun work(p: Int, q: Wire, go: suspend (Peer) -> Unit) {
        try {
            go(q.peer!!)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (wires[p] === q) cut(p)
        }
    }

    /** پیام اتصال از گوشی دیگر. */
    internal fun signal(p: Int, text: String) {
        if (game.view.watching || p !in 1..2) return
        val m = parse(text) ?: return
        val mineFirst = game.place(0) < game.place(p)
        val offer = m["o2"].text()
        val answer = m["a2"].text()
        val q = wires[p]
        scope.launch {
            if (m["r2"] != null) {
                if (mineFirst && !(q != null && !direct(p) && clock() - q.at < 4000)) {
                    cut(p)
                    tryAt[p] = clock() + RETRY[0]
                    offer(p)
                }
            } else if (answer != null) {
                if (q != null && q.offered) { q.offered = false; work(p, q) { it.accept(thin(answer)) } }
            } else if (offer != null && !mineFirst) {
                tryAt[p] = clock() + 15_000
                val fresh = wire(p) ?: return@launch
                work(p, fresh) { peer ->
                    peer.talk(on)
                    val sdp = peer.answer(thin(offer))
                    if (wires[p] === fresh) game.signal(p, buildJsonObject { put("a2", sdp) }.toString(), true, 3)
                }
            }
        }
    }

    /* ---------- راه پشتیبان ---------- */
    private var sending = 0
    private suspend fun push(part: ByteArray) {
        if (sending >= 5 || !on) return
        sending++
        try {
            withTimeoutOrNull(4000) { http.bytes("POST", "/g/v?c=${game.seat.code}", game.auth + ("content-type" to "application/octet-stream"), part) }
        } catch (e: CancellationException) { throw e } catch (_: Exception) {} finally { sending-- }
    }

    private val ends = LongArray(SPEAKERS)
    private val waits = IntArray(SPEAKERS) { 140 }
    private var last = 0L

    private fun talking(): Boolean {
        val v = game.view
        return (!v.watching || v.mix) && ((if (v.watching) 0 else 1)..2).any { p -> v.seats[p].let { it != null && it.bot == 0 && it.mic } && !direct(p) } ||
            (v.watching || v.mix) && v.watchers.any { it.talking && it.number != v.watcher }
    }

    private suspend fun listen() {
        var heard = 0L
        while (true) {
            var gap = 700L
            try {
                if (talking()) {
                    val r = withTimeoutOrNull(5000) { http.bytes("GET", "/g/v?c=${game.seat.code}&a=$last", game.auth, null) }
                    if (r != null && r.status == 200 && r.body.isNotEmpty()) {
                        heard = clock()
                        unwrap(r.body)
                    }
                    gap = if (clock() - heard < 4000) 220 else 600
                }
            } catch (e: CancellationException) { throw e } catch (_: Exception) { gap = 1500 }
            delay(gap)
        }
    }

    private fun unwrap(b: ByteArray) {
        fun u(i: Int) = b[i].toLong() and 255
        var i = 0
        while (i + 7 <= b.size) {
            val from = u(i + 4).toInt()
            val size = (u(i + 5) or (u(i + 6) shl 8)).toInt()
            last = u(i) or (u(i + 1) shl 8) or (u(i + 2) shl 16) or (u(i + 3) shl 24)
            i += 7
            if (i + size > b.size) return
            val v = game.view
            val p = if (from > 2) from else game.shown(from)
            val who = if (from > 2) v.watchers.find { it.number == from }?.let { it.uid to it.name } else v.seats[p]?.let { it.uid to it.name }
            if (!direct(p) && p < SPEAKERS && (who == null || game.mutes?.has(who.first, who.second) != true)) play(p, Packer.unpack(b.copyOfRange(i, i + size)))
            i += size
        }
    }

    /** اگر تکه‌ها دیر برسد، انتظار کم‌کم بیشتر می‌شود؛ عقب‌ماندگی جمع نمی‌شود. */
    private fun play(p: Int, x: ShortArray) {
        val now = clock()
        var wait = 0
        if (ends[p] < now + 10) {
            waits[p] = if (ends[p] > now - 600) minOf(450, waits[p] + 60) else maxOf(140, waits[p] - 40)
            wait = waits[p]
            ends[p] = now + wait
        }
        if (ends[p] > now + 900) return
        gear.relay(p, x, wait)
        ends[p] += x.size * 1000L / Tap.RATE
    }

    companion object {
        private val RETRY = longArrayOf(6000, 9000, 20_000, 45_000)
        private val STUN = listOf(IceServer(listOf("stun:stun.cloudflare.com:3478", "stun:stun.l.google.com:19302")))
        private const val SPEAKERS = 12
        /** جای میکروفون در پرسش «دوباره بزنید». */
        private const val MIC = 9
    }
}
