package net.hoshmand.ramji

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.Color
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import net.hoshmand.ramji.engine.Rules
import net.hoshmand.ramji.engine.SoloTable
import net.hoshmand.ramji.engine.SoloTable.Kind

/* میز، چنان که app.js آن را می‌گرداند: play، finish، mix و دیگران، با همان جاها و همان مدت‌ها.
   در سایت هر حرکت به CSS سپرده می‌شود؛ اینجا هر حرکت یک تکه با آغاز و مدت است و جای کارت همیشه از ساعت حساب می‌شود.
   پس گوشی کند یا دیررسیده هم درست همان چیزی را می‌بیند که دیگران در همان لحظه می‌بینند. */

const val CX = 206f
const val CY = 378f
val SPOT = listOf(206f to 556f, 294f to 250f, 118f to 250f)
/** جای عکس هر نفر، برای پرواز شکلک و امتیاز. */
val HEAD = listOf(206f to 702f, 322f to 64f, 90f to 64f)
const val LEAD = 900L
const val LAST = 60_000L
private val EASE = CubicBezierEasing(.22f, .8f, .3f, 1f)

class Pose(var x: Float = CX, var y: Float = CY, var a: Float = 0f, var k: Float = 1f)

/** یک کارت روی میز و راهی که می‌رود. */
class Sprite(val id: Int) {
    private class Step(val start: Long, val ms: Long, val from: Pose, val to: Pose, val hop: Boolean)

    private val steps = ArrayList<Step>()
    private val rest = Pose()
    var z = 10
    var up = false
        private set
    private var was = false
    private var turnAt = Long.MIN_VALUE
    private var turning = false
    /** از کی برنده (درخشان) است؛ ۰ یعنی نه. */
    var win = 0L
    var dim = false

    /** آخرین جایی که به آن فرستاده شده. */
    val end: Pose get() = steps.lastOrNull()?.to ?: rest

    fun at(t: Long, out: Pose) {
        val i = steps.indexOfLast { it.start <= t }
        if (i < 0) {
            val p = steps.firstOrNull()?.from ?: rest
            out.x = p.x; out.y = p.y; out.a = p.a; out.k = p.k
            return
        }
        val s = steps[i]
        val u = if (s.ms <= 0) 1f else ((t - s.start).toFloat() / s.ms).coerceIn(0f, 1f)
        val v = EASE.transform(u)
        out.x = s.from.x + (s.to.x - s.from.x) * v
        out.y = s.from.y + (s.to.y - s.from.y) * v
        out.a = s.from.a + (s.to.a - s.from.a) * v
        out.k = s.from.k + (s.to.k - s.from.k) * v
        // در راه کمی بلند می‌شود
        if (s.hop && u < 1f) out.k *= 1 + .17f * sin(PI.toFloat() * u.pow(.66f))
    }

    fun go(start: Long, now: Long, ms: Long, x: Float, y: Float, a: Float, k: Float) {
        val from = Pose()
        at(start, from)
        val before = end
        val hop = ms > 300 && hypot(x - before.x, y - before.y) > 70
        steps.removeAll { it.start >= start }
        // آنچه دیگر دیده نمی‌شود
        val seen = steps.indexOfLast { it.start <= now }
        if (seen > 0) steps.subList(0, seen).clear()
        steps += Step(start, ms, from, Pose(x, y, a, k), hop)
    }

    fun turn(to: Boolean, start: Long, slow: Boolean) {
        if (to == up) return
        was = up
        up = to
        turnAt = start
        turning = slow
    }

    /** روی کارت دیده می‌شود، و پهنای آن هنگام چرخیدن. */
    fun faceUp(t: Long) = if (t < turnAt + (if (turning) TURN / 2 else 0)) was else up
    fun squash(t: Long): Float {
        if (!turning || t <= turnAt || t >= turnAt + TURN) return 1f
        val u = (t - turnAt).toFloat() / TURN
        return (abs(u - .5f) * 2).coerceAtLeast(.03f)
    }

    companion object { const val TURN = 300L }
}

enum class Mark { NONE, OK, LEAD }
enum class Mood { JOY, SAD, ACT }
class Feel(val mood: Mood, val at: Long)

/** یک جرقه رنگی. */
class Spark(val at: Long, val ms: Long, val x: Float, val y: Float, val u: Float, val v: Float, val drop: Float, val turn: Float, val bar: Boolean, val color: Color)
class Slam(val text: String, val at: Long, val ms: Long, val top: Float)
class Points(val text: String, val seat: Int, val at: Long, val gone: Long)
class Tally(val seat: Int, val y: Float, val from: Int, val to: Int, val at: Long) {
    val step = minOf(130L, 650L / maxOf(1, to - from))
    val full = at + 420 + step * (to - from)
    val leave = full + 1150
    val end = leave + 520
    fun value(t: Long) = (from + ((t - at - 420).coerceAtLeast(-1) / step).toInt() + if (t >= at + 420) 1 else 0).coerceIn(from, to)
}
/** پایان از خود بازی خوانده می‌شود؛ اگر اپ مدتی پنهان بوده و مهلت پیش رفته باشد، ساعت هم با آن می‌رود. */
class Alarm(val all: Long, private val until: () -> Long) { val end get() = until() }
enum class MinusButton { HIDDEN, OPEN, SURE, SHUT }

class Board(val play: Play) {
    /** زبان برنامه؛ AppState می‌گذارد. */
    var fa by mutableStateOf(false)
    /** کارت‌های دست هنگام چیدن بزرگ و در سه ردیف؛ AppState می‌گذارد. */
    var big by mutableStateOf(false)
    val words: Words by derivedStateOf {
        val v = play.view
        Words(fa, v.watching, List(3) { nameAt(v, it, fa) })
    }

    val cards = List(52, ::Sprite)
    /** ساعت نقاشی؛ تنها هنگام حرکت جلو می‌رود. */
    var frame by mutableLongStateOf(play.time())
    /** ترتیب روی هم بودن کارت‌ها عوض شده. */
    var order by mutableIntStateOf(0)
        private set
    var busyUntil by mutableLongStateOf(0L)
        private set

    val tags = List(3) { mutableStateOf("") }
    val marks = List(3) { mutableStateOf(Mark.NONE) }
    val feels = List(3) { mutableStateOf<Feel?>(null) }
    var title by mutableStateOf("")
        private set
    var text by mutableStateOf("")
        private set
    /** راهنمای زیر خانه‌ها هنگام چیدن. */
    var tip by mutableStateOf<String?>(null)
        private set
    var go by mutableStateOf("")
        private set
    var goOn by mutableStateOf(false)
        private set
    var minus by mutableStateOf(MinusButton.HIDDEN)
        private set
    var arranging by mutableStateOf(false)
        private set
    var alarm by mutableStateOf<Alarm?>(null)
        private set
    val sparks = mutableStateListOf<Spark>()
    var slam by mutableStateOf<Slam?>(null)
        private set
    var points by mutableStateOf<Points?>(null)
        private set
    var tally by mutableStateOf<Tally?>(null)
        private set
    var ringAt by mutableLongStateOf(0L)
        private set
    var quakeAt by mutableLongStateOf(0L)
        private set
    var hammerAt by mutableLongStateOf(0L)
        private set
    var flashAt by mutableLongStateOf(0L)
        private set
    var toast by mutableStateOf<String?>(null)
        private set
    var toastId by mutableIntStateOf(0)
        private set
    /** دور جاری در جدول امتیازها؛ تا پایان نمایش، نتیجه پیش از وقت گفته نمی‌شود. */
    var current by mutableStateOf<Past?>(null)
        private set
    /** امتیاز پیش از این دور (یا پس از پایان نمایش، با آن). */
    var total by mutableStateOf(listOf(0, 0, 0))
        private set
    var won by mutableStateOf(false)
        private set

    private val v get() = play.view
    private val w get() = words
    private val watch get() = v.watching
    private val presses = Channel<Boolean>(Channel.CONFLATED)
    var round by mutableIntStateOf(0)
        private set
    private var bt = 0L
    private var sureJob: Job? = null

    private class Laid(val hands: List<List<Int>>, val extra: List<Int>)
    private class Hands(val field: Int, val owner: Int, val key: Int, val got: List<List<Int>>, val all: List<List<Int>>, val deck: List<Int>) {
        val laid = arrayOfNulls<Laid>(3)
    }
    private var d = Hands(0, 0, 0, List(3) { emptyList() }, List(3) { emptyList() }, List(52) { it })

    /* ---------- ساعت مشترک ---------- */
    private fun now() = play.time()
    private fun mark(at: Long) { bt = if (v.solo) now() else at }
    private fun start(): Long = when {
        bt == 0L -> now()
        v.solo -> maxOf(bt, now() - 250)
        else -> bt
    }
    private suspend fun beat(ms: Long) {
        if (bt == 0L) return delay(ms)
        bt = start() + ms
        val left = bt - now()
        if (left > 0) delay(left)
    }
    private fun wake(until: Long) { if (until > busyUntil) busyUntil = until }
    private suspend fun until(done: () -> Boolean) { if (!done()) snapshotFlow(done).first { it } }

    /** صدای یک حرکت؛ اگر بیش از ۰٫۱۲ ثانیه دیر شده باشد پخش نمی‌شود. */
    private fun sound(name: String, late: Long = 0, n: Int = 0) {
        val left = start() - now()
        if (left > -120) play.sounds?.play(name, late + left.coerceAtLeast(0), n)
    }
    /** کاری بیرون از نمایش (شکلک در پرواز) تا این وقت نقاشی می‌خواهد. */
    internal fun awake(until: Long) = wake(until)

    /* ---------- حرکت‌ها ---------- */
    private fun put(card: Int, x: Float, y: Float, k: Float = 1f, a: Float = 0f, z: Int = 10, ms: Long = 380, up: Boolean = false, late: Long = 0, turnLate: Long = 0) {
        val c = cards[card]
        val t = start()
        c.go(t + late, now(), ms, x, y, a, k)
        c.turn(up, t + turnLate, ms > 0)
        c.z = z
        order++
        wake(t + maxOf(late + ms, turnLate + Sprite.TURN) + 20)
    }

    private fun pile(l: List<Int>, x: Float, y: Float, k: Float = 1f, ms: Long = 380, gap: Long = 0) =
        l.forEachIndexed { i, c -> put(c, x - i * .12f, y - i * .22f, k = k, z = 20 + i, ms = ms, late = gap * i) }

    private fun backFan(p: Int, i: Int, n: Int): Triple<Float, Float, Float> {
        val o = i - (n - 1) / 2f
        return Triple(SPOT[p].first + o * 5.2f, 216 + abs(o) * .9f, o * 2.2f)
    }
    private fun myFan(i: Int, n: Int): Triple<Float, Float, Float> {
        val o = i - (n - 1) / 2f
        return Triple(CX + o * (300f / 17), 534 + o * o * .32f, o * 1.7f)
    }
    private fun slot(l: List<Int>, p: Int) = l.forEachIndexed { i, c ->
        val (x, y, a) = if (p != 0) backFan(p, i, l.size) else myFan(i, l.size)
        put(c, x, y, k = if (p != 0) .52f else 1f, a = a, z = 40 + i, up = p == 0 && !watch, ms = 300)
    }

    private fun mood(seat: Int, mood: Mood) {
        val t = start()
        feels[seat].value = Feel(mood, t)
        wake(t + 1700)
    }
    private fun burst(x: Float, y: Float, n: Int = 16, pow: Float = 1f, colors: List<Color> = SPARKS) {
        val t = start()
        if (now() - t > 1500) return
        sparks.removeAll { it.at + it.ms < now() }
        repeat(n) { i ->
            val a = Random.nextFloat() * 7
            val r = (50 + Random.nextFloat() * 95) * pow
            sparks += Spark(t, 900L + Random.nextInt(600), x, y, x + cos(a) * r, y + sin(a) * r, 70 * pow, a, i % 3 == 0, colors[i % colors.size])
        }
        wake(t + 1500)
    }
    private fun slam(text: String, ms: Long, top: Float = 212f) {
        slam = Slam(text, start(), ms, top)
        wake(start() + ms)
    }
    private fun quake() { quakeAt = start(); wake(quakeAt + 520) }
    private fun ring() { ringAt = start(); wake(ringAt + 800) }

    private fun state(seat: Int, text: String, mark: Mark = Mark.NONE) {
        tags[seat].value = text
        marks[seat].value = mark
    }
    private fun scores() { for (i in 0..2) state(i, w.points(total[i])) }
    private fun say(b: String, t: String = "") { title = b; text = t }
    private fun button(t: String, on: Boolean) { go = t; goOn = on }
    fun tell(text: String) { toast = text; toastId++ }
    fun toastDone() { toast = null }

    private var suredAt = 0L
    private var suredFor = -1
    /** بار دوم در شش ثانیه. */
    fun sure(seat: Int): Boolean {
        val yes = suredFor == seat && now() - suredAt < 6000
        suredFor = if (yes) -1 else seat
        suredAt = now()
        return yes
    }

    private var timed: Alarm? = null
    private var second = -1
    private var rang = false
    /** ده ثانیه آخر تک‌تک شنیده می‌شود، و پایان وقت. */
    fun tick() {
        val a = alarm
        if (a !== timed) { timed = a; second = -1; rang = false }
        if (a == null) return
        val s = ceil((a.end - now()).coerceAtLeast(0) / 1000.0).toInt()
        if (s != second) {
            if (s in 1..10 && second > 0) play.sounds?.play("tick", n = s)
            second = s
        }
        if (s == 0 && !rang) { rang = true; play.sounds?.play("timeup") }
    }

    /** دکمه بزرگ دست راست. */
    fun press() { if (goOn) presses.trySend(true) }

    /* ---------- بر زدن ---------- */
    private suspend fun mix(deck: List<Int>) {
        say("")
        fun ribbon(l: List<Int>, up: Boolean, ms: Long, late: (Int) -> Long, turn: (Int) -> Long) = l.forEachIndexed { i, c ->
            val t = i / 51f - .5f
            put(c, CX + t * 318, CY + sin(t * 6.28f) * 34, z = 20 + i, a = cos(t * 6.28f) * 9 + 3, k = .82f, up = up, ms = ms, late = late(i), turnLate = turn(i))
        }
        if (round % 2 != 0) {
            // فیته: دسته به ترتیب پهن می‌شود، موج‌وار رو و پشت می‌شود، بعد گد می‌شود
            val all = List(52) { it }
            ribbon(all, false, 460, { it * 7L }, { 0 }); sound("spread"); beat(880)
            ribbon(all, true, 200, { 0 }, { it * 9L }); sound("wave", 100); beat(1000)
            ribbon(all, false, 200, { 0 }, { it * 9L }); sound("wave", 100); beat(850)
        }
        pile(deck, CX, CY, ms = 420, gap = 6); sound("gather", 120); sound("tap", 600); beat(780)
        repeat(2) { time ->
            deck.forEachIndexed { i, c ->
                val l = i < 26
                put(c, CX + if (l) -62 else 62, CY - i % 26 * .4f, z = 20 + i % 26, a = if (l) -9f else 9f, ms = 260)
            }
            sound("cut", 20, time)
            beat(330)
            sound("riffle", 0, time)
            deck.forEachIndexed { i, c ->
                val n = i % 26
                val q = n * 2 + if (i < 26) 0 else 1
                put(c, CX, CY - q * .22f, z = 20 + q, ms = 230, late = n * 15L)
            }
            beat(700)
        }
        if (round % 2 == 0) {
            // گل: دو حلقه باز می‌شود، می‌چرخد و جمع می‌شود
            fun petal(spin: Float, big: Float, ms: Long, late: (Int) -> Long) = deck.forEachIndexed { i, c ->
                val out = i % 2 != 0
                val g = i / 52f * 360 + spin * if (out) 1 else -1
                val t = g * PI.toFloat() / 180
                val r = (if (out) 132 else 78) * big
                put(c, CX + sin(t) * r, CY + 10 - cos(t) * r, z = 20 + i, a = g, k = .72f, ms = ms, late = late(i))
            }
            petal(0f, 1f, 480) { it * 8L }; sound("bloom", 50); beat(900)
            petal(75f, 1.06f, 620) { 0 }; sound("swirl"); beat(620)
            petal(150f, .5f, 460) { 0 }; beat(430)
            pile(deck.reversed(), CX, CY, ms = 380, gap = 3); sound("bridge", 20); sound("tap", 500); beat(640)
        }
    }

    /** کارت دیگران را نمی‌دانیم: تا پایان پشت کارت دیده می‌شود و کارت زیر آن تصادفی است. */
    private fun lay(): Hands {
        val own = v.got
        val got = List(3) { if (it == 0) own.toMutableList() else mutableListOf() }
        val free = List(52) { it }.filter { it != v.field && it !in own }.shuffled().toMutableList()
        fun give(p: Int, c: Int) { if ((p != 0 || watch) && free.remove(c)) got[p] += c }
        give(v.owner, v.key)
        v.result?.takeIf { it.kind == Kind.FOUR }?.let { r -> r.four.forEach { give(r.seat, it) } }
        for (p in (if (watch) 0 else 1)..2) {
            while (got[p].size < 17) got[p] += free.removeAt(free.lastIndex)
            got[p].shuffle()
        }
        val first = (v.dealer + 1) % 3
        return Hands(
            v.field, v.owner, v.key, got, got.mapIndexed { p, l -> if (p == v.owner) l + v.field else l },
            listOf(v.field) + List(51) { got[(first + it) % 3][it / 3] },
        )
    }
    private fun mine(l: List<Int>) = l.sortedWith(compareByDescending<Int> { Rules.value(it) }.thenBy { Rules.suit(it) })

    /* ---------- دور به دور ---------- */
    suspend fun run() {
        while (true) {
            until { v.stage != Stage.LOBBY && v.round != 0 }
            val id = v.round
            try {
                playRound(id)
            } catch (e: Gone) {
                // دور دیگری آغاز شده است
            }
            arranging = false
            minus = MinusButton.HIDDEN
            tip = null
            until { v.round != id }
        }
    }

    private class Gone : CancellationException("another round")
    private fun live(id: Int) = v.round == id && v.stage != Stage.LOBBY

    private suspend fun playRound(id: Int) = coroutineScope {
        // اگر سرور دور بعد را آغاز کرد، این دور همان‌جا رها می‌شود
        val here = this
        val watcher = launch { until { !live(id) }; here.coroutineContext[Job]!!.cancel(Gone()) }
        bt = 0
        won = false
        alarm = null
        presses.tryReceive()
        val done = v.stage == Stage.REST
        val fresh = now() - v.roundAt < 6000
        val res0 = v.result
        total = List(3) { v.total[it] - if (done) res0!!.points[it] else 0 }
        round = v.log.size + if (done) 0 else 1
        current = Past(listOf(0, 0, 0), Kind.SHOW)
        scores()
        d = lay()
        say("")
        for (c in cards) { c.win = 0; c.dim = false }
        if (!fresh) {
            button(w.waiting, false)
            if (done && res0 != null) {
                pile(d.deck, CX, CY, k = .7f, ms = 0)
                val p = res0.seat.coerceAtLeast(0)
                finish(
                    id,
                    when (res0.kind) { Kind.MINUS -> w.minusBy(p); Kind.FOUR -> w.fourBy(p); Kind.HAMMER -> w.hammerBy(p); Kind.SHOW -> "" },
                    if (res0.kind == Kind.MINUS) w.minusTitle(p, -res0.points[p]) else "",
                )
                return@coroutineScope
            }
            for (p in 1..2) slot(d.all[p], p)
            slot(mine(d.all[0]), 0)
            beat(250)
        } else deal()
        val r = v.result
        if (r?.kind == Kind.FOUR) four(id, r) else build(id)
        watcher.cancel()
    }

    private suspend fun deal() {
        val dealer = v.dealer
        button(w.shuffling, false)
        mark(v.roundAt + LEAD)
        (bt - now()).let { if (it > 0) delay(it) }
        pile(d.deck, CX, CY, k = .82f, ms = 460)
        mix(d.deck)
        button(w.dealing(dealer), false)
        state(dealer, w.dealer, Mark.LEAD)
        pile(d.deck.drop(1).reversed(), CX - 50, CY, ms = 350)
        put(d.field, CX + 36, CY, z = 90, up = true, ms = 450)
        sound("cut", 0, 1)
        sound("flip", 220)
        say(w.field)
        beat(1000)
        for (i in 0 until 51) {
            val p = ((dealer + 1) % 3 + i) % 3
            val n = i / 3
            val (x, y, a) = if (p != 0) backFan(p, n, 17) else myFan(n, 17)
            put(d.got[p][n], x, y, a = a, k = if (p != 0) .52f else 1f, z = 100 + i, up = p == 0 && !watch, ms = 330)
            sound("deal", 20, p)
            beat(if (i < 9) 150 else 82)
        }
        beat(350)
        scores()
        slot(mine(d.got[0]), 0)
        beat(500)
        val o = d.owner
        say(w.field, w.fieldTo(o))
        put(d.key, CX - 36, CY, z = 95, up = true, ms = 420)
        sound("flip", 100)
        sound("owner", 400)
        for (c in listOf(d.key, d.field)) cards[c].win = start()
        mood(o, Mood.JOY)
        burst(CX, CY, 16)
        beat(1500)
        for (c in listOf(d.key, d.field)) cards[c].win = 0
        slot(if (o != 0) d.all[o] else mine(d.all[0]), o)
        beat(500)
    }

    /** چهار کارت ۴ در یک ردیف؛ دو چهارتایی دیگر در دو ردیف. */
    private suspend fun four(id: Int, r: Outcome) {
        val f = r.four
        val two = f.size > 4
        val name = if (two) w.four2 else w.four
        fun x(i: Int) = i % 4 - 1.5f
        fun y(i: Int) = if (two) (if (i < 4) -1f else 1f) else 0f
        val step = 360f / f.size
        button(name, false)
        say("")
        f.forEachIndexed { i, c ->
            cards[c].win = start()
            put(c, CX + x(i) * 78, CY + y(i) * 50, z = 320 + i, up = true, k = 1.1f, ms = 380)
            sound("flip", 100)
            beat(if (two) 200 else 300)
            burst(CX + x(i) * 78, CY + y(i) * 50, 7, .6f)
        }
        pile(d.deck - f.toSet(), CX, CY, k = .7f, ms = 460, gap = 4)
        beat(420)
        for (n in 0..8) {
            val q = if (n == 8) 0f else if (two) 108f else 96f
            f.forEachIndexed { i, c ->
                val deg = i * step + n * 45
                val g = deg * PI.toFloat() / 180
                put(c, CX + sin(g) * q, CY - cos(g) * q, z = 320 + i, up = true, k = if (n == 8) .7f else 1f, a = if (n == 8) 0f else n * 45 + i * step - if (deg >= 360) 360 else 0, ms = 150)
            }
            beat(118)
        }
        beat(130)
        f.forEachIndexed { i, c -> put(c, CX + x(i) * 62, 372 + y(i) * 43 + abs(x(i)) * 7, z = 320 + i, up = true, k = 1f, a = x(i) * 9, ms = 200) }
        slam(name, 3700, if (two) 142f else 166f)
        sound("four")
        quake()
        ring()
        burst(CX, CY, 54, 2f)
        for (i in 0..2) if (i != r.seat) mood(i, Mood.SAD)
        beat(800)
        count(0, 15, r.seat, if (two) 556f else 496f)
        beat(300)
        for (c in f) cards[c].win = 0
        pile(d.deck, CX, CY, k = .7f, ms = 420)
        finish(id, w.fourBy(r.seat))
    }

    private fun packs(p: Int) = d.laid[p]!!.hands.forEachIndexed { n, h ->
        h.forEachIndexed { i, c ->
            put(c, SPOT[p].first + (n - 2) * (if (p != 0) 25 else 31) + i * 2, (if (p != 0) 222f else 590f) + i, k = if (p != 0) .33f else .4f, z = 30 + i, ms = 360)
        }
    }

    private suspend fun build(id: Int) = coroutineScope {
        bt = 0
        if (v.stage == Stage.BUILD) for (i in 0..2) state(i, if (i != 0 || watch) w.arranging else w.arrangeMe)
        val packed = BooleanArray(3)
        fun laid(p: Int) {
            packed[p] = true
            packs(p)
            d.laid[p]!!.extra.forEachIndexed { i, c -> put(c, CX + (i % 3 - 1) * 5, 222f, k = .4f, z = 6 + i) }
            state(p, w.readyWith(d.laid[p]!!.hands.size), Mark.OK)
            sound("gather", 0, p)
            sound("ready", 120, p)
            mood(p, Mood.ACT)
        }
        fun others() {
            for (p in (if (watch) 0 else 1)..2) if (v.ready[p] >= 0 && !packed[p]) {
                val l = d.all[p]
                val n = v.ready[p]
                d.laid[p] = Laid(List(n) { l.subList(it * 3, it * 3 + 3) }, l.drop(n * 3))
                laid(p)
            }
        }
        val hook = launch { snapshotFlow { v.ready }.collect { others() } }
        if (v.stage == Stage.BUILD) alarm = Alarm(SoloTable.BUILD) { v.buildEnd }
        if (watch) button(w.watch, false)
        while (!watch && v.stage == Stage.BUILD && v.mine == null) {
            val ok = arrange()
            button(w.waiting, false)
            if (ok == null) break
            if (ok) play.ready() else play.minus()
            // سرور پاسخ می‌دهد؛ اگر نشد، چیدن دوباره باز می‌شود
            until { !play.busy || v.mine != null || v.stage != Stage.BUILD }
            if (v.stage == Stage.BUILD && v.mine == null) delay(1200)
        }
        fun mine() {
            val hands = v.mine ?: return
            d.laid[0] = Laid(hands, v.spare)
            if (!packed[0]) laid(0)
        }
        mine()
        if (!watch && v.stage == Stage.BUILD) {
            button(w.waiting, false)
            if (play.late >= 0) say(w.timeUp, w.kept(play.late)) else say(w.waiting)
        }
        until { v.stage != Stage.BUILD }
        hook.cancel()
        alarm = null
        others()
        mine()
        val res = v.result ?: return@coroutineScope
        if (res.kind == Kind.MINUS) {
            val p = res.seat
            current = Past(res.points, Kind.MINUS)
            flashAt = now()
            wake(flashAt + 900)
            mood(p, Mood.SAD)
            sound("minus")
            state(p, w.points(total[p] + res.points[p]), Mark.LEAD)
            pile(d.deck, CX, CY, k = .7f, ms = 420)
            finish(id, w.minusBy(p), w.minusTitle(p, -res.points[p]))
        } else show(id, res, packed, ::laid)
    }

    private suspend fun show(id: Int, res: Outcome, packed: BooleanArray, laid: (Int) -> Unit) {
        mark(v.showAt + LEAD - 400)
        if (!packed[0]) {
            d.laid[0] = Laid(res.hands[0], res.rest[0])
            laid(0)
        }
        beat(420)
        // حالا کارت واقعی دیگران رسید: بی‌صدا جای کارت‌های پشت‌رو می‌نشیند
        for (p in (if (watch) 0 else 1)..2) {
            val old = d.laid[p] ?: continue
            val there = (old.hands.flatten() + old.extra).map { cards[it].end to cards[it].z }
            (res.hands[p].flatten() + res.rest[p]).forEachIndexed { i, c ->
                val (q, z) = there.getOrNull(i) ?: return@forEachIndexed
                put(c, q.x, q.y, k = q.k, a = q.a, z = z, ms = 0)
            }
        }
        for (p in 0..2) d.laid[p] = Laid(res.hands[p], res.rest[p])
        beat(60)
        val got = IntArray(3)
        val gone = res.rest.flatten().toMutableList()
        var lead = (v.dealer + 1) % 3
        for (x in res.rest) pile(x, CX, CY, k = .7f)
        button(w.waiting, false)
        say(w.allReady)
        beat(900)
        for (i in 0..2) state(i, w.inRound(0))
        val wonHands = mutableListOf<Pair<Int, List<Int>>>()
        for (n in 0 until 5) {
            val order = List(3) { (lead + it) % 3 }
            val pow = res.hands.map { h -> h.getOrNull(n)?.let(Rules::power) ?: -1.0 }
            val open = order.filter { pow[it] > 0 }
            button(w.hand(n), false)
            say(w.hand(n), if (open.isNotEmpty()) w.opens(open[0]) else w.nobody)
            for (i in order) if (pow[i] < 0) state(i, w.folded)
            beat(500)
            var best = -1
            for (i in open) {
                mood(i, Mood.ACT)
                res.hands[i][n].forEachIndexed { j, c ->
                    put(
                        c, SPOT[i].first + (j - 1) * (if (i != 0) 30 else 42), SPOT[i].second + abs(j - 1) * (if (i != 0) 3 else 4),
                        a = (j - 1) * 8f, k = if (i != 0) 1.05f else 1.3f, z = 120 + j, up = true, ms = 380, late = j * 70L,
                    )
                }
                for (j in 0..2) sound("flip", 60L + j * 70, i)
                beat(620)
                if (best < 0 || pow[i] >= pow[best]) best = i
                for (q in open) for (c in res.hands[q][n]) {
                    val shown = order.indexOf(q) <= order.indexOf(i)
                    val s = cards[c]
                    s.win = if (shown && q == best) (if (s.win == 0L) start() else s.win) else 0
                    s.dim = shown && q != best
                }
                wake(start() + 1250)
                beat(480)
            }
            val win = res.winners[n]
            val same = open.count { pow[it] == pow[win] } > 1
            got[win] += n + 1
            wonHands += win to (res.hands[win].getOrNull(n) ?: emptyList())
            current = Past(got.toList(), Kind.SHOW, wonHands.toList())
            state(win, w.inRound(got[win]), Mark.LEAD)
            say(w.hand(n), if (open.size < 2) w.gets(win) else if (same) w.tie(win) else w.won(win))
            points = Points(w.points(n + 1), win, start(), start() + 1250)
            wake(start() + 1720)
            mood(win, Mood.JOY)
            // برنده زنگ می‌شنود و کسی که این دست را باخت صدای نرم باخت
            sound(if (!watch && win != 0 && 0 in open) "lose" else "win", 0, n)
            for (i in open) if (i != win) mood(i, Mood.SAD)
            burst(SPOT[win].first, SPOT[win].second, 8 + n * 5, .8f + n * .12f)
            beat(1250)
            beat(450)
            for (h in res.hands) for (c in h.getOrNull(n).orEmpty()) {
                cards[c].win = 0
                cards[c].dim = false
                gone += c
            }
            pile(gone, CX, CY, k = .7f, ms = 420)
            sound("gather", 50)
            for (i in order) state(i, w.inRound(got[i]))
            lead = win
            beat(480)
        }
        if (res.kind == Kind.HAMMER) {
            val p = res.seat
            current = Past(res.points, Kind.HAMMER, wonHands.toList())
            say("")
            button(w.hammer, false)
            hammerAt = start()
            wake(hammerAt + 1250)
            beat(610)
            sound("hammer")
            sound("cheer", 150)
            slam(w.hammer, 3300)
            quake()
            ring()
            burst(CX, 300f, 46, 1.9f)
            for (i in 0..2) if (i != p) mood(i, Mood.SAD)
            beat(620)
            count(15, 20, p)
            finish(id, w.hammerBy(p))
        } else finish(id)
    }

    /** عدد امتیاز می‌شمارد، بعد به طرف برنده پرواز می‌کند. */
    private suspend fun count(from: Int, to: Int, seat: Int, y: Float = 458f) {
        val t = Tally(seat, y, from, to, start())
        tally = t
        wake(t.end)
        for (i in 0 until to - from) sound("count", 420 + t.step * i)
        beat(t.full - t.at)
        burst(CX, y, 30, 1.3f)
        state(seat, w.inRound(to), Mark.LEAD)
        mood(seat, Mood.JOY)
        beat(1150 + 490)
        val (hx, hy) = COIN[seat]
        burst(hx, hy + 16, 14)
        beat(220)
        tally = null
    }

    private suspend fun finish(id: Int, note: String = "", heading: String = "") = coroutineScope {
        val res = v.result ?: return@coroutineScope
        bt = 0
        current = null
        total = v.total
        scores()
        val top = total.max()
        val winners = (0..2).filter { total[it] == top }
        say(if (res.over) w.winner(winners) else heading.ifEmpty { w.over(round) }, if (res.over) w.points(top) else note)
        if (res.over) {
            sound("end", 250)
            if ((res.prizes.getOrNull(0)?.coins ?: 0) > 0 && !watch) sound("prize", 1600)
            launch {
                repeat(6) {
                    burst(60 + Random.nextFloat() * 292, 150 + Random.nextFloat() * 330, 26, 1.5f, CHEER)
                    delay(320)
                }
            }
            for (i in winners) mood(i, Mood.JOY)
            launch { delay(2600); won = true }
        }
        val nextText = when {
            !res.over -> w.next
            v.arena > 0 || v.bet > 0 && v.seats.none { it != null && it.bot > 0 } -> w.againFor(v.bet)
            else -> w.again
        }
        // دو دقیقه استراحت؛ پس از آن کسی که نمانده، یک دقیقه دیگر فرصت دارد
        launch {
            if (now() < v.restEnd) alarm = Alarm(SoloTable.REST) { v.restEnd }
            while (now() < v.restEnd) delay((v.restEnd - now()).coerceAtMost(1000))
            tick()
            alarm = null
            until { v.kick > 0 }
            alarm = Alarm(LAST) { v.kick }
            if (!watch && !v.next[0]) tell(w.lastMinute)
        }
        val seen = BooleanArray(3)
        var sent = false
        fun waiting() {
            for (i in 0..2) if (v.next[i] && !seen[i]) {
                seen[i] = true
                sound("ready")
                mood(i, Mood.ACT)
                state(i, "${w.points(total[i])}${if (w.fa) "، " else ", "}${w.ready}", Mark.OK)
            }
            if (sent || v.next[0] || watch) {
                val l = (0..2).filter { !v.next[it] }
                button(if (l.isEmpty()) w.allReady else w.waitFor(l.joinToString(w.and) { names()[it] }), false)
            }
        }
        presses.tryReceive()
        button(nextText, true)
        launch { snapshotFlow { v.next }.onEach { waiting() }.collect {} }
        while (!watch && !v.next[0]) {
            presses.receive()
            if (res.over && v.arena > 0) {
                button(w.waiting, false)
                play.again()
                until { false }
            }
            sent = true
            waiting()
            play.next()
            until { !play.busy || v.next[0] }
            if (v.next[0]) break
            sent = false
            button(nextText, true)
            delay(1500)
        }
        until { false }
    }

    private fun names() = List(3) { nameAt(v, it, w.fa) }

    /* ---------- چیدن دستی ---------- */
    /** جای هر کارت هنگام چیدن: در خانه‌اش یا در ردیف‌های دست (دو ردیف، یا سه ردیف با کارت بزرگ). */
    fun spot(card: Int): Pose {
        for ((h, t) in play.trays.withIndex()) {
            val i = t.indexOf(card)
            if (i >= 0) return Pose(tray(h).first + (i - 1) * 23, tray(h).second + if (i == 1) 0f else 1.5f, (i - 1) * 7f, .74f)
        }
        val l = play.order()
        val i = l.indexOf(card)
        if (big) {
            val row = minOf(2, i / 6)
            val d = i - row * 6 - if (row < 2) 2.5f else (l.size - 13) / 2f
            // با ۱۸ کارت، ردیف سوم تنگ‌تر است تا زیر دکمه‌های کنار میز نرود
            return Pose(CX + d * (if (row > 1 && l.size > 17) 48 else 60), 520 + row * 56 + d * d * .9f, d * 1.4f, 1.35f)
        }
        val o = if (i < 9) i - 4f else i - (l.size + 8) / 2f
        return Pose(CX + o * 39.5f, (if (i < 9) 508 else 594) + o * o * .55f, o * 1.6f, 1.06f)
    }
    fun tray(i: Int): Pair<Float, Float> {
        val (x, y) = TRAYS[i]
        return (if (w.fa) 412 - x else x) to y
    }

    private fun draw(skip: Int = -1) {
        val l = play.order()
        for (c in l) if (c != skip) {
            val p = spot(c)
            val at = play.trays.firstOrNull { c in it }?.indexOf(c)
            put(c, p.x, p.y, k = p.k, a = p.a, z = 40 + (at ?: l.indexOf(c)), up = true, ms = 240)
        }
        val full = play.trays.map { it.size == 3 }
        val n = full.count { it }
        val wrong = play.trays.indexOfFirst(play::isBad)
        val part = play.trays.indexOfFirst { it.size in 1..2 }
        val need = 9 - play.trays.map { it.size }.sortedDescending().take(3).sum()
        val ok = n > 2 && wrong < 0 && part < 0
        val fine = play.goodHands().size
        if (fine > had) sound("valid", 100)
        had = fine
        if (play.reordered && play.trays != heard) sound("cut", 80)
        heard = play.trays
        button(if (wrong >= 0) w.bad(wrong) else if (need > 0) w.need(need) else if (part >= 0) w.part(part) else w.go(n), ok)
        tip = if (wrong >= 0) w.badTip else if (play.reordered) w.moved else if (ok && n < 5) w.optional else if (ok) w.extra(l.size - 15) else w.tip
    }

    /** شمار دست‌های جور و چیدنی که صدایش شنیده شد. */
    private var had = 0
    private var heard: List<List<Int>>? = null

    /** تا «آماده‌ام» (true)، «منفی» (false) یا پایان کار از بیرون (null) می‌ماند. */
    private suspend fun arrange(): Boolean? = coroutineScope {
        arranging = true
        had = play.goodHands().size
        heard = play.trays
        minus = if (v.lockedBy > 0) MinusButton.SHUT else MinusButton.OPEN
        presses.tryReceive()
        val redraw = launch { snapshotFlow { listOf(play.trays, play.current, play.bySuit, big) }.collect { draw(dragged) } }
        val lock = launch {
            until { v.lockedBy > 0 }
            sureJob?.cancel()
            minus = MinusButton.SHUT
            delay(1)
            tip = w.minusShut(v.lockedBy)
        }
        sureScope = this
        val choice = CompletableDeferred<Boolean?>()
        val pressed = launch { choice.complete(presses.receive()) }
        val over = launch { until { v.mine != null || v.stage != Stage.BUILD }; choice.complete(null) }
        try {
            choice.await()
        } finally {
            redraw.cancel(); lock.cancel(); over.cancel(); pressed.cancel(); sureJob?.cancel()
            sureScope = null
            dragged = -1
            arranging = false
            minus = MinusButton.HIDDEN
            tip = null
        }
    }
    private var sureScope: CoroutineScope? = null

    /** «منفی» دو بار زده می‌شود. */
    fun pressMinus() {
        if (minus == MinusButton.OPEN) {
            minus = MinusButton.SURE
            tip = w.minusTip(v.minusCost)
            sureJob = sureScope?.launch { delay(4000); minus = MinusButton.OPEN; draw(dragged) }
        } else if (minus == MinusButton.SURE) presses.trySend(false)
    }

    /* کشیدن کارت */
    private var dragged = -1
    /** کارتی که زیر انگشت است، از روی جای نهایی کارت‌ها. */
    fun pick(x: Float, y: Float): Int? {
        // در سه ردیف، کارتی که رو است زیر انگشت است، نه نزدیک‌ترین مرکز
        if (big) play.order().lastOrNull { c ->
            play.trays.none { c in it } && spot(c).let { abs(x - it.x) <= 29 * it.k && abs(y - it.y) <= 40 * it.k }
        }?.let { return it }
        var best: Int? = null
        var m = 1f
        for (c in play.view.cards) {
            val p = spot(c)
            val r = maxOf(abs(x - p.x) / (29 * p.k + 2), abs(y - p.y) / (40 * p.k + 2))
            if (r < m) { m = r; best = c }
        }
        return best
    }
    fun tap(card: Int) {
        if (!arranging) return
        if (play.trays.any { card in it }) {
            play.untap(card)
            sound("pick")
        } else if (play.trays.any { it.size < 3 }) {
            play.tapCard(card)
            sound("place")
        }
        draw()
    }
    fun drag(card: Int, x: Float, y: Float) {
        if (!arranging) return
        dragged = card
        put(card, x, y - 22, k = .95f, z = 600, up = true, ms = 0)
    }
    fun drop(card: Int, x: Float, y: Float) {
        dragged = -1
        if (!arranging) return
        val q = (0..4).firstOrNull { abs(tray(it).first - x) < 61 && abs(tray(it).second - (y - 22)) < 43 }
        play.drop(card, q, if (q == null) 0 else ((x - tray(q).first) / 39).let { kotlin.math.round(it).toInt() } + 1)
        sound(if (q == null) "pick" else "place")
        draw()
    }
    fun cancelDrag() {
        dragged = -1
        if (arranging) draw()
    }

    companion object {
        val TRAYS = listOf(102f to 306f, 206f to 306f, 310f to 306f, 154f to 402f, 258f to 402f)
        val COIN = listOf(206f to 650f, 343f to 46f, 69f to 46f)
        private val SPARKS = listOf(Color(0xFFECD8B4), Color(0xFFFF6A55), Color.White)
        private val CHEER = listOf(Color(0xFFECD8B4), Color(0xFFFF6A55), Color(0xFF8FE6D2), Color.White)
    }
}

/** نام هر نفر سر میز؛ خود شما «شما»ست، مگر تماشاچی باشید. */
fun nameAt(view: TableView, seat: Int, fa: Boolean): String {
    val p = view.seats[seat] ?: return ""
    return if (p.bot > 0) Strings(fa).computer(p.bot) else if (seat == 0 && !view.watching) Strings(fa).you else p.name
}

/** ثانیه‌های مانده به شکل ۴:۰۵. */
fun clockText(leftMs: Long, all: Long, s: Strings): String {
    val sec = minOf(ceil(leftMs.coerceAtLeast(0) / 1000.0).toLong(), all / 1000).toInt()
    return "${s.num(sec / 60)}:${s.num(sec % 60 / 10)}${s.num(sec % 60 % 10)}"
}
