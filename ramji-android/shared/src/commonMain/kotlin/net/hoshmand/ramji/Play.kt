package net.hoshmand.ramji

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import net.hoshmand.ramji.engine.Rules
import net.hoshmand.ramji.engine.SoloTable.Kind

enum class Stage { LOBBY, BUILD, REST }

/** یک نفر سر میز. [bot] شماره کامپیوتر است (۰ یعنی آدم). */
data class Person(
    val name: String = "",
    val bot: Int = 0,
    val look: Int = 0,
    val present: Boolean = true,
    /** عکس حساب، و چوکی و قالب برگزیده‌اش (۰ یعنی ساده). */
    val pic: String = "",
    val chair: Int = 0,
    val frame: Int = 0,
    val uid: String = "",
    /** شرط میز سکه را گذاشته است. */
    val paid: Boolean = false,
    /** لیول و عنوان حساب؛ ۰ یعنی مهمان یا کامپیوتر. */
    val level: Int = 0,
    val title: Int = 0,
    /** میکروفونش روشن است. */
    val mic: Boolean = false,
)

/** یک تماشاچی. [number] از ۳ به بالا؛ [seat] جایی که دور بعد می‌نشیند (۱- یعنی هیچ). */
data class Watcher(
    val number: Int, val name: String, val look: Int, val pic: String, val uid: String,
    /** لیدر اجازه صدا داده، و میکروفونش اکنون روشن است. */
    val mayTalk: Boolean, val talking: Boolean, val seat: Int,
    /** خواستش از لیدر: mic یا seat، و وقت آن. */
    val wish: String = "", val wishAt: Long = 0,
    /** همان وقت به ساعت سرور؛ نشانه این خواست. */
    val wishId: Long = 0,
)

/** پیشنهاد لیدری میز. */
data class Offer(val to: Int, val at: Long, val id: Long)

/** شکلکی که از عکس یک نفر به عکس دیگری پرواز می‌کند. */
class Fly(val id: Int, val face: String, val from: Int, val to: Int, val at: Long) {
    internal var heard = false
    companion object { const val MS = 2300L }
}

/** یک سطر فهرست پیام‌ها؛ [from] بیشتر از ۲ یعنی تماشاچی. */
data class Said(val id: Int, val from: Int, val name: String, val text: String, val quick: Int, val mine: Boolean)

/** پنجره‌ای که از پایین صفحه میز باز است. */
enum class Panel { NONE, FACES, TALK, ROOM, CARD }

/** یک دور تمام‌شده در جدول امتیازها. [won]: برنده هر دست و کارت‌هایش. */
data class Past(val points: List<Int>, val kind: Kind, val won: List<Pair<Int, List<Int>>> = emptyList())

/** آنچه یک نفر در پایان بازی گرفت، چنان که سرور حساب کرده (pay). */
data class Prize(
    val points: Int = 0, val coins: Int = 0, val place: Int = 0, val onlyBots: Boolean = false, val account: Boolean = false,
    val before: Int = 0, val after: Int = -1, val win: Int = 0, val hammer: Int = 0, val four: Int = 0,
    val coinPart: Int = 0, val missions: Int = 0, val full: Boolean = false,
)

data class Outcome(
    val kind: Kind,
    val seat: Int,
    val points: List<Int>,
    val winners: List<Int> = emptyList(),
    val over: Boolean = false,
    /** دست‌های هر سه نفر، وقتی باز می‌شود. */
    val hands: List<List<List<Int>>> = emptyList(),
    val four: List<Int> = emptyList(),
    /** کارت‌های اضافه هر نفر. */
    val rest: List<List<Int>> = emptyList(),
    val prizes: List<Prize?> = emptyList(),
)

/** آنچه صفحه میز می‌کشد؛ جای ۰ همیشه خود شماست. زمان‌ها به ساعت همین گوشی است. */
data class TableView(
    val stage: Stage = Stage.LOBBY,
    val round: Int = 0,
    val goal: Int = 100,
    val seats: List<Person?> = List(3) { null },
    val total: List<Int> = listOf(0, 0, 0),
    val log: List<Past> = emptyList(),
    /** کارت‌های شما (۱۷ یا ۱۸). */
    val cards: List<Int> = emptyList(),
    /** چند کارت دست هر نفر است. */
    val counts: List<Int> = listOf(17, 17, 17),
    /** دست‌هایی که فرستاده‌اید. */
    val mine: List<List<Int>>? = null,
    /** برای هر نفر: ۱- یعنی هنوز می‌چیند، وگرنه شمار دست‌ها. */
    val ready: List<Int> = listOf(-1, -1, -1),
    /** کسی که «منفی» را بسته است (اولین آماده). */
    val locked: Boolean = false,
    val minusCost: Int = 3,
    val buildEnd: Long = 0,
    val roundAt: Long = 0,
    val showAt: Long = 0,
    val startAt: Long = 0,
    val result: Outcome? = null,
    /** «دور بعد» را زده‌اید و منتظر دیگرانید. */
    val waitingNext: Boolean = false,
    /** دوستان می‌توانند تماشا کنند. */
    val open: Boolean = false,
    /** پایان جستجوی میدان سکه. */
    val till: Long = 0,
    /** میز و پشت کارت لیدر. */
    val table: Int = 1,
    val back: Int = 1,
    /** میز سکه‌دار: شرط هر نفر، و اینکه سهم من داده شده. */
    val bet: Int = 0,
    val paid: Boolean = false,
    /** برگشته‌اید و از دور بعد سر جای خود می‌نشینید. */
    val watching: Boolean = false,
    /** کارت‌های دور به ترتیب پخش، و کارت میدان که به [owner] می‌رسد. */
    val dealer: Int = 0,
    val got: List<Int> = emptyList(),
    val field: Int = -1,
    val key: Int = -1,
    val owner: Int = -1,
    /** کارت‌های اضافه من پس از آماده شدن. */
    val spare: List<Int> = emptyList(),
    val lockedBy: Int = -1,
    val restEnd: Long = 0,
    /** کسی که تا این وقت آماده نشود، از میز بیرون می‌شود (۰ یعنی مهلتی نیست). */
    val kick: Long = 0,
    val next: List<Boolean> = listOf(false, false, false),
    /** برای کسی که قطع شده: پایان مهلتش. */
    val gone: List<Long> = listOf(0, 0, 0),
    val lead: Int = -1,
    /** شماره میدان سکه؛ ۰ یعنی میز دوستان. */
    val arena: Int = 0,
    val solo: Boolean = false,
    val watchers: List<Watcher> = emptyList(),
    /** شماره من در میان تماشاچی‌ها؛ ۰ یعنی سر میز نشسته‌ام. */
    val watcher: Int = 0,
    /** بازیکن و تماشاچی با هم گپ می‌زنند. */
    val mix: Boolean = false,
    val offer: Offer? = null,
    /** بازی بدون انترنت با دوستان. */
    val near: Boolean = false,
) {
    /** من لیدر این میز هستم. */
    val boss get() = !solo && !near && !watching && lead == 0
    val myself get() = watchers.find { it.number == watcher }
    /** چوکی کامپیوتری که کسی به آن وعده نشده است. */
    val freeSeat get() = seats.withIndex().any { (i, p) -> p != null && p.bot > 0 && p.name.isEmpty() && watchers.none { it.seat == i } }
    /** کسی نیست که پیام را بخواند: دکمه پیام پنهان است. */
    val alone get() = solo || !watching && (1..2).all { (seats[it]?.bot ?: 0) > 0 } && !(mix && watchers.isNotEmpty())
}

/** آنچه بازی با کامپیوتر و بازی آنلاین مشترک دارند: چیدن دست‌ها. */
abstract class Play(protected val store: Store, protected val clock: () -> Long) {
    /** «بازی دوباره» در میدان سکه: ورودی تازه و جستجوی تازه. */
    var again: () -> Unit = {}
    var view by mutableStateOf(TableView())
        protected set
    var trays by mutableStateOf(EMPTY)
        protected set
    var current by mutableIntStateOf(0)
        protected set
    var bySuit by mutableStateOf(false)
        private set
    /** آخرین چیدن، دست‌های کامل را از قوی به ضعیف جابه‌جا کرد. */
    var reordered by mutableStateOf(false)
        private set
    /** وقت تمام شد و این شمار دست خودش فرستاده شد؛ ۱- یعنی نه. */
    var late by mutableIntStateOf(-1)
        protected set
    /** کاری در راه سرور است. */
    open val busy: Boolean get() = false
    fun time() = clock()
    var sounds: Sounds? = null
    var mutes: Mutes? = null

    /* ---------- پیام، شکلک و پنجره‌ها ---------- */
    var panel by mutableStateOf(Panel.NONE)
        private set
    /** کسی که کارتش باز است یا شکلک به او می‌رود؛ ۰ در پنجره شکلک یعنی همه. */
    var aim by mutableIntStateOf(1)
    var unread by mutableIntStateOf(0)
        private set
    /** پیام نوشته‌شده که هنوز فرستاده نشده. */
    var draft by mutableStateOf("")
    val flying = mutableStateListOf<Fly>()
    val said = mutableStateListOf<Said>()
    val bubbles = mutableStateListOf<Bubble>()
    private var flies = 0

    fun open(next: Panel) {
        panel = next
        if (next == Panel.TALK) unread = 0
    }

    /** شکلک به [to] (یا ۱- برای همه) می‌رود؛ پاسخ، خطای سرور یا خالی. */
    abstract suspend fun throwFace(face: String, to: Int): String

    protected fun fly(face: String, from: Int, to: Int, late: Long = 0) {
        for (seat in if (to < 0) (0..2) - from else listOf(to)) flying += Fly(++flies, face, from, seat, clock() + late)
        moveFaces()
    }

    /** پیام رسید. [old]: پیش از آمدن من گفته شده، پس تنها در فهرست می‌ماند. */
    protected fun hear(line: Said, old: Boolean) {
        said += line
        if (said.size > 100) said.removeAt(0)
        if (old) return
        if (line.from < 3) {
            bubbles.removeAll { it.from == line.from }
            bubbles += Bubble(line.id, line.from, line.text, line.quick, clock() + minOf(9000L, 4500L + line.text.length * 45))
        }
        if (line.mine) return
        sounds?.play("message")
        if (panel != Panel.TALK) unread++
        if (line.from > 2) board.tell("${line.name.ifEmpty { board.words.watch }}: ${Strings(board.fa).quick.getOrNull(line.quick) ?: line.text}")
    }

    protected fun moveFaces() {
        val t = clock()
        for (f in flying) if (!f.heard && f.at <= t) { f.heard = true; sounds?.play("emoji") }
        flying.removeAll { it.at + Fly.MS < t }
        bubbles.removeAll { it.until < t }
    }

    /** گرداننده میز برای این بازی. */
    val board by lazy { Board(this) }
    var now by mutableStateOf(clock())
        protected set

    /** چند بار در ثانیه صدا زده می‌شود. */
    abstract fun tick()
    protected abstract fun send(hands: List<List<Int>>)
    abstract fun minus()
    abstract fun next()

    /** دست‌های چیده‌شده را جایی نگه می‌دارد. */
    open fun save() {}

    protected val building get() = view.stage == Stage.BUILD && view.mine == null && view.cards.isNotEmpty()

    /** نمای نو؛ با دور تازه خانه‌ها خالی می‌شود. */
    protected fun show(next: TableView) {
        if (next.round != view.round && view.round != 0) {
            trays = EMPTY
            current = 0
            bySuit = false
            reordered = false
            late = -1
        }
        view = next
    }

    protected fun restore(saved: List<List<Int>>?) {
        val cards = view.cards.toSet()
        if (saved != null && saved.size == 5 && saved.all { t -> t.size <= 3 && t.all { it in cards } }) {
            trays = saved
            current = firstOpen(saved)
        }
    }

    /** همه کارت‌ها به ترتیب نمایش؛ جای هر کارت در دست ثابت است، حتی وقتی کارت‌های دیگر به خانه‌ها می‌رود. */
    fun order(): List<Int> {
        val order = if (bySuit) compareBy<Int> { Rules.suit(it) }.thenByDescending { Rules.value(it) }
        else compareByDescending<Int> { Rules.value(it) }.thenBy { Rules.suit(it) }
        return view.cards.sortedWith(order)
    }

    fun tapCard(card: Int) {
        if (!building || trays.any { card in it }) return
        val i = if (trays[current].size < 3) current else trays.indexOfFirst { it.size < 3 }
        if (i < 0) return
        val next = trays.toMutableList()
        next[i] = next[i] + card
        settle(next)
    }

    /** کارت کشیده و رها شده: به خانه [tray] (نزدیک کارت شماره [at])، یا null یعنی بیرون از خانه‌ها. */
    fun drop(card: Int, tray: Int?, at: Int) {
        if (!building) return
        val next = trays.map { it.toMutableList() }
        val from = next.indexOfFirst { card in it }
        if (from >= 0) next[from].remove(card)
        if (tray != null) {
            if (next[tray].size == 3) {
                // جای کارت دیگری می‌نشیند؛ آن کارت به خانه‌ای می‌رود که این از آن آمده
                val old = next[tray].removeAt(at.coerceIn(0, 2))
                if (from >= 0) next[from].add(old)
            }
            next[tray].add(at.coerceIn(0, next[tray].size), card)
        }
        settle(next)
    }

    /** خانه‌ها مرتب می‌شود: در هر خانه بزرگ به کوچک، و دست‌های کامل از قوی به ضعیف. */
    private fun settle(next: List<List<Int>>) {
        val tidy = next.map(Rules::tidy)
        val sorted = strongestFirst(tidy)
        reordered = sorted != tidy
        trays = sorted
        if (trays[current].size == 3) current = trays.indexOfFirst { it.size < 3 }.takeIf { it >= 0 } ?: current
        save()
    }

    fun untap(card: Int) {
        if (!building) return
        val i = trays.indexOfFirst { card in it }
        if (i < 0) return
        current = i
        settle(trays.mapIndexed { n, t -> if (n == i) t - card else t })
    }

    fun choose(tray: Int) {
        if (!building) return
        current = tray
        settle(trays)
    }

    fun clear() {
        if (!building) return
        current = 0
        settle(EMPTY)
    }

    fun toggleOrder() {
        bySuit = !bySuit
        settle(trays)
    }

    fun isBad(tray: List<Int>): Boolean = tray.size == 3 && Rules.power(tray) <= 0
    private fun isGood(tray: List<Int>): Boolean = tray.size == 3 && Rules.power(tray) > 0
    fun goodHands(): List<List<Int>> = trays.filter(::isGood)

    /** دست‌های کامل و درست، از قوی به ضعیف، در همان خانه‌های خودشان مرتب می‌شوند. */
    private fun strongestFirst(list: List<List<Int>>): List<List<Int>> {
        val slots = list.indices.filter { isGood(list[it]) }
        val sorted = slots.map { list[it] }.sortedByDescending(Rules::power)
        val out = list.toMutableList()
        slots.forEachIndexed { n, slot -> out[slot] = sorted[n] }
        return out
    }

    /** دست‌کم سه دست، همه درست، و هیچ خانه‌ای نیمه‌کاره نیست. */
    val canReady: Boolean get() = building && goodHands().size >= 3 && trays.all { it.isEmpty() || isGood(it) }

    fun ready() {
        if (canReady) send(goodHands())
    }

    protected fun traysText() = trays.joinToString(";") { it.joinToString(",") }
    protected fun parseTrays(text: String?) =
        text?.split(';')?.map { t -> if (t.isEmpty()) emptyList() else t.split(',').mapNotNull(String::toIntOrNull) }

    companion object {
        val EMPTY: List<List<Int>> = List(5) { emptyList() }
        private fun firstOpen(trays: List<List<Int>>) = trays.indexOfFirst { it.size < 3 }.coerceAtLeast(0)
    }
}
