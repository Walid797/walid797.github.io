package net.hoshmand.ramji

import kotlin.random.Random
import net.hoshmand.ramji.engine.Rules
import net.hoshmand.ramji.engine.SoloTable

/** نگه‌داری روی گوشی؛ هر سکو پیاده‌سازی خود را می‌دهد. */
interface Store {
    fun get(key: String): String?
    fun put(key: String, value: String?)
}

/** یک بازی با کامپیوتر، همه روی همین گوشی. */
class Game private constructor(val table: SoloTable, store: Store, clock: () -> Long) : Play(store, clock) {
    private var savedAt = 0L
    /** نام، چهره و طرح‌های خود شما. */
    var me = Person()
        set(value) {
            field = value
            view = view.copy(seats = listOf(value) + view.seats.drop(1))
        }

    init {
        view = snapshot()
    }

    private fun changed() {
        show(snapshot())
        // برای «تازه آمده‌اید؟» در منو
        if (over) store.put("pc.games", "1")
        save()
    }

    /** برنامه پیش چشم نیست: ساعت میز می‌ایستد. */
    var paused = false

    override fun tick() {
        if (paused) return
        now = clock()
        moveFaces()
        var moved = table.advance(now)
        // مهلت تمام شد: دست‌های درستی که چیده‌اید فرستاده می‌شود
        if (table.phase == SoloTable.Phase.BUILD && table.laid(0) == null && now >= table.buildEnd) {
            val hands = goodHands()
            if (table.ready(table.round, hands, now) == null) {
                late = hands.size
                moved = true
            }
        }
        if (moved) changed() else if (now - savedAt > 3000) save()
    }

    /** بازی تمام شده است و چیزی برای ادامه ندارد. */
    val over get() = table.phase == SoloTable.Phase.REST && table.result?.over == true

    override fun save() {
        // با ساعت ایستاده ذخیره نشود: همان دم بیرون رفتن ذخیره شده است
        if (paused) return
        savedAt = clock()
        if (over) return store.put("solo.table", null)
        store.put("solo.at", savedAt.toString())
        store.put("solo.table", table.save())
        store.put("solo.trays", traysText())
    }

    /** برنامه پنهان بود: ساعت میز به همان اندازه ایستاده بود. */
    fun resumeAfter(hidden: Long) {
        paused = false
        table.shift(hidden)
        now = clock()
        changed()
    }

    override fun send(hands: List<List<Int>>) {
        if (table.ready(table.round, hands, clock()) == null) changed()
    }

    override fun minus() {
        if (table.minus(table.round, clock()) == null) changed()
    }

    override fun next() {
        if (table.next(table.round, clock()) == null) {
            tick()
            changed()
        }
    }

    /** مثل engine.js: یکی از کامپیوترها کمی بعد شکلکی پس می‌فرستد. */
    override suspend fun throwFace(face: String, to: Int): String {
        fly(face, 0, to)
        fly(FACES.random(), if (to > 0) to else Random.nextInt(1, 3), 0, late = 2600)
        return ""
    }

    private fun snapshot(): TableView {
        val deal = table.deal
        val laid = (0..2).map { table.laid(it) }
        val result = table.result?.takeIf { table.phase == SoloTable.Phase.REST }?.let { r ->
            Outcome(
                r.kind, r.seat, r.points, r.winners, r.over,
                hands = if (r.kind == SoloTable.Kind.SHOW || r.kind == SoloTable.Kind.HAMMER) laid.map { it?.hands.orEmpty() } else emptyList(),
                rest = if (r.kind == SoloTable.Kind.SHOW || r.kind == SoloTable.Kind.HAMMER) laid.map { it?.rest.orEmpty() } else emptyList(),
                four = if (r.kind == SoloTable.Kind.FOUR) Rules.fours(deal!!.all[r.seat]) else emptyList(),
            )
        }
        return TableView(
            stage = when (table.phase) {
                SoloTable.Phase.LOBBY -> Stage.LOBBY
                SoloTable.Phase.BUILD -> Stage.BUILD
                SoloTable.Phase.REST -> Stage.REST
            },
            round = table.round,
            goal = table.goal,
            seats = listOf(me, Person(bot = 1), Person(bot = 2)),
            total = table.total,
            log = table.log.map { r -> Past(r.points, r.kind, r.winners.mapIndexed { n, w -> w to r.shown.getOrElse(n) { emptyList() } }) },
            cards = deal?.all?.get(0).orEmpty(),
            counts = deal?.all?.map { it.size } ?: listOf(17, 17, 17),
            mine = laid[0]?.hands,
            ready = laid.map { it?.hands?.size ?: -1 },
            locked = table.lock >= 0,
            minusCost = Rules.minusPoints(table.negatives(0)),
            buildEnd = table.buildEnd,
            roundAt = table.roundAt,
            showAt = table.showAt,
            result = result,
            dealer = deal?.dealer ?: 0,
            got = deal?.got?.get(0).orEmpty(),
            field = deal?.field ?: -1,
            key = deal?.key ?: -1,
            owner = deal?.owner ?: -1,
            spare = laid[0]?.rest.orEmpty(),
            lockedBy = table.lock,
            restEnd = table.restEnd,
            solo = true,
        )
    }

    companion object {
        private fun shuffle(random: Random) = { (0..51).shuffled(random) }

        fun new(store: Store, clock: () -> Long, goal: Int, random: Random = Random.Default): Game {
            val table = SoloTable(random::nextInt, shuffle(random), goal)
            table.start(clock())
            return Game(table, store, clock).also { it.save() }
        }

        fun saved(store: Store, clock: () -> Long, random: Random = Random.Default): Game? {
            val at = store.get("solo.at")?.toLongOrNull() ?: return null
            // ساعت گوشی اگر پس رفته باشد، بازی از همان‌جا
            val hidden = (clock() - at).coerceAtLeast(0)
            val table = store.get("solo.table")?.let { SoloTable.restore(it, random::nextInt, shuffle(random)) }
            if (table == null || table.phase == SoloTable.Phase.REST && table.result?.over == true) {
                store.put("solo.table", null)
                return null
            }
            table.shift(hidden)
            return Game(table, store, clock).also { g -> g.restore(g.parseTrays(store.get("solo.trays"))) }
        }
    }
}
