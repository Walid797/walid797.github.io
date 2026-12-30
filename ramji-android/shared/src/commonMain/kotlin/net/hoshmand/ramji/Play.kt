package net.hoshmand.ramji

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
)

/** آنچه صفحه میز می‌کشد؛ جای ۰ همیشه خود شماست. زمان‌ها به ساعت همین گوشی است. */
data class TableView(
    val stage: Stage = Stage.LOBBY,
    val round: Int = 0,
    val goal: Int = 100,
    val seats: List<Person?> = List(3) { null },
    val total: List<Int> = listOf(0, 0, 0),
    val log: List<List<Int>> = emptyList(),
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
    /** میز و پشت کارت لیدر. */
    val table: Int = 1,
    val back: Int = 1,
    /** میز سکه‌دار: شرط هر نفر، و اینکه سهم من داده شده. */
    val bet: Int = 0,
    val paid: Boolean = false,
    /** برگشته‌اید و از دور بعد سر جای خود می‌نشینید. */
    val watching: Boolean = false,
)

/** آنچه بازی با کامپیوتر و بازی آنلاین مشترک دارند: چیدن دست‌ها. */
abstract class Play(protected val store: Store, protected val clock: () -> Long) {
    var view by mutableStateOf(TableView())
        protected set
    var trays by mutableStateOf(EMPTY)
        protected set
    var current by mutableIntStateOf(0)
        protected set
    var bySuit by mutableStateOf(store.get("bySuit") == "1")
        private set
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

    /** کارت‌هایی که هنوز در دست است، به ترتیب نمایش. */
    fun hand(): List<Int> {
        val used = (view.mine ?: trays).flatten().toSet()
        val order = if (bySuit) compareBy<Int> { Rules.suit(it) }.thenByDescending { Rules.value(it) }
        else compareByDescending<Int> { Rules.value(it) }.thenBy { Rules.suit(it) }
        return view.cards.filter { it !in used }.sortedWith(order)
    }

    fun tapCard(card: Int) {
        if (!building || trays.any { card in it }) return
        val i = if (trays[current].size < 3) current else trays.indexOfFirst { it.size < 3 }
        if (i < 0) return
        val next = trays.toMutableList()
        next[i] = next[i] + card
        if (next[i].size == 3) next[i] = Rules.tidy(next[i])
        trays = strongestFirst(next)
        if (trays[current].size == 3) current = firstOpen(trays)
        save()
    }

    fun untap(card: Int) {
        if (!building) return
        val i = trays.indexOfFirst { card in it }
        if (i < 0) return
        trays = trays.mapIndexed { n, t -> if (n == i) t - card else t }
        current = i
        save()
    }

    fun choose(tray: Int) {
        if (building && trays[tray].size < 3) current = tray
    }

    fun clear() {
        if (!building) return
        trays = EMPTY
        current = 0
        save()
    }

    fun toggleOrder() {
        bySuit = !bySuit
        store.put("bySuit", if (bySuit) "1" else "0")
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

    val canReady: Boolean get() = building && goodHands().size >= 3 && trays.none(::isBad)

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
