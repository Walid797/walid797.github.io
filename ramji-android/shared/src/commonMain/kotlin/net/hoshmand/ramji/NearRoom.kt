package net.hoshmand.ramji

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import net.hoshmand.ramji.engine.Deal
import net.hoshmand.ramji.engine.Rules

/*
 * میز سه‌نفره‌ای که گوشی میزبان می‌گرداند، بی سرور. انتقال دقیق بخش «میز» از engine.js است، پس گوشی‌های سایت و اپ
 * سر یک میز می‌نشینند. هر تغییر جریان بازی باید در هر دو جا بیاید؛ RoomParityTest برابری آن‌ها را می‌سنجد.
 * سکه، تماشاچی و دادن لیدری در بازی بی‌انترنت نیست.
 */

/** نویسه‌های کنترلی و جهت‌دهنده بیرون می‌شود (clean در engine.js). */
private val JUNK = Regex("[\\u0000-\\u001f\\u007f<>&\"'`\\\\\\u200e\\u200f\\u202a-\\u202e\\u2066-\\u2069]")
private val GAPS = Regex("[\\s\\u00a0\\ufeff\\u2028\\u2029\\u1680\\u2000-\\u200a\\u202f\\u205f\\u3000]+")
internal fun clean(text: String) = text.replace(JUNK, "").replace(GAPS, " ").trim()

/** نخستین [n] نویسه کامل؛ شکلک از میان نمی‌شکند. */
internal fun String.points(n: Int): String {
    var at = 0
    repeat(n) { if (at < length) at += if (this[at].isHighSurrogate() && at + 1 < length && this[at + 1].isLowSurrogate()) 2 else 1 }
    return substring(0, at)
}
internal fun cleanName(text: String) = clean(text).points(14).trim()

internal const val LOOKS = 12

internal fun ints(list: List<Int>) = JsonArray(list.map { JsonPrimitive(it) })
private fun hands(list: List<List<Int>>) = JsonArray(list.map(::ints))
private fun times(list: LongArray) = JsonArray(list.map { JsonPrimitive(it) })
private fun JsonElement?.longs() = arr().map { it.long() ?: 0 }.toLongArray().let { if (it.size == 3) it else LongArray(3) }
private fun JsonElement?.three() = ints().toIntArray().let { if (it.size == 3) it else IntArray(3) }

/** کسی که سر میز می‌نشیند، با نام و طرح‌هایش. */
internal data class Sitter(
    val name: String = "", val look: Int = 0, val pic: String = "", val level: Int = 0, val frame: Int = 0,
    val chair: Int = 0, val table: Int = 0, val back: Int = 0, val title: Int = 0, val bot: Int = 0,
) {
    fun pack() = buildJsonObject {
        put("name", name); put("look", look); put("pic", pic); put("lv", level); put("fr", frame); put("ch", chair); put("tb", table); put("bk", back); put("ti", title)
        if (bot > 0) put("bot", bot)
    }

    companion object {
        private val PIC = Regex("^data:image/jpeg;base64,[A-Za-z0-9+/=]{20,24000}$")
        /** آنچه از گوشی دیگر آمده؛ هر چیز نادرست صفر می‌شود (cleanS). */
        fun of(v: JsonObject, bots: Boolean = false): Sitter {
            fun n(k: String, from: Int, to: Int) = v[k].whole()?.takeIf { it in from..to } ?: 0
            return Sitter(
                cleanName(v["name"].text().orEmpty()), n("look", 0, LOOKS - 1), v["pic"].text()?.takeIf(PIC::matches).orEmpty(), n("lv", 1, 6), n("fr", 1, 12),
                n("ch", 1, 12), n("tb", 1, 12), n("bk", 1, 12), n("ti", 1, 6), if (bots) n("bot", 1, 3) else 0,
            )
        }
    }
}

/** عدد درست JSON، نه متن. */
internal fun JsonElement?.whole(): Int? = (this as? JsonPrimitive)?.takeIf { !it.isString }?.content?.let { it.toIntOrNull() ?: it.toDoubleOrNull()?.takeIf { d -> d == d.toLong().toDouble() && d in -2e9..2e9 }?.toInt() }

internal class NearRoom(private val random: (Int) -> Int, val id: String) {
    var game = 1; private set
    var round = 0; private set
    var phase = "lobby"; private set
    val seats = arrayOfNulls<Sitter>(3)
    private var total = IntArray(3)
    private var negatives = IntArray(3)
    private var dealer = random(3)
    private val goal = 100
    private var log = mutableListOf<JsonObject>()
    private var events = mutableListOf<JsonObject>()
    var lastEvent = 0; private set
    private var startAt = 0L
    private var deal: Deal? = null
    private class Laid(val hands: List<List<Int>>, val rest: List<Int>)
    private val ready = arrayOfNulls<Laid>(3)
    private var lock = -1
    private var next = IntArray(3)
    private var result: JsonObject? = null
    private var roundAt = 0L
    private var buildEnd = 0L
    private var showAt = 0L
    private var restEnd = 0L
    private var bots = LongArray(3)
    private var gone = LongArray(3)
    private var firstAt = 0L
    /** شناسه گوشی و آمار هر نفر. */
    val ids = arrayOf("", "", "")
    val facts = arrayOfNulls<Facts>(3)
    val logged get() = log.size

    private val full get() = seats.all { it != null }
    private fun person(i: Int) = seats[i].let { it != null && it.bot == 0 }
    private fun computer(i: Int) = seats[i].let { it != null && it.bot > 0 }
    private val humans get() = (0..2).count(::person)
    private val over get() = result?.get("over").flag()

    fun sit(i: Int, who: Sitter) { seats[i] = who }

    /** همه آمدند: ۲٫۲ ثانیه بعد آغاز می‌شود. */
    fun seated(now: Long) { if (phase == "lobby") startAt = if (full) now + 2200 else 0 }

    /** جای کسی خالی و پاک می‌شود تا دیگری بنشیند. */
    fun clear(i: Int) { seats[i] = null; gone[i] = 0; bots[i] = 0 }

    private fun addBot(j: Int, now: Long) {
        val n = freeBot()
        val free = (0 until LOOKS).filter { l -> seats.none { it?.look == l } }
        sit(j, Sitter(look = free[random(free.size)], bot = n))
        seated(now)
    }
    private fun freeBot() = (1..3).first { n -> seats.none { it?.bot == n } }

    private fun shuffled(): List<Int> {
        val a = IntArray(52) { it }
        for (i in 51 downTo 1) { val j = random(i + 1); val x = a[i]; a[i] = a[j]; a[j] = x }
        return a.toList()
    }

    private fun begin(now: Long) {
        round++
        val d = Rules.deal(dealer, shuffled())
        deal = d
        ready.fill(null)
        lock = -1
        next = IntArray(3)
        result = null
        startAt = 0; firstAt = 0; roundAt = now
        bots = LongArray(3)
        if (d.four >= 0) {
            showAt = now
            return settle("four", List(3) { if (it == d.four) 15 else 0 }, now + DEAL + 8500, d.four)
        }
        phase = "build"
        buildEnd = now + DEAL + BUILD
        for (i in 0..2) if (computer(i)) bots[i] = now + DEAL + 14000 + random(15000)
    }

    private fun settle(kind: String, points: List<Int>, seen: Long, who: Int, cost: Int = 0, open: List<Laid>? = null, winners: List<Int> = emptyList()) {
        for (i in 0..2) total[i] += points[i]
        log += buildJsonObject {
            put("k", kind); put("s", ints(points))
            put("h", buildJsonArray {
                if (open != null) winners.forEachIndexed { n, w -> add(buildJsonObject { put("w", w); put("c", ints(open[w].hands.getOrElse(n) { emptyList() })) }) }
            })
        }
        result = buildJsonObject {
            put("k", kind); put("p", who); put("s", ints(points)); put("over", total.max() >= goal)
            if (kind == "minus") put("m", cost)
            if (open != null) { put("h", JsonArray(open.map { hands(it.hands) })); put("x", JsonArray(open.map { ints(it.rest) })); put("w", ints(winners)) }
        }
        phase = "rest"
        restEnd = seen + REST
        for (i in 0..2) if (computer(i)) bots[i] = seen + 1200 + random(3500)
    }

    private fun show(now: Long) {
        val all = ready.map { it!! }
        val z = Rules.score(all.map { it.hands }, deal!!.dealer)
        showAt = now
        dealer = z.lead
        settle(
            if (z.hammer >= 0) "hammer" else "show", z.points, now + 2500 + 5 * 2900 + all.sumOf { it.hands.size } * 1100 + if (z.hammer >= 0) 4500 else 0,
            z.hammer, open = all, winners = z.winners,
        )
    }

    private fun lay(i: Int, h: List<List<Int>>, now: Long) {
        val used = h.flatten()
        ready[i] = Laid(h.map(Rules::tidy), deal!!.all[i].filter { it !in used })
        if (lock < 0) lock = i
        // وقتی همه آدم‌ها آماده شدند، کامپیوتر معطل نمی‌کند
        if ((0..2).all { computer(it) || ready[it] != null }) {
            var d = 1100L
            for (k in 0..2) if (computer(k) && ready[k] == null) { bots[k] = minOf(bots[k], now + d); d += 1100 }
        }
        if (ready.all { it != null }) show(now)
    }

    private fun goNext(now: Long) {
        if (next.any { it == 0 }) return
        if (over) {
            game++
            total = IntArray(3)
            negatives = IntArray(3)
            log = mutableListOf()
        }
        begin(now)
    }

    private fun say(now: Long, fields: Map<String, JsonElement>) {
        events += JsonObject(mapOf("i" to JsonPrimitive(++lastEvent), "at" to JsonPrimitive(now)) + fields)
        while (events.size > 40) events.removeAt(0)
    }

    private fun kickAt() = if (phase == "rest" && humans > 1 && firstAt > 0 && (0..2).any { person(it) && next[it] == 0 }) maxOf(restEnd, firstAt) + LAST else 0

    /** جای کسی که رفت: کامپیوتر می‌نشیند. تا یک دقیقه کارت‌هایش دست‌نخورده است، مگر همه آدم‌های دیگر آماده باشند. */
    private fun vacate(i: Int, now: Long) {
        seats[i] = Sitter(look = seats[i]!!.look, bot = freeBot())
        gone[i] = 0
        bots[i] = now + if (phase != "build") 1500 else if (humans > 0 && (0..2).all { computer(it) || ready[it] != null }) 4000 else 60000
    }

    /** چه کسی قطع است؛ پس از ۲ دقیقه کامپیوتر جایش را می‌گیرد. true یعنی چیزی عوض شد. */
    fun watch(on: List<Boolean>, now: Long): Boolean {
        if (phase == "lobby") return false
        var changed = false
        for (i in 0..2) {
            val away = person(i) && !on[i]
            if (away && gone[i] == 0L) { gone[i] = now; changed = true }
            else if (!away && gone[i] != 0L) { gone[i] = 0; changed = true }
            else if (away && now >= gone[i] + KICK) { vacate(i, now); changed = true }
        }
        return changed
    }

    /** گوشی میزبان خاموش بود: مهلت‌ها دوباره آغاز می‌شود. */
    fun wake(now: Long) {
        gone = LongArray(3)
        if (phase == "rest") {
            restEnd = maxOf(restEnd, now)
            if (firstAt > 0) firstAt = now
        }
    }

    /** ساعت میز به همین اندازه ایستاده بود. */
    fun shift(d: Long) {
        fun moved(x: Long) = if (x > 0) x + d else x
        startAt = moved(startAt); roundAt = moved(roundAt); buildEnd = moved(buildEnd); showAt = moved(showAt); restEnd = moved(restEnd)
        bots = LongArray(3) { moved(bots[it]) }
        gone = LongArray(3) { moved(gone[it]) }
    }

    /** «همه آماده» در بازی بی‌انترنت مهلت بیرون شدن ندارد. */
    fun patient() { firstAt = 0 }

    /** کاری که فقط با گذشت زمان می‌شود. */
    fun advance(now: Long): Boolean {
        var changed = false
        repeat(12) {
            if (phase == "lobby") {
                if (startAt == 0L || now < startAt || !full) return changed
                begin(now)
                changed = true
                return@repeat
            }
            if (phase == "build") {
                val b = (0..2).firstOrNull { computer(it) && ready[it] == null && now >= bots[it] }
                val i = b ?: if (now >= buildEnd + GRACE) (0..2).first { ready[it] == null } else return changed
                lay(i, Rules.arrange(deal!!.all[i]), now)
                changed = true
                return@repeat
            }
            val b = (0..2).firstOrNull { next[it] == 0 && if (computer(it)) now >= bots[it] else humans < 2 && now >= restEnd }
            if (b != null) {
                next[b] = 1
                changed = true
                goNext(now)
                return@repeat
            }
            val k = kickAt()
            if (k == 0L || now < k) return changed
            for (i in 0..2) if (person(i) && next[i] == 0) vacate(i, now)
            changed = true
        }
        return changed
    }

    /** نزدیک‌ترین زمانی که باید [advance] صدا زده شود؛ صفر یعنی هیچ. */
    fun due(): Long {
        if (phase == "lobby") return startAt
        val list = if (phase == "build") listOf(buildEnd + GRACE) + (0..2).filter { computer(it) && ready[it] == null }.map { bots[it] }
        else (listOf(if (humans < 2) restEnd else kickAt()) + (0..2).filter { computer(it) && next[it] == 0 }.map { bots[it] }).filter { it > 0 }
        return list.minOrNull() ?: 0
    }

    /** کار یک نفر؛ پاسخ خالی یعنی شد. */
    fun act(i: Int, kind: String, d: JsonObject, now: Long): String {
        if (!person(i)) return "seat"
        val j = d["i"].whole() ?: 0
        when (kind) {
            "bot" -> {
                if (phase != "lobby" || j !in 0..2 || seats[j] != null) return "no"
                addBot(j, now)
            }
            "unbot" -> {
                if (phase != "lobby" || j == i || !computer(j)) return "no"
                seats[j] = null
                seated(now)
            }
            "leave" -> if (phase == "lobby") { seats[i] = null; seated(now) } else vacate(i, now)
            "emo" -> {
                val face = d["x"].text()?.takeIf { it in FACES } ?: return "bad"
                val to = d["to"].whole() ?: 0
                if (to == i || to !in -1..2) return "bad"
                fun face(x: String, from: Int, at: Int, late: Int) = say(now, buildMap {
                    put("k", JsonPrimitive("e")); put("f", JsonPrimitive(from)); put("to", JsonPrimitive(at)); put("x", JsonPrimitive(x)); if (late > 0) put("d", JsonPrimitive(late))
                })
                face(face, i, to, 0)
                val answers = (0..2).filter { computer(it) && it != i && (to < 0 || to == it) }
                if (answers.isNotEmpty()) { val from = answers[random(answers.size)]; face(FACES[random(FACES.size)], from, i, 2600) }
            }
            "msg" -> {
                val x = clean(d["x"].text().orEmpty()).points(120)
                if (x.isEmpty()) return "bad"
                val q = d["q"].whole()?.takeIf { it in 0 until FAST }
                say(now, buildMap { put("k", JsonPrimitive("m")); put("f", JsonPrimitive(i)); put("x", JsonPrimitive(x)); put("w", JsonPrimitive(0)); if (q != null) put("q", JsonPrimitive(q)) })
            }
            "next" -> {
                if (phase != "rest" || d["rid"].whole() != round) return "old"
                next[i] = 1
                if (firstAt == 0L) firstAt = now
                goNext(now)
            }
            "minus" -> {
                if (phase != "build" || d["rid"].whole() != round) return "old"
                if (lock >= 0) return "locked"
                if (now > buildEnd) return "late"
                val m = Rules.minusPoints(negatives[i]++)
                showAt = now
                settle("minus", List(3) { if (it == i) -m else 0 }, now + 2000, i, m)
            }
            "ready" -> {
                if (phase != "build" || d["rid"].whole() != round) return "old"
                if (ready[i] != null) return "done"
                val all = deal!!.all[i]
                val h = (d["h"] as? JsonArray)?.map { hand -> (hand as? JsonArray)?.map { it.whole() ?: -1 } ?: return "bad" } ?: return "bad"
                if (h.size > 5 || h.any { it.size != 3 || it.any { c -> c !in all } }) return "bad"
                if (h.flatten().let { it.toSet().size != it.size } || h.any { Rules.power(it) == 0.0 }) return "bad"
                if (h.size < 3 && now < buildEnd - 3000) return "few"
                lay(i, h.sortedByDescending(Rules::power), now)
            }
            else -> return "bad"
        }
        return ""
    }

    /** آنچه یک بازیکن اجازه دارد ببیند. کارت دیگران فقط بعد از آماده شدن هر سه نفر می‌آید. */
    fun view(i: Int, now: Long, seen: Seen, on: List<Boolean>, key: String? = null): JsonObject = buildJsonObject {
        if (key != null) put("k", key)
        val from = if (seen.game == game) minOf(seen.log, log.size) else 0
        val lead = (0..2).firstOrNull(::person) ?: -1
        put("now", now); put("you", i); put("g", game); put("rid", round); put("phase", phase); put("startAt", startAt)
        put("seats", JsonArray(seats.mapIndexed { n, s ->
            if (s == null) JsonNull else JsonObject(s.pack() + mapOf("bot" to JsonPrimitive(s.bot), "uid" to JsonPrimitive(""), "mic" to JsonPrimitive(0), "on" to JsonPrimitive(if (s.bot > 0 || on[n]) 1 else 0), "pd" to JsonPrimitive(0)))
        }))
        put("tot", ints(total.toList())); put("negs", ints(negatives.toList()))
        put("log", buildJsonObject { put("n", from); put("l", JsonArray(log.drop(from))) })
        put("ev", JsonArray(events.filter { it["i"].int()!! > seen.event })); put("evn", lastEvent)
        put("lead", lead); put("goal", goal); put("bet", 0); put("ar", 0); put("till", 0)
        val boss = seats.getOrNull(lead)
        put("tb", boss?.table?.takeIf { it > 0 } ?: 1); put("bk", boss?.back?.takeIf { it > 0 } ?: 1)
        put("open", 0); put("mix", 0); put("sp", JsonArray(emptyList()))
        val d = deal ?: return@buildJsonObject
        if (phase == "lobby") return@buildJsonObject
        put("r", buildJsonObject {
            put("dealer", d.dealer); put("field", d.field); put("owner", d.owner); put("key", d.key); put("got", ints(d.got[i])); put("at", roundAt); put("buildEnd", buildEnd)
            put("four", if (d.four >= 0) buildJsonObject { put("p", d.four); put("c", ints(Rules.fours(d.all[d.four]))) } else JsonNull)
        })
        put("ready", ints(ready.map { it?.hands?.size ?: -1 })); put("lock", lock); put("next", ints(next.toList())); put("res", result ?: JsonNull)
        put("showAt", showAt); put("restEnd", restEnd); put("kick", kickAt()); put("gone", times(LongArray(3) { if (gone[it] > 0) gone[it] + KICK else 0 }))
        ready[i]?.let { put("mine", pack(it)) }
    }

    private fun pack(x: Laid) = buildJsonObject { put("h", hands(x.hands)); put("x", ints(x.rest)) }

    fun save(): JsonObject = buildJsonObject {
        put("id", id); put("g", game); put("rid", round); put("phase", phase)
        put("seats", JsonArray(seats.map { it?.pack() ?: JsonNull }))
        put("tot", ints(total.toList())); put("negs", ints(negatives.toList())); put("dealer", dealer)
        put("log", JsonArray(log)); put("ev", JsonArray(events)); put("evn", lastEvent); put("startAt", startAt)
        deal?.let { d -> put("D", buildJsonObject { put("dealer", d.dealer); put("field", d.field); put("got", hands(d.got)) }) }
        put("ready", JsonArray(ready.map { it?.let(::pack) ?: JsonNull })); put("lock", lock); put("next", ints(next.toList()))
        result?.let { put("res", it) }
        put("roundAt", roundAt); put("buildEnd", buildEnd); put("showAt", showAt); put("restEnd", restEnd); put("firstAt", firstAt); put("bot", times(bots)); put("gone", times(gone))
        put("ids", JsonArray(ids.map { JsonPrimitive(it) })); put("facts", JsonArray(facts.map { it.pack() }))
    }

    companion object {
        const val BUILD = 300_000L
        const val REST = 120_000L
        const val DEAL = 15_000L
        const val GRACE = 10_000L
        const val KICK = 120_000L
        const val LAST = 60_000L
        /** شمار جمله‌های آماده. */
        const val FAST = 14

        /** null یعنی چیزی که نگه داشته شده درست نیست. */
        fun restore(v: JsonObject, random: (Int) -> Int): NearRoom? = runCatching {
            NearRoom(random, v["id"].text()!!).apply {
                game = v["g"].int()!!; round = v["rid"].int()!!; phase = v["phase"].text()!!
                v["seats"].arr().forEachIndexed { i, s -> seats[i] = s.obj()?.let { Sitter.of(it, bots = true) } }
                total = v["tot"].three(); negatives = v["negs"].three(); dealer = v["dealer"].int()!!
                log = v["log"].arr().mapNotNull { it.obj() }.toMutableList(); events = v["ev"].arr().mapNotNull { it.obj() }.toMutableList()
                lastEvent = v["evn"].int()!!; startAt = v["startAt"].long()!!
                deal = v["D"].obj()?.let { d ->
                    val got = d["got"].arr().map { it.ints() }
                    val from = d["dealer"].int()!!
                    // همان دسته کارت، به همان ترتیبی که پخش شده بود
                    Rules.deal(from, listOf(d["field"].int()!!) + (0 until 51).map { got[(from + 1 + it) % 3][it / 3] })
                }
                v["ready"].arr().forEachIndexed { i, x -> ready[i] = x.obj()?.let { Laid(it["h"].arr().map { h -> h.ints() }, it["x"].ints()) } }
                lock = v["lock"].int()!!; next = v["next"].three(); result = v["res"].obj()
                roundAt = v["roundAt"].long()!!; buildEnd = v["buildEnd"].long()!!; showAt = v["showAt"].long()!!; restEnd = v["restEnd"].long()!!
                firstAt = v["firstAt"].long()!!; bots = v["bot"].longs(); gone = v["gone"].longs()
                v["ids"].arr().forEachIndexed { i, x -> ids[i] = x.text().orEmpty() }
                v["facts"].arr().forEachIndexed { i, x -> facts[i] = Facts.of(x.obj()) }
                check(phase == "lobby" || deal != null && full)
            }
        }.getOrNull()
    }
}

/** تا کجا را گوشی دیگر دیده است: بازی، دورها و پیام‌ها. */
internal data class Seen(val game: Int = 0, val log: Int = 0, val event: Int = 0)
