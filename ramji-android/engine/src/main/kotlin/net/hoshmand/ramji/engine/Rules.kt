package net.hoshmand.ramji.engine

/**
 * قانون‌های رامجی، انتقال دقیق از engine.js (سایت و سرور). هر تغییر قانون باید در هر دو جا بیاید؛
 * RulesParityTest برابری آن‌ها را می‌سنجد.
 *
 * کارت یک عدد ۰ تا ۵۱ است: خال = تقسیم بر ۱۳، ارزش = باقیمانده + ۲ (آس = ۱۴).
 */
object Rules {
    fun suit(card: Int): Int = card / 13
    fun value(card: Int): Int = card % 13 + 2
    fun nextSeat(seat: Int): Int = (seat + 1) % 3

    /** قدرت سه کارت؛ صفر یعنی ترکیب معتبر نیست. */
    fun power(hand: List<Int>): Double {
        require(hand.size == 3) { "a hand has three cards" }
        val r = hand.map(::value).sortedDescending()
        val same = suit(hand[0]) == suit(hand[1]) && suit(hand[1]) == suit(hand[2])
        val run = r[0] - r[1] == 1 && r[1] - r[2] == 1
        val vand = r[0] == 14 && r[1] == 3 && r[2] == 2
        val ramji = r[0] == 5 && r[1] == 3 && r[2] == 2
        return when {
            r[0] == r[2] -> 60000.0 + r[0]
            same && (ramji || run || vand) -> 50000.0 + if (ramji) 20.0 else if (vand) 13.5 else r[0].toDouble()
            ramji -> 40000.0
            run -> 30000.0 + r[0]
            vand -> 30013.5
            same -> 20000.0 + r[0] * 225 + r[1] * 15 + r[2]
            r[0] == r[1] || r[1] == r[2] -> 10000.0 + r[1] * 15 + if (r[0] == r[1]) r[2] else r[0]
            else -> 0.0
        }
    }

    /** در دست مساوی آخرین کسی که بازی کرده می‌برد؛ اگر هیچ‌کس دستی ندارد، نفر آخر نوبت. */
    fun winner(power: DoubleArray, order: IntArray): Int {
        var w = -1
        for (p in order) if (power[p] > 0 && (w < 0 || power[p] >= power[w])) w = p
        return if (w < 0) order[2] else w
    }

    fun minusPoints(before: Int): Int = intArrayOf(3, 5, 7)[minOf(before, 2)]

    /** ترتیب نمایش از چپ به راست: جفت اول، سپس بزرگ به کوچک؛ در ۳ ۲ A آس آخر می‌آید. */
    fun tidy(hand: List<Int>): List<Int> {
        val low = hand.size == 3 && listOf(14, 3, 2).all { v -> hand.any { value(it) == v } }
        fun weight(c: Int) = if (low && value(c) == 14) 1 else value(c)
        fun count(c: Int) = hand.count { value(it) == value(c) }
        return hand.sortedWith(compareByDescending<Int> { count(it) }.thenByDescending { weight(it) }.thenBy { suit(it) })
    }

    /** بهترین دست‌ها یکی پس از دیگری، تا پنج دست. */
    fun arrange(cards: List<Int>): List<List<Int>> {
        val left = cards.toMutableList()
        val hands = mutableListOf<List<Int>>()
        repeat(5) {
            var best: List<Int>? = null
            var bestPower = 0.0
            for (i in left.indices) for (j in i + 1 until left.size) for (k in j + 1 until left.size) {
                val h = listOf(left[i], left[j], left[k])
                val p = power(h)
                if (p > bestPower) {
                    bestPower = p
                    best = h
                }
            }
            val found = best ?: return hands
            hands += tidy(found)
            left.removeAll(found.toSet())
        }
        return hands
    }

    /** چهاروالی: هر چهار کارت ۴، یا هر چهار کارت دو نمره دیگر. کارت‌های آن برمی‌گردد؛ خالی یعنی نیست. */
    fun fours(cards: List<Int>): List<Int> {
        val whole = (14 downTo 2).filter { v -> cards.count { value(it) == v } == 4 }
        val used = when {
            4 in whole -> listOf(4)
            whole.size > 1 -> whole.take(2)
            else -> emptyList()
        }
        return used.flatMap { v -> cards.filter { value(it) == v }.sortedBy(::suit) }
    }

    /** اگر دو نفر با هم داشته باشند: اول دارنده چهار کارت ۴، بعد کسی که زودتر کارت گرفته. ‎-1 یعنی هیچ‌کس. */
    fun fourOf(all: List<List<Int>>, dealer: Int): Int {
        val order = (1..3).map { (dealer + it) % 3 }
        val found = all.map(::fours)
        return order.firstOrNull { found[it].size == 4 } ?: order.firstOrNull { found[it].isNotEmpty() } ?: -1
    }

    /** پخش از یک دسته برزده: کارت اول «میدان» است. */
    fun deal(dealer: Int, deck: List<Int>): Deal {
        require(deck.size == 52 && deck.toSet().size == 52) { "a full deck is needed" }
        val field = deck[0]
        val got = List(3) { mutableListOf<Int>() }
        for (i in 1 until 52) got[(nextSeat(dealer) + i - 1) % 3] += deck[i]
        val key = suit(field) * 13 + if (value(field) == 2) 12 else 0
        val owner = got.indexOfFirst { key in it }
        val all = got.mapIndexed { i, g -> if (i == owner) g + field else g.toList() }
        return Deal(dealer, field, got, all, owner, key, fourOf(all, dealer))
    }

    /** نتیجه کامل پنج دست. */
    fun score(hands: List<List<List<Int>>>, dealer: Int): Score {
        val got = IntArray(3)
        val winners = mutableListOf<Int>()
        var lead = nextSeat(dealer)
        for (n in 0 until 5) {
            val pw = DoubleArray(3) { p -> hands[p].getOrNull(n)?.let(::power) ?: -1.0 }
            lead = winner(pw, IntArray(3) { (lead + it) % 3 })
            got[lead] += n + 1
            winners += lead
        }
        val hammer = got.indexOf(15)
        if (hammer >= 0) got[hammer] = 20
        return Score(got.toList(), winners, lead, hammer)
    }

    val LEVELS = intArrayOf(0, 300, 1200, 4000, 12000, 30000)
    fun level(points: Int): Int = LEVELS.count { points >= it }.coerceIn(1, LEVELS.size)

    /** رتبه هر جا: ۰ اول است؛ مساوی‌ها رتبه برابر دارند. */
    fun place(totals: List<Int>): List<Int> = totals.map { x -> totals.count { it > x } }
}

data class Deal(
    val dealer: Int,
    val field: Int,
    val got: List<List<Int>>,
    val all: List<List<Int>>,
    val owner: Int,
    val key: Int,
    val four: Int,
)

data class Score(val points: List<Int>, val winners: List<Int>, val lead: Int, val hammer: Int)
