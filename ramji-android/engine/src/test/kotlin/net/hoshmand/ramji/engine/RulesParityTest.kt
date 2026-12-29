package net.hoshmand.ramji.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** پاسخ‌های کاتلین باید دقیقاً برابر engine.js باشد (فایل‌ها با tools/make-vectors.js ساخته می‌شوند). */
class RulesParityTest {
    private fun lines(name: String): List<List<String>> =
        javaClass.getResource("/$name")!!.readText().trim().lines().map { it.split('|') }

    private fun ints(s: String): List<Int> = if (s.isEmpty()) emptyList() else s.split(',').map(String::toInt)
    private fun hands(s: String): List<List<Int>> = if (s.isEmpty()) emptyList() else s.split(';').map(::ints)

    @Test
    fun `power and order of every three card hand`() {
        val all = lines("power.txt")
        assertEquals(22100, all.size)
        for ((cards, power, tidy) in all) {
            val h = ints(cards)
            assertEquals(power.toDouble(), Rules.power(h), "power of $cards")
            assertEquals(ints(tidy), Rules.tidy(listOf(h[2], h[0], h[1])), "order of $cards")
        }
    }

    @Test
    fun `automatic arranging`() {
        for ((cards, expected) in lines("arrange.txt"))
            assertEquals(hands(expected), Rules.arrange(ints(cards)), "arrange $cards")
    }

    @Test
    fun `four of a kind`() {
        for (line in lines("fours.txt"))
            assertEquals(ints(line.getOrElse(1) { "" }), Rules.fours(ints(line[0])), "fours ${line[0]}")
    }

    @Test
    fun `whole games against two computers`() {
        var rounds = 0
        val seen = mutableSetOf<SoloTable.Kind>()
        var table: SoloTable? = null
        var deck: List<Int> = emptyList()
        var now = 1000L
        var pending = false
        val games = lines("games.txt")
        for ((index, line) in games.withIndex()) {
            if (line[0] == "G") {
                table = SoloTable(random = { 0 }, shuffle = { deck }, goal = line[1].toInt(), dealer = line[2].toInt())
                table.start(now)
                pending = true
                continue
            }
            val t = table!!
            val (_, deckText, action, kind, points) = line
            deck = ints(deckText)
            // دور نو آغاز می‌شود: بار اول از لابی، بعد از استراحت
            now = if (pending) t.due() else t.restEnd
            pending = false
            t.advance(now)
            val id = t.round
            when (action.first()) {
                'M' -> assertNull(t.minus(id, now + 1000), "minus at line $index")
                'T' -> t.advance(t.buildEnd + SoloTable.GRACE)
                'R', 'L' -> {
                    if (action.first() == 'L') t.advance(t.roundAt + SoloTable.DEAL + 40_000)
                    assertNull(t.ready(id, hands(action.drop(1)), now + 41_000 + SoloTable.DEAL), "ready at line $index")
                    t.advance(now + 60_000 + SoloTable.DEAL)
                }
                'F' -> Unit
            }
            val res = t.result!!
            assertEquals(SoloTable.Phase.REST, t.phase, "line $index")
            assertEquals(kind, res.kind.name.lowercase(), "kind at line $index")
            assertEquals(ints(points), res.points, "points at line $index")
            assertEquals(ints(line[5]), t.total, "total at line $index")
            assertEquals(line[6].toInt(), t.dealer, "next dealer at line $index")
            assertEquals(ints(line[7]), res.winners, "winners at line $index")
            assertEquals(line[8] == "1", res.over, "end of game at line $index")
            seen += res.kind
            rounds++
        }
        println("rounds compared: $rounds, kinds: $seen")
        assertEquals(SoloTable.Kind.entries.toSet(), seen, "every kind of round is covered")
    }
}
