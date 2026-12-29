package net.hoshmand.ramji

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.random.Random
import net.hoshmand.ramji.engine.Rules
import net.hoshmand.ramji.engine.SoloTable

/** نگه‌داری روی گوشی؛ هر سکو پیاده‌سازی خود را می‌دهد. */
interface Store {
    fun get(key: String): String?
    fun put(key: String, value: String?)
}

/** یک بازی با کامپیوتر: میز، دست‌هایی که شما می‌چینید، و ذخیره‌اش. */
class Game private constructor(
    val table: SoloTable,
    private val store: Store,
    private val clock: () -> Long,
    trays: List<List<Int>>,
) {
    /** هر تغییر این عدد را زیاد می‌کند تا صفحه دوباره کشیده شود. */
    var version by mutableIntStateOf(0)
        private set
    var trays by mutableStateOf(trays)
        private set
    var current by mutableIntStateOf(firstOpen(trays))
        private set
    var bySuit by mutableStateOf(store.get("bySuit") == "1")
        private set
    var now by mutableStateOf(clock())
        private set
    private var round = table.round
    private var savedAt = 0L

    private fun changed() {
        version++
        save()
    }

    /** چند بار در ثانیه صدا زده می‌شود. */
    fun tick() {
        now = clock()
        var moved = table.advance(now)
        // مهلت تمام شد: دست‌های درستی که چیده‌اید فرستاده می‌شود
        if (table.phase == SoloTable.Phase.BUILD && table.laid(0) == null && now >= table.buildEnd) {
            moved = table.ready(table.round, goodHands(), now) == null || moved
        }
        if (table.round != round) {
            round = table.round
            trays = EMPTY
            current = 0
            moved = true
        }
        if (moved) changed() else if (now - savedAt > 3000) save()
    }

    fun save() {
        savedAt = clock()
        store.put("solo.at", savedAt.toString())
        store.put("solo.table", table.save())
        store.put("solo.trays", trays.joinToString(";") { it.joinToString(",") })
    }

    /** برنامه پنهان بود: ساعت میز به همان اندازه ایستاده بود. */
    fun resumeAfter(hidden: Long) {
        table.shift(hidden)
        now = clock()
        changed()
    }

    private val building get() = table.phase == SoloTable.Phase.BUILD && table.laid(0) == null

    /** کارت‌هایی که هنوز در دست است، به ترتیب نمایش. */
    fun hand(): List<Int> {
        val deal = table.deal ?: return emptyList()
        val used = (table.laid(0)?.hands ?: trays).flatten().toSet()
        val order = if (bySuit) compareBy<Int> { Rules.suit(it) }.thenByDescending { Rules.value(it) }
        else compareByDescending<Int> { Rules.value(it) }.thenBy { Rules.suit(it) }
        return deal.all[0].filter { it !in used }.sortedWith(order)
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
        changed()
    }

    fun untap(card: Int) {
        if (!building) return
        val i = trays.indexOfFirst { card in it }
        if (i < 0) return
        trays = trays.mapIndexed { n, t -> if (n == i) t - card else t }
        current = i
        changed()
    }

    fun choose(tray: Int) {
        if (building && trays[tray].size < 3) current = tray
    }

    fun clear() {
        if (!building) return
        trays = EMPTY
        current = 0
        changed()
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
        if (canReady && table.ready(table.round, goodHands(), clock()) == null) changed()
    }

    fun minus() {
        if (table.minus(table.round, clock()) == null) changed()
    }

    fun next() {
        if (table.next(table.round, clock()) == null) {
            tick()
            changed()
        }
    }

    companion object {
        /** بازی نیمه‌کاره تا ۵ دقیقه پس از بستن برنامه ادامه می‌یابد (مثل سایت). */
        const val KEEP = 300_000L
        private val EMPTY: List<List<Int>> = List(5) { emptyList() }
        private fun firstOpen(trays: List<List<Int>>) = trays.indexOfFirst { it.size < 3 }.coerceAtLeast(0)
        private fun shuffle(random: Random) = { (0..51).shuffled(random) }

        fun new(store: Store, clock: () -> Long, goal: Int, random: Random = Random.Default): Game {
            val table = SoloTable(random::nextInt, shuffle(random), goal)
            table.start(clock())
            return Game(table, store, clock, EMPTY).also { it.save() }
        }

        fun saved(store: Store, clock: () -> Long, random: Random = Random.Default): Game? {
            val at = store.get("solo.at")?.toLongOrNull() ?: return null
            val hidden = clock() - at
            val table = store.get("solo.table")?.let { SoloTable.restore(it, random::nextInt, shuffle(random)) }
            if (table == null || hidden > KEEP || hidden < -KEEP) {
                store.put("solo.table", null)
                return null
            }
            val trays = store.get("solo.trays")?.split(';')
                ?.map { t -> if (t.isEmpty()) emptyList() else t.split(',').map(String::toInt) }
                ?.takeIf { it.size == 5 } ?: EMPTY
            table.shift(hidden)
            return Game(table, store, clock, trays)
        }
    }
}
