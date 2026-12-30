package net.hoshmand.ramji.engine

/**
 * میز بازی با کامپیوتر، بدون انترنت: شما در جای ۰ و دو کامپیوتر در جاهای ۱ و ۲.
 * همان جریان engine.js است. زمان از بیرون داده می‌شود تا رفتار قابل آزمایش باشد.
 *
 * @param random عدد تصادفی از ۰ تا کمتر از ورودی
 * @param shuffle دسته ۵۲ کارت برای دور نو
 */
class SoloTable(
    private val random: (Int) -> Int,
    private val shuffle: () -> List<Int>,
    val goal: Int = 100,
    dealer: Int = random(3),
) {
    enum class Phase { LOBBY, BUILD, REST }
    enum class Kind { SHOW, HAMMER, MINUS, FOUR }
    enum class Refused { OLD, DONE, BAD, FEW, LOCKED, LATE }

    data class Laid(val hands: List<List<Int>>, val rest: List<Int>)
    /** [shown]: کارت‌های برنده هر دست، برای جدول امتیازها. */
    data class Result(val kind: Kind, val seat: Int, val points: List<Int>, val winners: List<Int>, val over: Boolean, val shown: List<List<Int>> = emptyList())

    var dealer: Int = dealer
        private set
    private var deck: List<Int> = emptyList()
    var phase = Phase.LOBBY
        private set
    var round = 0
        private set
    var game = 1
        private set
    var deal: Deal? = null
        private set
    var result: Result? = null
        private set
    /** اولین کسی که چید؛ ‎-1 یعنی هنوز هیچ‌کس. */
    var lock = -1
        private set
    var roundAt = 0L
        private set
    var buildEnd = 0L
        private set
    var showAt = 0L
        private set
    var restEnd = 0L
        private set

    private val totals = IntArray(3)
    private val negatives = IntArray(3)
    private val laid = arrayOfNulls<Laid>(3)
    private val pressedNext = BooleanArray(3)
    private val botAt = LongArray(3)
    private var startAt = 0L
    private val history = mutableListOf<Result>()

    var hammers = 0
        private set
    var fourOfAKinds = 0
        private set

    val total: List<Int> get() = totals.toList()
    /** چند بار «منفی» زده است. */
    fun negatives(seat: Int): Int = negatives[seat]
    val log: List<Result> get() = history.toList()
    fun laid(seat: Int): Laid? = laid[seat]

    fun start(now: Long) {
        check(phase == Phase.LOBBY) { "the table has already started" }
        startAt = now + START_DELAY
    }

    /** کاری که فقط با گذشت زمان می‌شود؛ true یعنی میز تغییر کرد. */
    fun advance(now: Long): Boolean {
        var changed = false
        repeat(12) {
            when (phase) {
                Phase.LOBBY -> {
                    if (startAt == 0L || now < startAt) return changed
                    begin(now)
                }
                Phase.BUILD -> {
                    val bot = BOTS.firstOrNull { laid[it] == null && now >= botAt[it] }
                    val seat = bot ?: if (now >= buildEnd + GRACE) laid.indexOfFirst { it == null } else return changed
                    lay(seat, Rules.arrange(deal!!.all[seat]), now)
                }
                Phase.REST -> {
                    val seat = (0..2).firstOrNull { !pressedNext[it] && now >= if (it == 0) restEnd else botAt[it] }
                        ?: return changed
                    pressedNext[seat] = true
                    goNext(now)
                }
            }
            changed = true
        }
        return changed
    }

    /** نزدیک‌ترین زمانی که باید [advance] صدا زده شود؛ ۰ یعنی هیچ. */
    fun due(): Long = when (phase) {
        Phase.LOBBY -> startAt
        Phase.BUILD -> (BOTS.filter { laid[it] == null }.map { botAt[it] } + (buildEnd + GRACE)).min()
        Phase.REST -> (BOTS.filter { !pressedNext[it] }.map { botAt[it] } + restEnd).min()
    }

    fun ready(round: Int, hands: List<List<Int>>, now: Long): Refused? {
        if (phase != Phase.BUILD || round != this.round) return Refused.OLD
        if (laid[0] != null) return Refused.DONE
        val mine = deal!!.all[0]
        val flat = hands.flatten()
        if (hands.size > 5 || hands.any { it.size != 3 } || flat.any { it !in mine } ||
            flat.toSet().size != flat.size || hands.any { Rules.power(it) <= 0 }
        ) return Refused.BAD
        if (hands.size < 3 && now < buildEnd - 3000) return Refused.FEW
        lay(0, hands.sortedByDescending(Rules::power), now)
        return null
    }

    fun minus(round: Int, now: Long): Refused? {
        if (phase != Phase.BUILD || round != this.round) return Refused.OLD
        if (lock >= 0) return Refused.LOCKED
        if (now > buildEnd) return Refused.LATE
        val m = Rules.minusPoints(negatives[0]++)
        showAt = now
        settle(Kind.MINUS, 0, listOf(-m, 0, 0), emptyList(), now + 2000)
        return null
    }

    fun next(round: Int, now: Long): Refused? {
        if (phase != Phase.REST || round != this.round) return Refused.OLD
        // تنها یک آدم سر میز است: وقتی «دور بعد» را می‌زند کامپیوترها معطلش نمی‌کنند
        pressedNext.fill(true)
        goNext(now)
        return null
    }

    /** برنامه بسته یا پنهان بوده است: ساعت میز به همان اندازه ایستاده بود. */
    fun shift(by: Long) {
        if (by <= 0 || phase == Phase.LOBBY && startAt == 0L) return
        if (startAt != 0L) startAt += by
        if (deal != null) {
            roundAt += by
            buildEnd += by
            showAt += by
            restEnd += by
        }
        for (i in BOTS) botAt[i] += by
    }

    /** همه حال میز در یک نوشته کوتاه، برای ادامه پس از بسته شدن برنامه. */
    fun save(): String {
        fun list(l: List<Int>) = l.joinToString(",")
        val d = deal
        val lines = mutableListOf(
            "1|$goal|$dealer|${phase.ordinal}|$round|$game|$lock|$startAt|$roundAt|$buildEnd|$showAt|$restEnd|$hammers|$fourOfAKinds",
            "${list(deck)}|${d?.dealer ?: -1}",
            "${list(total)}|${list(negatives.toList())}|${list(pressedNext.map { if (it) 1 else 0 })}|${botAt.joinToString(",")}",
            laid.joinToString("|") { l -> l?.hands?.joinToString(";") { list(it) } ?: "-" },
        )
        for (r in history) lines += "${r.kind.ordinal}|${r.seat}|${list(r.points)}|${list(r.winners)}|${if (r.over) 1 else 0}|${r.shown.joinToString(";") { list(it) }}"
        return lines.joinToString("\n")
    }

    private fun load(text: String) {
        fun ints(t: String) = if (t.isEmpty()) emptyList() else t.split(',').map { it.toInt() }
        val lines = text.split('\n')
        val h = lines[0].split('|')
        dealer = h[2].toInt()
        phase = Phase.entries[h[3].toInt()]
        round = h[4].toInt()
        game = h[5].toInt()
        lock = h[6].toInt()
        startAt = h[7].toLong()
        roundAt = h[8].toLong()
        buildEnd = h[9].toLong()
        showAt = h[10].toLong()
        restEnd = h[11].toLong()
        hammers = h[12].toInt()
        fourOfAKinds = h[13].toInt()
        val (deckText, dealtBy) = lines[1].split('|')
        deck = ints(deckText)
        deal = if (dealtBy.toInt() < 0) null else Rules.deal(dealtBy.toInt(), deck)
        val (t, n, p, b) = lines[2].split('|')
        ints(t).forEachIndexed { i, v -> totals[i] = v }
        ints(n).forEachIndexed { i, v -> negatives[i] = v }
        ints(p).forEachIndexed { i, v -> pressedNext[i] = v == 1 }
        b.split(',').forEachIndexed { i, v -> botAt[i] = v.toLong() }
        lines[3].split('|').forEachIndexed { i, v ->
            laid[i] = if (v == "-") null else {
                val hands = if (v.isEmpty()) emptyList() else v.split(';').map(::ints)
                val used = hands.flatten().toSet()
                Laid(hands, deal!!.all[i].filter { it !in used })
            }
        }
        for (line in lines.drop(4)) {
            val f = line.split('|')
            // نسخه‌های پیشین کارت‌ها را نگه نمی‌داشتند
            val shown = f.getOrNull(5)?.takeIf { it.isNotEmpty() }?.split(';')?.map(::ints).orEmpty()
            history += Result(Kind.entries[f[0].toInt()], f[1].toInt(), ints(f[2]), ints(f[3]), f[4] == "1", shown)
        }
        result = if (phase == Phase.REST) history.lastOrNull() else null
    }

    private fun begin(now: Long) {
        round++
        deck = shuffle()
        val d = Rules.deal(dealer, deck)
        deal = d
        laid.fill(null)
        pressedNext.fill(false)
        botAt.fill(0)
        lock = -1
        result = null
        startAt = 0
        roundAt = now
        if (d.four >= 0) {
            showAt = now
            settle(Kind.FOUR, d.four, List(3) { if (it == d.four) FOUR_POINTS else 0 }, emptyList(), now + DEAL + 8500)
            return
        }
        phase = Phase.BUILD
        buildEnd = now + DEAL + BUILD
        for (i in BOTS) botAt[i] = now + DEAL + 14000 + random(15000)
    }

    private fun lay(seat: Int, hands: List<List<Int>>, now: Long) {
        val flat = hands.flatten().toSet()
        laid[seat] = Laid(hands.map(Rules::tidy), deal!!.all[seat].filter { it !in flat })
        if (lock < 0) lock = seat
        // وقتی شما آماده شدید، کامپیوتر معطل نمی‌کند
        if (laid[0] != null) {
            var delay = 1100L
            for (i in BOTS) if (laid[i] == null) {
                botAt[i] = minOf(botAt[i], now + delay)
                delay += 1100
            }
        }
        if (laid.all { it != null }) show(now)
    }

    private fun show(now: Long) {
        val hands = laid.map { it!!.hands }
        val z = Rules.score(hands, deal!!.dealer)
        val count = hands.sumOf { it.size }
        showAt = now
        dealer = z.lead
        val extra = if (z.hammer >= 0) 4500 else 0
        settle(
            if (z.hammer >= 0) Kind.HAMMER else Kind.SHOW, z.hammer, z.points, z.winners,
            now + 2500 + 5 * 2900 + count * 1100 + extra,
            z.winners.mapIndexed { n, w -> hands[w].getOrNull(n).orEmpty() },
        )
    }

    private fun settle(kind: Kind, seat: Int, points: List<Int>, winners: List<Int>, seen: Long, shown: List<List<Int>> = emptyList()) {
        for (i in 0..2) totals[i] += points[i]
        if (seat == 0 && kind == Kind.HAMMER) hammers++
        if (seat == 0 && kind == Kind.FOUR) fourOfAKinds++
        val r = Result(kind, seat, points, winners, totals.max() >= goal, shown)
        history += r
        result = r
        phase = Phase.REST
        restEnd = seen + REST
        for (i in BOTS) botAt[i] = seen + 1200 + random(3500)
    }

    private fun goNext(now: Long) {
        if (!pressedNext.all { it }) return
        if (result?.over == true) {
            game++
            totals.fill(0)
            negatives.fill(0)
            history.clear()
            hammers = 0
            fourOfAKinds = 0
        }
        begin(now)
    }

    companion object {
        /** میز ذخیره‌شده را برمی‌گرداند؛ اگر نوشته خراب یا از نسخه دیگر باشد، null. */
        fun restore(text: String, random: (Int) -> Int, shuffle: () -> List<Int>): SoloTable? = runCatching {
            val h = text.substringBefore('\n').split('|')
            require(h[0] == "1")
            SoloTable(random, shuffle, h[1].toInt(), h[2].toInt()).also { it.load(text) }
        }.getOrNull()

        const val BUILD = 300_000L
        const val REST = 120_000L
        const val DEAL = 15_000L
        const val GRACE = 10_000L
        const val START_DELAY = 2_200L
        const val FOUR_POINTS = 15
        private val BOTS = 1..2
    }
}
