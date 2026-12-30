package net.hoshmand.ramji

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import net.hoshmand.ramji.engine.SoloTable

class Reply(val status: Int, val body: String)

/** هر سکو پیاده‌سازی خود را می‌دهد. در قطعی انترنت خطا می‌اندازد. */
interface Http {
    suspend fun send(method: String, path: String, headers: Map<String, String>, body: String?): Reply
    /** همان، برای صدا که متن نیست. */
    suspend fun bytes(method: String, path: String, headers: Map<String, String>, body: ByteArray?): Bytes = error("no bytes")
}

class Bytes(val status: Int, val body: ByteArray)

/** نشانی میزی که سر آن نشسته‌اید. */
data class Seat(val code: String, val token: String)

/** پیامی که چند ثانیه کنار عکس گوینده دیده می‌شود. */
data class Bubble(val id: Int, val from: Int, val text: String, val quick: Int, val until: Long)

/** آمار یک بازیکن در کارتش. */
data class Facts(
    val level: Int, val title: Int, val points: Int, val games: Int, val wins: Int, val hammers: Int, val chair: Int, val table: Int,
    /** چوکی‌های باز؛ خالی یعنی نشان نمی‌دهد. */
    val chairs: List<Int> = emptyList(),
) {
    companion object {
        /** آماری که از گوشی دیگر آمده، بررسی‌شده (cleanF در near.js). */
        internal fun of(v: JsonObject?): Facts? = v?.let {
            fun n(k: String, from: Int, to: Int) = it[k].whole()?.takeIf { x -> x in from..to } ?: 0
            fun big(k: String) = n(k, 0, 1_000_000_000)
            Facts(n("lv", 1, 6).coerceAtLeast(1), n("ti", 1, 6).coerceAtLeast(1), big("pts"), big("gm"), big("wn"), big("hm"), n("ch", 1, 12).coerceAtLeast(1), n("tb", 1, 12).coerceAtLeast(1))
        }
    }
}

internal fun Facts?.pack(): JsonElement = if (this == null) JsonNull else buildJsonObject {
    put("lv", level); put("ti", title); put("pts", points); put("gm", games); put("wn", wins); put("hm", hammers); put("ch", chair); put("tb", table)
}

/* خواندن امن JSON */
internal fun JsonElement?.obj() = this as? JsonObject
internal fun JsonElement?.arr(): List<JsonElement> = this as? JsonArray ?: emptyList()
internal fun JsonElement?.text() = (this as? JsonPrimitive)?.takeIf { it !is JsonNull }?.content
internal fun JsonElement?.long() = text()?.toDoubleOrNull()?.toLong()
internal fun JsonElement?.int() = long()?.toInt()
internal fun JsonElement?.flag() = text().let { it == "true" || (it?.toDoubleOrNull() ?: 0.0) != 0.0 }
internal fun JsonElement?.ints() = arr().mapNotNull { it.int() }

internal fun parse(body: String) = runCatching { Json.parseToJsonElement(body) }.getOrNull().obj()

/** درخواست‌هایی که پیش از داشتن جا فرستاده می‌شود: ساختن میز و آمدن سر میز. */
object Lobby {
    sealed interface Answer {
        data class Sat(val seat: Seat, val returned: Boolean = false) : Answer
        /** کد خطای سرور، یا net برای قطعی. */
        data class Refused(val why: String) : Answer
    }

    suspend fun create(http: Http, name: String, look: Int, goal: Int, bet: Int = 0) = ask(http, "/g/create", buildJsonObject {
        put("name", name); put("look", look); put("goal", goal); put("bet", bet)
    })

    /** جستجو در میدان سکه. */
    suspend fun arena(http: Http, name: String, look: Int, arena: Int, goal: Int) = ask(http, "/g/arena", buildJsonObject {
        put("name", name); put("look", look); put("a", arena); put("goal", goal)
    })

    /** تماشای میز یک دوست. */
    suspend fun watch(http: Http, name: String, look: Int, friend: String) = ask(http, "/g/watch", buildJsonObject {
        put("name", name); put("look", look); put("id", friend)
    })

    /** میز پر است: حساب‌دار می‌تواند همان میز را تماشا کند. */
    suspend fun watchTable(http: Http, name: String, look: Int, code: String) = ask(http, "/g/watch", buildJsonObject {
        put("name", name); put("look", look); put("c", code)
    })

    suspend fun join(http: Http, name: String, look: Int, code: String) = ask(http, "/g/join", buildJsonObject {
        put("name", name); put("look", look); put("c", code)
    })

    private suspend fun ask(http: Http, path: String, body: JsonObject): Answer = try {
        val r = http.send("POST", path, mapOf("content-type" to "application/json"), body.toString())
        val v = parse(r.body)
        val code = v?.get("c").text()
        val token = v?.get("t").text()
        if (r.status == 200 && code != null && token != null) Answer.Sat(Seat(code, token), v?.get("re").flag())
        else Answer.Refused(v?.get("e").text() ?: "net")
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Answer.Refused("net")
    }

    private val CODE = Regex("^[a-z2-9]{10}$")

    /** کد میز را از لینک دعوت یا خود کد بیرون می‌آورد. */
    fun codeFrom(text: String): String? {
        val t = text.trim().substringBefore('?').substringBefore('#').trimEnd('/').substringAfterLast('/').lowercase()
        return t.takeIf { CODE.matches(it) }
    }
}

/**
 * بازی روی سرور ramji.hoshmand.net، همان میزی که سایت هم سرش می‌نشیند.
 * سرور داور است؛ برنامه فقط حال میز را می‌پرسد و کارهای شما را می‌فرستد.
 */
class Online(
    val seat: Seat,
    private val http: Http,
    private val scope: CoroutineScope,
    store: Store,
    clock: () -> Long,
    gear: VoiceGear? = null,
    /** بازی بدون انترنت: میز در گوشی میزبان است، نه روی سرور. */
    internal val near: NearTable? = null,
) : Play(store, clock) {
    /** گپ صوتی؛ null یعنی این سکو صدا ندارد. */
    val voice = gear?.let { Voice(this, it, http, clock, scope) }
    /** پیوند قطع است و دوباره کوشش می‌شود. */
    var offline by mutableStateOf(false)
        private set
    /** میز برای شما تمام شده: gone، out، kicked، seat و مانند این‌ها. */
    var ended by mutableStateOf<String?>(null)
        private set
    /** خطای آخرین کار، برای نشان دادن کوتاه. */
    var problem by mutableStateOf<String?>(null)
    var sending by mutableStateOf(false)
        private set
    override val busy get() = sending
    var hidden = false
        set(value) {
            field = value
            // گوشی میکروفون اپ پنهان را می‌بندد: دکمه راست بگوید
            if (value) voice?.off()
        }

    /** جای من روی سرور؛ روی صفحه همیشه جای ۰ است. */
    private var me = 0
    private var key = ""
    private var game = 0
    private var lastEvent = 0
    /** نخستین پاسخ آمده است؛ پیام‌های پیش از آن کهنه است. */
    internal var began = false
        private set
    /** گوشی دیگری خبر داد که چیزی عوض شده است. */
    private var poked = false
    private val log = mutableListOf<Past>()
    private var offset = 0L
    private var bestTrip = Long.MAX_VALUE
    private var fails = 0
    private var autoSent = 0
    private val lock = Mutex()
    private val wake = Channel<Unit>(Channel.CONFLATED)

    private fun local(seat: Int) = (seat - me + 3) % 3
    private fun server(shown: Int) = (shown + me) % 3
    private fun <T> turned(list: List<T>): List<T> = if (list.size == 3) List(3) { list[server(it)] } else list
    internal fun shown(seat: Int) = local(seat)
    internal val auth get() = mapOf("authorization" to "Bearer ${seat.token}")

    /** حلقه پرسیدن حال میز؛ تا وقتی صفحه میز باز است کار می‌کند. */
    suspend fun run() = coroutineScope {
        if (near != null) return@coroutineScope
        val talk = voice?.let { launch { it.run() } }
        while (ended == null) {
            var wait = 1000L
            val told = poked
            poked = false
            val before = key
            try {
                lock.withLock {
                    val asked = clock()
                    val r = http.send("GET", "/g/s?c=${seat.code}&k=$key&g=$game&n=${log.size}&m=$lastEvent", auth, null)
                    wait = receive(r, asked) ?: wait
                }
                if (fails > 1) voice?.online()
                fails = 0
                offline = false
                if (key != before && !told) voice?.nudge()
                if (voice?.linked == true) wait = if (wait < 400) wait else 2600
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                fails++
                if (fails > 1) offline = true
                wait = (600L shl fails.coerceAtMost(4)).coerceAtMost(8000)
            }
            if (hidden) wait = wait.coerceAtLeast(5000)
            withTimeoutOrNull(wait) { wake.receive() }
        }
        talk?.cancel()
    }

    /** زود بپرس. */
    internal fun poke() {
        poked = true
        wake.trySend(Unit)
    }

    /** پاسخ سرور؛ برمی‌گرداند چند میلی‌ثانیه دیگر دوباره بپرسیم. */
    private fun receive(r: Reply, asked: Long): Long? {
        val v = parse(r.body)
        if (r.status == 403 || r.status == 404) {
            end(v?.get("e").text() ?: "gone")
            return null
        }
        if (r.status != 200 || v == null) error("status ${r.status}")
        val got = clock()
        val serverNow = v["now"].long() ?: return null
        // ساعت سرور و گوشی: از پاسخی که کم‌ترین تأخیر را داشته
        val trip = got - asked
        if (trip <= bestTrip + bestTrip / 2 || bestTrip == Long.MAX_VALUE) {
            bestTrip = minOf(bestTrip, trip)
            offset = serverNow - (asked + got) / 2
        }
        if (!v["same"].flag() && v["phase"] != null) {
            key = v["k"].text() ?: ""
            apply(v)
        }
        val due = v["d"].long()
        val base = v["w"].long()?.coerceIn(400, 2000) ?: 1000
        return if (due != null && due < base) due.coerceAtLeast(150) else base
    }

    /* بازی بدون انترنت: حال میز از گوشی میزبان می‌آید */
    internal fun take(v: JsonObject) = apply(v)
    internal fun behind(ms: Long) { offset = ms }
    internal val seen get() = Seen(game, log.size, lastEvent)
    /** نام میزبان. */
    internal val boss get() = view.seats.getOrNull(local(0))?.name

    private fun apply(v: JsonObject) {
        me = v["you"].int()?.coerceIn(0, 2) ?: me
        val g = v["g"].int() ?: game
        if (g != game) {
            game = g
            log.clear()
        }
        v["log"].obj()?.let { l ->
            val from = l["n"].int() ?: 0
            while (log.size > from) log.removeAt(log.lastIndex)
            // آنچه سرور از جای n به بعد فرستاده
            if (log.size == from) l["l"].arr().forEach { x -> log.add(past(x.obj())) }
        }
        fun time(e: JsonElement?) = e.long()?.takeIf { it > 0 }?.let { it - offset } ?: 0L
        val seats = v["seats"].arr().map { e ->
            e.obj()?.let {
                Person(
                    it["name"].text().orEmpty(), it["bot"].int() ?: 0, it["look"].int() ?: 0, it["on"].flag(),
                    pic = it["pic"].text().orEmpty(), chair = it["ch"].int() ?: 0, frame = it["fr"].int() ?: 0,
                    uid = it["uid"].text().orEmpty(), paid = it["pd"].flag(), level = it["lv"].int() ?: 0, title = it["ti"].int() ?: 0, mic = it["mic"].flag(),
                )
            }
        }
        val r = v["r"].obj()
        val stage = when (v["phase"].text()) {
            "build" -> Stage.BUILD
            "rest" -> Stage.REST
            else -> Stage.LOBBY
        }
        var cards = emptyList<Int>()
        var counts = listOf(17, 17, 17)
        var mine: List<List<Int>>? = null
        var ready = listOf(-1, -1, -1)
        var result: Outcome? = null
        if (r != null) {
            val owner = r["owner"].int() ?: -1
            val field = r["field"].int()
            cards = r["got"].ints().let { if (owner == me && field != null && v["me"].int() == null) it + field else it }
            counts = turned(List(3) { if (it == owner) 18 else 17 })
            ready = turned(v["ready"].arr().map { it.int() ?: -1 }.let { if (it.size == 3) it else listOf(-1, -1, -1) })
            mine = v["mine"].obj()?.get("h")?.arr()?.map { it.ints() }
            if (stage == Stage.REST) result = outcome(v["res"].obj(), r["four"].obj(), v["pay"].arr())
        }
        val round = v["rid"].int()?.let { g * 100_000 + it } ?: 0
        val next = TableView(
            stage = stage,
            round = if (stage == Stage.LOBBY) 0 else round,
            goal = v["goal"].int() ?: 100,
            seats = turned(if (seats.size == 3) seats else List(3) { null }),
            total = turned(v["tot"].ints()),
            log = log.map { p -> p.copy(points = turned(p.points), won = p.won.map { (w, c) -> local(w) to c }) },
            cards = cards,
            counts = counts,
            mine = mine,
            ready = ready,
            locked = (v["lock"].int() ?: -1) >= 0,
            minusCost = net.hoshmand.ramji.engine.Rules.minusPoints(v["negs"].ints().getOrElse(me) { 0 }),
            buildEnd = time(r?.get("buildEnd")),
            roundAt = time(r?.get("at")),
            showAt = time(v["showAt"]),
            startAt = time(v["startAt"]),
            result = result,
            table = v["tb"].int() ?: 1,
            back = v["bk"].int() ?: 1,
            bet = v["bet"].int() ?: 0,
            paid = v["seats"].arr().getOrNull(me).obj()?.get("pd").flag(),
            watching = v["me"].int() != null,
            dealer = local(r?.get("dealer").int() ?: 0),
            got = r?.get("got").ints(),
            field = r?.get("field").int() ?: -1,
            key = r?.get("key").int() ?: -1,
            owner = r?.get("owner").int()?.takeIf { it >= 0 }?.let(::local) ?: -1,
            spare = v["mine"].obj()?.get("x").ints(),
            lockedBy = v["lock"].int()?.takeIf { it >= 0 }?.let(::local) ?: -1,
            restEnd = time(v["restEnd"]),
            kick = time(v["kick"]),
            next = turned(List(3) { v["next"].arr().getOrNull(it).flag() }),
            gone = turned(List(3) { time(v["gone"].arr().getOrNull(it)) }),
            near = near != null,
            lead = v["lead"].int()?.takeIf { it >= 0 }?.let(::local) ?: -1,
            arena = v["ar"].int() ?: 0,
            open = v["open"].flag(),
            till = time(v["till"]),
            waitingNext = stage == Stage.REST && v["next"].arr().getOrNull(me).flag(),
            watchers = v["sp"].arr().mapNotNull { it.obj() }.map {
                val wish = it["q"].obj()
                Watcher(
                    it["n"].int() ?: 0, it["name"].text().orEmpty(), it["look"].int() ?: 0, it["pic"].text().orEmpty(), it["uid"].text().orEmpty(),
                    it["mic"].flag(), it["on"].flag(), it["to"].int()?.let(::local) ?: -1, wish?.get("x").text().orEmpty(), time(wish?.get("at")), wish?.get("at").long() ?: 0,
                )
            },
            watcher = v["me"].int() ?: 0,
            mix = v["mix"].flag(),
            offer = v["give"].obj()?.let { Offer(local(it["to"].int() ?: 0), time(it["at"]), it["at"].long() ?: 0) },
        )
        val fresh = next.round != view.round
        fun people(t: TableView) = t.seats.count { it != null && it.bot == 0 }
        if (began && !next.watching) (people(next) - people(view)).let { if (it != 0) sounds?.play(if (it > 0) "seat" else "leave") }
        show(next)
        if (fresh && next.stage == Stage.BUILD) restore(parseTrays(store.get("online.trays.${seat.code}.${next.round}")))
        events(v)
        voice?.changed()
    }

    private fun kind(text: String?) = when (text) {
        "show" -> SoloTable.Kind.SHOW
        "hammer" -> SoloTable.Kind.HAMMER
        "minus" -> SoloTable.Kind.MINUS
        "four" -> SoloTable.Kind.FOUR
        else -> null
    }

    private fun past(x: JsonObject?) = Past(
        x?.get("s").ints(), kind(x?.get("k").text()) ?: SoloTable.Kind.SHOW,
        x?.get("h").arr().mapNotNull { it.obj() }.map { (it["w"].int() ?: 0) to it["c"].ints() },
    )

    private fun prize(x: JsonObject) = Prize(
        points = x["n"].int() ?: 0, coins = x["z"].int() ?: 0, place = x["pl"].int() ?: 0, onlyBots = x["one"].flag(),
        account = !x["uid"].text().isNullOrEmpty(), before = x["a"].int() ?: 0, after = x["b"].int() ?: -1,
        win = x["w"].int() ?: 0, hammer = x["h"].int() ?: 0, four = x["f"].int() ?: 0,
        coinPart = x["c"].int() ?: 0, missions = x["q"].int() ?: 0, full = x["full"].flag(),
    )

    private fun outcome(res: JsonObject?, four: JsonObject?, pay: List<JsonElement>): Outcome? {
        if (res == null) return null
        val kind = kind(res["k"].text()) ?: return null
        val rest = res["x"].arr().map { it.ints() }
        val p = res["p"].int() ?: -1
        val hands = res["h"].arr().map { seat -> seat.arr().map { it.ints() } }
        return Outcome(
            kind = kind,
            seat = if (p >= 0) local(p) else -1,
            points = turned(res["s"].ints()),
            winners = res["w"].ints().map(::local),
            over = res["over"].flag(),
            hands = if (hands.size == 3) turned(hands) else emptyList(),
            four = four?.get("c").ints(),
            rest = if (rest.size == 3) turned(rest) else emptyList(),
            prizes = if (pay.size == 3) turned(pay.map { x -> x.obj()?.let(::prize) }) else emptyList(),
        )
    }

    private fun events(v: JsonObject) {
        val old = !began
        began = true
        // برنامه بسته شده بود و میکروفون روشن مانده
        if (old && !view.watching && view.seats[0]?.mic == true && voice?.on != true) scope.launch { talk(false) }
        for (e in v["ev"].arr().mapNotNull { it.obj() }) {
            val id = e["i"].int() ?: continue
            if (id <= lastEvent) continue
            lastEvent = id
            val from = e["f"].int() ?: continue
            val seat = if (from > 2) from else local(from)
            val watcher = view.watchers.find { it.number == from }
            val person = if (from > 2) null else view.seats[seat]
            val name = watcher?.name ?: person?.name.orEmpty()
            if (e["k"].text() == "s") {
                if (!old) voice?.signal(seat, e["x"].text().orEmpty())
                continue
            }
            if ((person == null || person.bot == 0) && name.isNotEmpty() && mutes?.has(watcher?.uid ?: person?.uid.orEmpty(), name) == true) continue
            when (e["k"].text()) {
                "m" -> hear(Said(id, seat, name, e["x"].text().orEmpty(), e["q"].int() ?: -1, if (view.watching) from == view.watcher else seat == 0), old)
                "e" -> if (!old) fly(e["x"].text().orEmpty(), seat, e["to"].int()?.takeIf { it in 0..2 }?.let(::local) ?: -1, e["d"].long() ?: 0)
            }
        }
        lastEvent = maxOf(lastEvent, v["evn"].int() ?: 0)
    }

    private fun end(why: String) {
        ended = why
        wake.trySend(Unit)
    }

    override fun tick() {
        now = clock()
        moveFaces()
        // مهلت تمام شد: آنچه درست چیده‌اید فرستاده می‌شود (یک بار در هر دور)
        if (building && view.buildEnd > 0 && now >= view.buildEnd && autoSent != view.round) {
            autoSent = view.round
            val hands = goodHands()
            late = hands.size
            send(hands)
        }
    }

    override fun save() {
        if (view.round != 0) store.put("online.trays.${seat.code}.${view.round}", traysText())
    }

    /** یک کار سر میز. پاسخ: خالی یعنی شد؛ slow، net یا خطای سرور. */
    private suspend fun ask(kind: String, data: JsonObject, tries: Int = 2): String {
        near?.let { table -> return table.act(kind, data).takeIf { it != "old" && it != "done" }.orEmpty() }
        val body = buildJsonObject {
            put("c", seat.code); put("k", kind); put("d", data)
            put("u", buildJsonObject { put("g", game); put("n", log.size); put("m", lastEvent) })
        }.toString()
        for (attempt in 1..tries) {
            try {
                return lock.withLock {
                    val asked = clock()
                    val r = http.send("POST", "/g/act", auth + ("content-type" to "application/json"), body)
                    if (r.status == 429) return@withLock "slow"
                    receive(r, asked)
                    key = ""
                    // old و done یعنی کار پیش‌تر رسیده است
                    if (kind != "sig" && parse(r.body)?.get("e").text() == null) voice?.nudge()
                    parse(r.body)?.get("e").text()?.takeIf { it != "old" && it != "done" }.orEmpty()
                }.also { wake.trySend(Unit) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (attempt < tries) delay(700L * attempt)
            }
        }
        wake.trySend(Unit)
        return "net"
    }

    private fun act(kind: String, data: JsonObject, tries: Int = 3, done: () -> Unit = {}) {
        scope.launch {
            ask(kind, data, tries).let { if (it.isNotEmpty()) problem = it }
            done()
        }
    }

    private fun round() = view.round % 100_000

    override fun send(hands: List<List<Int>>) = once("ready", buildJsonObject {
        put("rid", round())
        put("h", JsonArray(hands.map { h -> JsonArray(h.map { JsonPrimitive(it) }) }))
    })

    override fun minus() = once("minus", buildJsonObject { put("rid", round()) })
    override fun next() = once("next", buildJsonObject { put("rid", round()) })

    /** کار دور: تا پاسخ نیاید دوباره فرستاده نمی‌شود. */
    private fun once(kind: String, data: JsonObject) {
        if (sending) return
        sending = true
        act(kind, data) { sending = false }
    }

    /** میز سکه‌دار: شرط را می‌پذیرم. */
    suspend fun acceptBet(): Boolean = ask("bet", buildJsonObject {}).let { e ->
        if (e.isNotEmpty()) problem = e
        e.isEmpty()
    }
    fun addComputer(shown: Int) = act("bot", buildJsonObject { put("i", server(shown)) })
    fun removeSeat(shown: Int) = act("unbot", buildJsonObject { put("i", server(shown)) })
    /** کسی که قطع شده: کامپیوتر به جایش بازی می‌کند تا برگردد. */
    suspend fun substitute(shown: Int) = ask("sub", buildJsonObject { put("i", server(shown)) })
    override suspend fun throwFace(face: String, to: Int) = ask("emo", buildJsonObject { put("x", face); put("to", if (to < 0) -1 else server(to)) }, 1)
    suspend fun write(text: String, quick: Int = -1) = ask("msg", buildJsonObject { put("x", text); if (quick >= 0) put("q", quick) })

    /* کارهای لیدر و خواست‌های تماشاچی */
    suspend fun mixTalk(on: Boolean) = ask("set", buildJsonObject { put("mix", if (on) 1 else 0) })
    suspend fun openWatching(on: Boolean) = ask("set", buildJsonObject { put("open", if (on) 1 else 0) })
    suspend fun seatWatcher(number: Int, on: Boolean) = ask("seat", buildJsonObject { put("n", number); if (!on) put("off", 1) })
    suspend fun letTalk(number: Int, on: Boolean) = ask("smic", buildJsonObject { put("n", number); put("on", if (on) 1 else 0) })
    suspend fun sendOut(number: Int) = ask("kick", buildJsonObject { put("n", number) })
    suspend fun wish(what: String) = ask("req", buildJsonObject { put("x", what) })
    suspend fun answer(number: Int, yes: Boolean) = ask("ans", buildJsonObject { put("n", number); put("y", if (yes) 1 else 0) })
    suspend fun offerLead(shown: Int) = ask("give", buildJsonObject { put("i", server(shown)) })
    suspend fun takeLead(yes: Boolean) = ask("take", buildJsonObject { put("y", if (yes) 1 else 0) })
    internal suspend fun talk(on: Boolean) = ask("mic", buildJsonObject { put("on", if (on) 1 else 0) }, 3)
    /** پیام اتصال مستقیم به گوشی دیگر. */
    internal suspend fun signal(shown: Int, text: String, reply: Boolean, tries: Int) = ask("sig", buildJsonObject { put("to", server(shown)); put("x", text); put("d", if (reply) 1 else 0) }, tries)
    /** جای کسی روی سرور، برای کارهای حساب. */
    fun place(shown: Int) = server(shown)

    /** آمار بازیکن؛ null یعنی آمار ندارد (مهمان). در قطعی خطا می‌اندازد. */
    suspend fun facts(shown: Int): Facts? {
        if (near != null) return near.facts(server(shown))
        val r = http.send("POST", "/g/card", auth + ("content-type" to "application/json"), buildJsonObject { put("c", seat.code); put("i", server(shown)) }.toString())
        if (r.status == 404) return null
        val v = parse(r.body)
        check(r.status == 200 && v != null) { "status ${r.status}" }
        fun n(k: String) = v[k].int() ?: 0
        return Facts(n("lv").coerceIn(1, 6), n("ti").coerceAtLeast(1), n("pts"), n("gm"), n("wn"), n("hm"), n("ch").coerceAtLeast(1), n("tb").coerceAtLeast(1), v["chs"].ints())
    }

    /** رفتن از میز؛ جای شما را کامپیوتر می‌گیرد. */
    fun leave() { if (near != null) near.leave() else act("leave", buildJsonObject {}, 2) { end("left") } }
}
