package net.hoshmand.ramji

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlin.math.abs
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/*
 * بازی بدون انترنت با دوستان؛ همان near.js سایت، پس اپ و سایت سر یک میز می‌نشینند.
 * گوشی میزبان میز را مثل سرور می‌گرداند ([NearRoom]) و به هر مهمان تنها آنچه حق دیدنش را دارد می‌فرستد.
 * اتصال: WebRTC روی همان هات‌سپات یا وای‌فای؛ مشخصات با دو کد QR رد و بدل می‌شود و هیچ سروری در کار نیست.
 */

/** آنچه هر سکو برای این بازی می‌دهد. */
interface NearGear {
    /** اتصال تازه، تنها برای پیام؛ null یعنی نشد. */
    suspend fun line(news: LineNews): NearLine?
    /** خانه‌های سیاه کد QR. */
    fun code(text: String): List<BooleanArray>
    /** اجازه دوربین؛ اگر لازم باشد از کاربر می‌پرسد. */
    suspend fun allow(): Boolean
    /** تصویر زنده دوربین [lens] (خالی یعنی دوربین پشت). تنها تا وقتی روی صفحه است دوربین باز می‌ماند. */
    @Composable fun Camera(lens: String, modifier: Modifier, eye: CameraNews)
    /** عکس کوچک ۱۲۰ پیکسلی من برای گوشی‌های دیگر (data:image/jpeg). */
    suspend fun small(picture: ByteArray): String?
    /** بازی تمام شد. */
    fun rest()
}

interface CameraNews {
    fun found(text: String)
    /** دوربین [lens] باز شد؛ [all] دوربین‌های این گوشی. */
    fun ready(lens: String, all: List<Lens>)
    fun failed(lens: String)
}

enum class LensKind { BACK, ULTRA, TELE, FRONT }
data class Lens(val id: String, val kind: LensKind)

/** از هر نخی می‌آید. */
interface LineNews {
    fun open()
    fun message(text: String)
}

interface NearLine {
    /** مشخصات من با همه نشانی‌ها در آن (حداکثر ۴ ثانیه). */
    suspend fun offer(): String
    suspend fun answer(offer: String): String
    suspend fun accept(answer: String)
    fun candidate(line: String)
    fun send(text: String)
    val open: Boolean
    /** بایت‌هایی که هنوز نرفته است. */
    val waiting: Long
    fun close()
}

/** آنچه [Online] از یک میز بی‌انترنت می‌خواهد. */
interface NearTable {
    val host: Boolean
    /** کسانی که وصل نیستند. */
    fun names(): List<String>
    /** جایی برای دوست دیگری هست (تنها میزبان می‌داند). */
    val free: Boolean
    fun facts(seat: Int): Facts?
    suspend fun act(kind: String, data: JsonObject): String
    fun leave()
}

/** صفحه‌های وصل شدن (#pair در سایت). */
internal sealed interface NearPage {
    data object Home : NearPage
    class Code(val title: (Strings) -> String, val squares: List<BooleanArray>, val text: (Strings) -> String, val scan: (() -> Unit)?) : NearPage
    class Scan(val title: (Strings) -> String, val read: (String) -> Unit) : NearPage { var wrong by mutableStateOf(false) }
    class Say(val title: (Strings) -> String, val text: ((Strings) -> String)? = null, val again: Boolean = false) : NearPage
}

class Near internal constructor(private val state: AppState, private val gear: NearGear) {
    private val store = state.platform.store
    private val clock = state.platform.clock
    private val art = state.art

    internal var page by mutableStateOf<NearPage?>(null)
        private set
    /** کد روی صفحه، برای آزمون. */
    internal var shown = ""
        private set
    /** نوار بالا: کسانی که وصل نیستند (پس از ۴ ثانیه). */
    internal var off by mutableStateOf(emptyList<String>())
        private set
    /** میزبان می‌تواند دوست دیگری را وصل کند. */
    internal var free by mutableStateOf(false)
        private set
    /** دوربین برگزیده و دوربین‌های گوشی. */
    internal var lens by mutableStateOf("")
        private set
    internal var lenses by mutableStateOf(emptyList<Lens>())
        private set
    internal var changing by mutableStateOf(false)
        private set

    private var host: Host? = null
    private var guest: Guest? = null
    private var game: Online? = null
    /** سر میز هستم. */
    internal val playing get() = game != null
    internal val hosting get() = host != null
    private var pending: Pal? = null
    private var allowed = false
    private var jobs = mutableListOf<Job>()

    private val scope get() = checkNotNull(state.scope)
    private fun random(n: Int): Int {
        val limit = (1L shl 32) - (1L shl 32) % n
        while (true) {
            val u = state.platform.random(4).fold(0L) { a, b -> a shl 8 or (b.toLong() and 255) }
            if (u < limit) return (u % n).toInt()
        }
    }
    private fun word(n: Int) = CharArray(n) { "0123456789abcdefghijklmnopqrstuvwxyz"[random(36)] }.concatToString()
    private val phone: String get() = store.get("near.gid")?.takeIf { GID.matches(it) } ?: word(12).also { store.put("near.gid", it) }

    /* ---------- یک اتصال ---------- */
    internal class Spare(val id: String, val pal: Pal) { var answer: String? = null }
    internal inner class Pal {
        lateinit var line: NearLine
        var at = 0L
        var up = false
        var dead = false
        var seat = -1
        var gid = ""
        var who = Sitter()
        var ok = false
        var seen = Seen()
        var ips = emptyList<String>()
        var spares = mutableListOf<Spare>()
        var asks = mutableMapOf<String, CompletableDeferred<Unit>>()
        var parts = mutableMapOf<String, Array<ByteArray?>>()
        var more: CompletableDeferred<Unit>? = null
        var triedAt = 0L
        var trying: Pal? = null
        var late: Job? = null
        /** تصویرها هنوز می‌رسد: دیدهای میز منتظر می‌ماند. */
        var held: MutableList<JsonObject>? = null

        val live get() = !dead && line.open && clock() - at < DEAD
        fun put(o: JsonObject): Boolean {
            if (dead || !line.open) return false
            line.send(o.toString())
            return true
        }
        fun put(kind: String, vararg more: Pair<String, JsonElement>) = put(JsonObject(mapOf("k" to JsonPrimitive(kind)) + more))
        fun kill() {
            if (dead) return
            dead = true
            late?.cancel()
            asks.values.forEach { it.complete(Unit) }
            spares.forEach { it.pal.kill() }
            all -= this
            line.close()
        }
    }
    private val all = mutableSetOf<Pal>()

    private suspend fun pal(hear: suspend (Pal, JsonObject) -> Unit, up: (Pal) -> Unit = {}): Pal? {
        val p = Pal()
        val mine = scope
        p.line = gear.line(object : LineNews {
            override fun open() {
                mine.launch {
                    if (p.dead || p.up) return@launch
                    p.up = true
                    p.at = clock()
                    p.late?.cancel()
                    up(p)
                }
            }
            override fun message(text: String) {
                if (text.length > 200_000) return
                val d = parse(text) ?: return
                mine.launch {
                    if (p.dead) return@launch
                    p.at = clock()
                    try { if (!pictures(p, d)) hear(p, d) } catch (e: CancellationException) { throw e } catch (e: Exception) { println("near: $e") }
                }
            }
        }) ?: return null
        all += p
        return p
    }

    /* ---------- تصویرهای ویژه (چوکی، قالب، میز) که گوشی دیگر ندارد: از گوشی به گوشی ---------- */
    private fun arts(l: JsonElement?) = l.arr().mapNotNull { it.text() }.filter(ART::matches).distinct().take(20)
    private fun artsOf(s: Sitter?, lead: Boolean): List<String> = if (s == null || s.bot > 0) emptyList() else buildList {
        if (s.chair > 0) add("/i/chair${s.chair}.webp")
        if (s.frame > 0) add("/i/frame${s.frame}.webp")
        if (s.table > 0) add("/i/table${s.table}.webp")
        if (lead) { add("/i/tall${s.table.coerceAtLeast(1)}.webp"); add("/i/back${s.back.coerceAtLeast(1)}.webp") }
    }

    /** آنچه ندارم می‌خواهم؛ حداکثر ۶ ثانیه. */
    private suspend fun ask(p: Pal, list: List<String>) {
        list.filter { art.own(it) == null }.map { u ->
            val got = CompletableDeferred<Unit>()
            p.asks[u] = got
            if (!p.put("want", "u" to JsonPrimitive(u))) got.complete(Unit)
            scope.launch { withTimeoutOrNull(6000) { got.await() }; p.asks -= u; p.parts -= u }
        }.joinAll()
    }

    private suspend fun pictures(p: Pal, d: JsonObject): Boolean {
        val u = d["u"].text().orEmpty()
        when (d["k"].text()) {
            "want" -> if (ART.matches(u)) scope.launch {
                val b = art.own(u)
                if (b == null) { p.put("img", "u" to JsonPrimitive(u), "of" to JsonPrimitive(0)); return@launch }
                val of = (b.size + PART - 1) / PART
                for (i in 0 until of) {
                    while (!p.dead && p.line.waiting > 1_000_000) delay(20)
                    val piece = BYTES.encode(b, i * PART, minOf(b.size, (i + 1) * PART)).trimEnd('=')
                    if (!p.put("img", "u" to JsonPrimitive(u), "n" to JsonPrimitive(i), "of" to JsonPrimitive(of), "b" to JsonPrimitive(piece))) return@launch
                }
            }
            "img" -> {
                val done = p.asks[u] ?: return true
                val of = d["of"].whole() ?: 0
                val n = d["n"].whole() ?: -1
                if (of !in 1..60) { done.complete(Unit); return true }
                val l = p.parts.getOrPut(u) { arrayOfNulls(of) }
                if (n in l.indices) l[n] = runCatching { BYTES.decode(d["b"].text().orEmpty()) }.getOrNull()
                if (l.all { it != null }) {
                    p.parts -= u
                    art.lend(u, l.fold(ByteArray(0)) { a, b -> a + b!! })
                    done.complete(Unit)
                }
            }
            else -> return false
        }
        return true
    }

    /* ---------- خود من ---------- */
    private val signed get() = state.token != null && state.profile != null && state.live != null
    private fun mine(): Pair<Sitter, Facts?> {
        val name = cleanName(state.player)
        if (!signed) return Sitter(name, state.face) to null
        val u = state.profile!!
        val l = state.live!!
        val pic = store.get("near.thumb")?.takeIf { u.pic.isNotEmpty() && it.startsWith(u.pic + " ") }?.substringAfter(' ').orEmpty()
        val chair = u.chair.coerceAtLeast(1)
        val table = u.table.coerceAtLeast(1)
        return Sitter(name, state.face, pic, u.level.coerceAtLeast(1), u.frame.coerceAtLeast(1), chair, table, u.back.coerceAtLeast(1), l.title.coerceAtLeast(1)) to
            Facts(u.level.coerceAtLeast(1), l.title.coerceAtLeast(1), l.points, l.games, l.wins, l.hammers, chair, table)
    }

    /** عکس خودم برای وقت بی‌انترنتی، کوچک و در گوشی خودم. */
    internal fun thumb() {
        val pic = state.profile?.pic.orEmpty()
        if (pic.isEmpty()) return store.put("near.thumb", null)
        if (making || store.get("near.thumb")?.startsWith("$pic ") == true) return
        making = true
        state.launch {
            runCatching { state.platform.load("/g/p/$pic")?.let { gear.small(it) } }.getOrNull()?.takeIf { it.length < 24_000 }?.let { store.put("near.thumb", "$pic $it") }
            making = false
        }
    }
    private var making = false

    private fun tell(text: (Strings) -> String) = state.tell(text(Strings(state.fa)))

    /* ---------- صفحه آغاز ---------- */
    private class Kept(val at: Long, val ver: Int, val room: JsonObject)
    private fun kept(): Kept? {
        val v = store.get("near.table")?.let(::parse)
        val r = v?.get("r").obj()
        val at = v?.get("at").long() ?: 0
        if (r != null && r["phase"].text() != "lobby" && abs(clock() - at) < KEEP) return Kept(at, v!!["ver"].int() ?: 1, r)
        store.put("near.table", null)
        return null
    }

    /** نام دوستان میز نگه‌داشته‌شده؛ null یعنی میزی برای ادامه نیست. */
    internal fun unfinished(): List<String>? = kept()?.room?.get("seats").arr().takeIf { it.isNotEmpty() }?.drop(1)?.mapNotNull { it.obj() }?.filter { (it["bot"].int() ?: 0) == 0 }?.map { cleanName(it["name"].text().orEmpty()) }

    fun open() {
        if (playing || state.scope == null) return
        shut()
        page = NearPage.Home
    }

    private fun shut() { allowed = false; if (page is NearPage.Scan) page = null }

    /** دکمه بستن. */
    fun stop() {
        shut()
        pending?.kill()
        pending = null
        page = null
    }

    /** اپ از پیش چشم رفت. */
    internal fun hidden() {
        host?.save()
        if (allowed && !playing) stop()
    }

    private suspend fun ready(): Boolean {
        if (allowed) return true
        if (!gear.allow()) { camera(); return false }
        allowed = true
        return true
    }
    private fun camera() { page = NearPage.Say({ it.nrCamH }, { it.nrCam }, again = true) }

    fun again() { if (playing) fix() else open() }
    fun fix() { state.launch { if (host != null) invite() else join() } }

    private fun scan(title: (Strings) -> String, want: Char, id: String?, done: (NearCode) -> Unit) {
        lens = store.get("near.cam").orEmpty()
        lateinit var p: NearPage.Scan
        p = NearPage.Scan(title) { text ->
            if (page === p) {
                val o = NearCode.parse(text)
                if (o == null || o.kind != want || id != null && o.id != id) p.wrong = true
                else { page = NearPage.Say({ it.nrPrep }); done(o) }
            }
        }
        page = p
    }

    /** خبرهای دوربین صفحه خواندن کد. */
    internal val eye = object : CameraNews {
        private var good = ""
        override fun found(text: String) { if (text.startsWith("RL1")) state.launch { (page as? NearPage.Scan)?.read(text) } }
        override fun ready(lens: String, all: List<Lens>) { state.launch {
            if (changing) store.put("near.cam", lens)
            good = lens
            this@Near.lens = lens
            changing = false
            lenses = all.sortedBy { it.kind }
        } }
        override fun failed(lens: String) { state.launch {
            if (page !is NearPage.Scan) return@launch
            // دوربین برگزیده باز نشد: دوربین پیشین، سپس دوربین پشت
            if (lens.isEmpty()) { changing = false; return@launch camera() }
            if (changing) tell { it.nrCamNo } else store.put("near.cam", null)
            changing = false
            this@Near.lens = good.takeIf { it != lens }.orEmpty()
        } }
    }

    internal fun pick(l: Lens) {
        if (changing || l.id == lens) return
        changing = true
        lens = l.id
    }

    private fun say(title: (Strings) -> String) { page = NearPage.Say(title) }
    private fun failed(p: Pal) {
        if (p !== pending) return
        p.kill()
        pending = null
        shut()
        page = NearPage.Say({ it.nrFail }, { it.nrFailP }, again = true)
    }

    /* ---------- میزبان ---------- */
    fun host(more: Boolean) {
        state.launch {
            if (playing || !ready() || playing) return@launch
            val old = if (more) kept() else { store.put("near.table", null); null }
            val h = Host(old)
            host = h
            sit(h, h.desk.id)
            h.start()
            invite()
        }
    }

    private fun sit(table: NearTable, id: String) {
        game = Online(Seat(id, ""), state.platform.http, scope, store, clock, near = table).also(state::sitNear)
        var since = 0L
        jobs += scope.launch {
            while (true) {
                val l = if (game?.view?.seats?.any { it != null } == true) table.names() else emptyList()
                if (l.isEmpty()) since = 0 else if (since == 0L) since = clock()
                off = if (since > 0 && clock() - since >= 4000) l else emptyList()
                free = table.host && table.free
                delay(if (table.host) 300 else 1000)
            }
        }
    }

    private suspend fun invite() {
        val h = host ?: return
        if (!ready()) return
        pending?.kill()
        val p = pal(h::hear) { say { it.nrCon } } ?: return cannot()
        pending = p
        val id = word(4)
        val sdp = try { p.line.offer() } catch (e: CancellationException) { throw e } catch (e: Exception) { return failed(p) }
        if (p !== pending || p.dead || !allowed) return
        show({ it.nrH1 }, NearCode.of(sdp, 'o', id), { it.nrH1p }) {
            scan({ it.nrH2 }, 'a', id) { o ->
                say { it.nrCon }
                p.ips = o.numbers
                p.late = scope.launch { delay(30_000); if (!p.up) failed(p) }
                state.launch { try { p.line.accept(o.sdp(true)) } catch (e: CancellationException) { throw e } catch (e: Exception) { failed(p) } }
            }
        }
    }
    private fun cannot() { shut(); page = NearPage.Say({ it.nrFail }, { it.nrFailP }, again = true) }

    private fun show(title: (Strings) -> String, code: NearCode, text: (Strings) -> String, scan: (() -> Unit)? = null) {
        shown = code.toString()
        page = NearPage.Code(title, gear.code(shown), text, scan)
    }

    private inner class Host(old: Kept?) : NearTable {
        override val host = true
        val desk = old?.let { NearRoom.restore(it.room, this@Near::random) } ?: NearRoom(this@Near::random, word(8))
        private val pals = arrayOfNulls<Pal>(3)
        private var ver = if (old != null) old.ver + 1000 else 1
        private var timer: Job? = null
        private var last = clock()
        private var over = false
        private var was = ""

        init {
            val (me, numbers) = mine()
            if (desk.phase != "lobby") {
                desk.shift(maxOf(0, clock() - old!!.at))
                val before = desk.seats[0]!!
                desk.seats[0] = if (signed) me else before.copy(name = me.name, look = me.look, pic = "", frame = 0, chair = 0)
                desk.wake(clock())
            } else {
                desk.ids[0] = phone
                desk.sit(0, me)
            }
            desk.facts[0] = numbers
        }

        private fun on() = List(3) { it == 0 || pals[it]?.live == true }
        fun save() {
            if (!over) store.put("near.table", buildJsonObject { put("at", clock()); put("ver", ver); put("r", desk.save()) }.toString())
        }

        fun end() { over = true; timer?.cancel() }

        fun start() {
            push()
            run()
            jobs += scope.launch {
                while (true) {
                    delay(2000)
                    for (p in pals.toList()) if (p != null) {
                        p.put("h")
                        if (!p.live && !p.dead) rescue(p)
                    }
                }
            }
        }

        private fun push() {
            ver++
            desk.patient()
            save()
            val o = on()
            val n = clock()
            pals.forEachIndexed { i, p ->
                if (p != null && p.ok && p.live && p.put("v", "v" to desk.view(i, n, p.seen, o, "$ver.1"))) p.seen = Seen(desk.game, desk.logged, desk.lastEvent)
            }
            game?.let { it.take(desk.view(0, n, it.seen, o)) }
        }

        private fun run() {
            timer?.cancel()
            if (over) return
            val n = clock()
            // گوشی میزبان خواب بود: ساعت بازی هم خواب بوده
            if (n - last > 9000) desk.shift(n - last - 1000)
            last = n
            val o = on()
            val a = desk.watch(o, n)
            val b = desk.advance(n)
            if (a || b || o.toString() != was) { was = o.toString(); push() }
            timer = scope.launch {
                delay(((desk.due().takeIf { it > 0 } ?: (n + 1000)) - clock()).coerceIn(60, 1000))
                timer = null
                run()
            }
        }

        private fun numbers() { val l = JsonArray(desk.facts.map { it.pack() }); pals.forEach { it?.put("f", "l" to l) } }

        /** جای کسی که می‌آید: جای خودش، جای خالی، یا جای کامپیوتر. */
        private fun place(gid: String): Int {
            val i = (1..2).firstOrNull { desk.ids[it] == gid } ?: (1..2).firstOrNull { desk.seats[it] == null }
            if (i != null) return i
            val bots = (1..2).filter { desk.seats[it]!!.bot > 0 }
            return bots.firstOrNull { desk.ids[it].isEmpty() } ?: bots.firstOrNull() ?: -1
        }
        private fun seat(i: Int, who: Sitter) {
            val old = desk.seats[i]
            if (old != null && old.bot == 0) { desk.seats[i] = who; return }
            desk.clear(i)
            desk.sit(i, who)
            desk.seated(clock())
        }
        private fun refuse(p: Pal, why: String) { p.put("no", "e" to JsonPrimitive(why)); scope.launch { delay(800); p.kill() } }

        private suspend fun admit(p: Pal, d: JsonObject) {
            if (d["p"].whole() != PROTO) return refuse(p, "nrOld")
            val gid = d["gid"].text().orEmpty()
            val who = d["who"].obj()
            if (!GID.matches(gid) || gid == desk.ids[0] || who == null) return p.kill()
            val w = Sitter.of(who)
            val i = place(gid)
            if (w.name.isEmpty() || i < 0) return refuse(p, "nrFull")
            p.gid = gid
            p.who = w
            p.ok = false
            p.seat = i
            desk.ids[i] = gid
            pals[i]?.takeIf { it !== p }?.kill()
            pals[i] = p
            desk.facts[i] = Facts.of(who["f"].obj())
            val pictures = artsOf(w, false)
            ask(p, pictures)
            pals.filterNotNull().filter { it !== p && it.ok && it.live }.map { q ->
                scope.launch {
                    val got = CompletableDeferred<Unit>()
                    q.more = got
                    if (q.put("more", "l" to JsonArray(pictures.map { JsonPrimitive(it) }))) withTimeoutOrNull(5000) { got.await() }
                }
            }.joinAll()
            if (p.dead || over) return
            val u = d["u"].obj()
            p.seen = Seen(u?.get("g").whole()?.takeIf { it >= 0 } ?: 0, u?.get("n").whole()?.takeIf { it >= 0 } ?: 0, u?.get("m").whole()?.takeIf { it >= 0 } ?: 0)
            seat(i, w)
            val here = desk.seats.flatMapIndexed { j, s -> if (j == i) emptyList() else artsOf(s, j == 0) }
            if (!p.put("ok", "id" to JsonPrimitive(desk.id), "f" to JsonArray(desk.facts.map { it.pack() }), "l" to JsonArray(here.map { JsonPrimitive(it) }))) return
            p.ok = true
            numbers()
            if (p === pending || pending?.dead == true) pending = null
            shut()
            page = null
            tell { it.nrIn(w.name) }
            push()
            run()
            spares(p)
        }

        suspend fun hear(p: Pal, d: JsonObject) {
            val kind = d["k"].text()
            if (kind == "h") { d["t"].text()?.toDoubleOrNull()?.let { p.put("t", "t" to d["t"]!!, "n" to JsonPrimitive(clock())) }; return }
            if (kind == "hi") { scope.launch { admit(p, d) }; return }
            val i = p.seat
            if (i < 0 || pals[i] !== p) return
            if (kind == "got") { p.more?.complete(Unit); return }
            if (kind == "sa") { p.spares.find { it.id == d["id"].text() }?.answer = d["s"].text(); return }
            if (!p.ok) return
            // بیشتر از دو دقیقه نبود و کامپیوتر جایش را گرفته بود
            if ((desk.seats[i]?.bot ?: 0) > 0) { seat(i, p.who); push() }
            if (kind == "bye") {
                p.ok = false
                pals[i] = null
                desk.ids[i] = ""
                desk.facts[i] = null
                desk.act(i, "leave", NOTHING, clock())
                scope.launch { delay(500); p.kill() }
                numbers()
                push()
                run()
            } else if (kind == "a") {
                val e = d["a"].text().let { a -> if (a in ALLOW) desk.act(i, a!!, d["d"].obj() ?: NOTHING, clock()) else "bad" }
                if (e.isEmpty()) { push(); run() }
                p.put("r", "n" to (d["n"] ?: JsonNull), "e" to JsonPrimitive(e))
            }
        }

        /** یدک: تا اتصال برقرار است، مشخصات دو اتصال دیگر رد و بدل می‌شود. اگر این یکی قطع شد، بی‌کد دوباره وصل می‌شود. */
        private suspend fun spares(p: Pal) {
            while (p.spares.size < SPARES && p.live && !over) {
                val s = Spare(word(4), pal(::hear) ?: return)
                p.spares += s
                val sdp = try { s.pal.line.offer() } catch (e: CancellationException) { throw e } catch (e: Exception) { return s.pal.kill() }
                p.put("so", "id" to JsonPrimitive(s.id), "s" to JsonPrimitive(sdp))
            }
        }

        private fun rescue(p: Pal) {
            val s = p.spares.find { it.answer != null } ?: return
            if (p.triedAt > 0 && clock() - p.triedAt < 25_000) return
            p.triedAt = clock()
            p.spares -= s
            p.trying?.kill()
            p.trying = s.pal
            s.pal.ips = p.ips
            val known = p.ips.firstOrNull()
            val answer = s.answer!!.replace(LOCAL) { m -> m.groupValues[1] + (known ?: m.groupValues[2]) + m.groupValues[3] }
            state.launch { try { s.pal.line.accept(answer) } catch (e: CancellationException) { throw e } catch (e: Exception) { } }
        }

        override fun names() = (1..2).filter { i -> desk.seats[i].let { it != null && it.bot == 0 } && pals[i]?.live != true }.map { desk.seats[it]!!.name }
        override val free get() = (1..2).any { i -> desk.seats[i].let { it == null || it.bot > 0 } || pals[i]?.live != true }
        override fun facts(seat: Int) = desk.facts.getOrNull(seat)

        override suspend fun act(kind: String, data: JsonObject): String {
            val e = desk.act(0, kind, data, clock())
            if (e.isEmpty()) {
                if (kind == "unbot") data["i"].int()?.let { j ->
                    val p = pals[j]
                    pals[j] = null
                    desk.ids[j] = ""
                    desk.facts[j] = null
                    p?.kill()
                }
                push()
                run()
            }
            return e
        }

        /** میزبان می‌رود: بازی برای همه تمام می‌شود. */
        override fun leave() {
            if (over) return
            over = true
            timer?.cancel()
            store.put("near.table", null)
            pals.forEach { it?.put("end") }
            scope.launch { delay(350); finish(null) }
        }
    }

    /* ---------- مهمان ---------- */
    private var link: Pal? = null
    private val spare = mutableListOf<Pal>()
    /** ساعت میزبان: [behind] تفاوت با ساعت من؛ [trip] و [at] پاسخی که از آن دانسته شد. */
    private class Tick(val behind: Long, val trip: Long, val at: Long)
    private var tick: Tick? = null

    private fun tell(server: Long, asked: Long, got: Long) {
        val r = got - asked
        val t = tick
        if (r < 0 || t != null && r > t.trip * 1.1 && t.behind >= server - got - 5 && t.behind <= server - asked + 5 && got - t.at in 0..120_000) return
        tick = Tick(server - (asked + got) / 2, r, got)
        game?.behind(tick!!.behind)
    }

    private inner class Guest(val id: String) : NearTable {
        override val host = false
        var facts: List<Facts?> = List(3) { null }
        val waiting = mutableMapOf<Int, CompletableDeferred<String>>()
        private var n = 0
        private var ver = 0

        fun take(v: JsonObject) {
            val now = v["k"].text().orEmpty().substringBefore('.').toIntOrNull() ?: 0
            if (now < ver) return
            ver = now
            game?.take(v)
        }
        override fun names() = if (link?.live == true) emptyList() else listOf(cleanName(game?.boss.orEmpty()))
        override val free get() = false
        override fun facts(seat: Int) = facts.getOrNull(seat)
        override suspend fun act(kind: String, data: JsonObject): String {
            val k = ++n
            val answer = CompletableDeferred<String>()
            waiting[k] = answer
            return try {
                if (link?.put("a", "n" to JsonPrimitive(k), "a" to JsonPrimitive(kind), "d" to data) == true) withTimeoutOrNull(5000) { answer.await() } ?: "net"
                else { delay(300); "net" }
            } finally { waiting -= k }
        }
        override fun leave() {
            link?.put("bye")
            scope.launch { delay(350); finish(null) }
        }
    }

    private fun greet(p: Pal) {
        val (w, f) = mine()
        val seen = game?.takeIf { guest != null && it.began }?.seen
        p.put(
            "hi", "p" to JsonPrimitive(PROTO), "gid" to JsonPrimitive(phone), "who" to JsonObject(w.pack() + ("f" to f.pack())),
            "u" to if (seen == null) NOTHING else buildJsonObject { put("g", seen.game); put("n", seen.log); put("m", seen.event) },
        )
    }

    private suspend fun hear(p: Pal, d: JsonObject) {
        when (d["k"].text()) {
            "t" -> if (p === link) tell(d["n"].long() ?: return, d["t"].long() ?: return, clock())
            "no" -> {
                p.kill()
                if (guest != null) return
                pending = null
                shut()
                val why = d["e"].text()
                page = NearPage.Say({ it.nrFail }, { if (why == "nrOld") it.nrOld else if (why == "nrFull") it.nrFull else it.nrFailP }, again = true)
            }
            "ok" -> {
                val id = d["id"].text()?.takeIf(TABLE::matches) ?: return p.kill()
                if (guest != null && guest!!.id != id) return finish { it.nrOther }
                link?.takeIf { it !== p }?.kill()
                link = p
                if (pending === p) pending = null
                spare -= p
                p.held = mutableListOf()
                ask(p, arts(d["l"]))
                val first = guest == null
                if (first && playing) return p.kill()
                val g = guest ?: Guest(id).also { guest = it }
                g.facts = d["f"].arr().let { f -> List(3) { Facts.of(f.getOrNull(it).obj()) } }
                if (first) {
                    sit(g, id)
                    tick?.let { game?.behind(it.behind) }
                    jobs += scope.launch { while (true) { delay(2000); pulse() } }
                }
                val l = p.held.orEmpty()
                p.held = null
                l.forEach(g::take)
                shut()
                page = null
                for (ms in listOf(0L, 120, 300)) scope.launch { delay(ms); pulse() }
            }
            "so" -> {
                // یدک: بدون نشانی میزبان می‌ماند تا روزی که او سراغش بیاید
                val offer = d["s"].text() ?: return
                val q = pal(::hear, ::greet) ?: return
                try {
                    p.put("sa", "id" to (d["id"] ?: JsonNull), "s" to JsonPrimitive(q.line.answer(offer.replace(Regex("a=candidate:.*\\r\\n"), ""))))
                } catch (e: CancellationException) { throw e } catch (e: Exception) { return q.kill() }
                spare += q
                while (spare.size > 4) spare.removeAt(0).kill()
            }
            else -> if (p === link) fromHost(p, d)
        }
    }

    private suspend fun fromHost(p: Pal, d: JsonObject) {
        when (d["k"].text()) {
            "v" -> {
                val v = cleaned(d["v"].obj()) ?: return
                val n = clock()
                val now = v["now"].long() ?: return
                if (tick == null || abs(now - n - tick!!.behind) > 1500) tell(now, n - 60, n)
                p.held?.let { it += v; return }
                guest?.take(v)
            }
            "r" -> guest?.waiting?.get(d["n"].int() ?: -1)?.complete(d["e"].text().orEmpty())
            "f" -> guest?.facts = d["l"].arr().let { f -> List(3) { Facts.of(f.getOrNull(it).obj()) } }
            "more" -> { ask(p, arts(d["l"])); p.put("got") }
            "end" -> finish { it.nrEnd }
        }
    }

    private fun pulse() { link?.put("h", "t" to JsonPrimitive(clock())) }

    /** دیدی که از گوشی میزبان آمده، پس از بررسی (cleanV). */
    private fun cleaned(v: JsonObject?): JsonObject? {
        val seats = (v?.get("seats") as? JsonArray)?.takeIf { it.size == 3 } ?: return null
        if ((v["log"].obj()?.get("l") as? JsonArray) == null || v["ev"] !is JsonArray) return null
        fun art(k: String) = JsonPrimitive(v[k].whole()?.takeIf { it in 1..12 } ?: 1)
        return JsonObject(v - setOf("me", "give", "pay", "ar", "bet") + mapOf(
            "seats" to JsonArray(seats.map { x -> x.obj()?.let { s ->
                JsonObject(Sitter.of(s, bots = true).pack() + mapOf("on" to JsonPrimitive(if (s["on"].flag()) 1 else 0)))
            } ?: JsonNull }),
            "tb" to art("tb"), "bk" to art("bk"), "sp" to JsonArray(emptyList()),
            "ev" to JsonArray(v["ev"].arr().mapNotNull { it.obj() }.filter { it["f"].whole() in 0..2 }.mapNotNull { e ->
                when (e["k"].text()) {
                    "m" -> JsonObject(e + ("x" to JsonPrimitive(clean(e["x"].text().orEmpty()).take(240))))
                    "e" -> e.takeIf { it["x"].text() in FACES }
                    else -> null
                }
            }),
        ))
    }

    fun join() {
        state.launch {
            if (playing && guest == null || !ready()) return@launch
            scan({ it.nrG1 }, 'o', null) { o -> state.launch { answer(o) } }
        }
    }

    private suspend fun answer(o: NearCode) {
        pending?.kill()
        val p = pal(::hear) { say { it.nrCon }; greet(it) } ?: return cannot()
        pending = p
        val sdp = try { p.line.answer(o.sdp(false)) } catch (e: CancellationException) { throw e } catch (e: Exception) { return failed(p) }
        if (p !== pending || p.dead) return
        show({ it.nrG2 }, NearCode.of(sdp, 'a', o.id), { it.nrG2p })
        // نشانی میزبان دیرتر داده می‌شود، چون جستجو پیش از خواندن کد دوم تمام می‌شود
        p.late = scope.launch { delay(12_000); if (!p.up) o.lines().forEach(p.line::candidate) }
    }

    /* ---------- پایان ---------- */
    /** همه چیز بسته می‌شود و منو باز می‌شود، با [why]. */
    private fun finish(why: ((Strings) -> String)?) {
        if (!playing) return
        close()
        state.nearEnded(why?.invoke(Strings(state.fa)))
    }

    /** بازی دیگری باز می‌شود: میز میزبان برای ادامه می‌ماند. */
    internal fun drop() {
        if (!playing) return
        host?.save()
        close()
    }

    private fun close() {
        jobs.forEach { it.cancel() }
        jobs.clear()
        host?.end()
        host = null
        guest = null
        game = null
        link = null
        tick = null
        spare.clear()
        stop()
        all.toList().forEach { it.kill() }
        off = emptyList()
        free = false
        gear.rest()
    }

    private companion object {
        const val PROTO = 1
        /** پس از این بی‌خبری، اتصال مرده است. */
        const val DEAD = 7000L
        /** میز میزبان تا نیم ساعت برای ادامه می‌ماند. */
        const val KEEP = 1_800_000L
        const val SPARES = 2
        const val PART = 12_000
        val ALLOW = setOf("emo", "msg", "next", "minus", "ready")
        val GID = Regex("^[A-Za-z0-9_]{12}$")
        val TABLE = Regex("^[A-Za-z0-9_]{8}$")
        val ART = Regex("^/i/(chair|frame|tall|back|table)([1-9]|1[0-2])\\.webp$")
        val LOCAL = Regex("(a=candidate:\\S+ \\d+ udp \\d+ )(\\S+\\.local)( )", RegexOption.IGNORE_CASE)
        val NOTHING = JsonObject(emptyMap())
    }
}
