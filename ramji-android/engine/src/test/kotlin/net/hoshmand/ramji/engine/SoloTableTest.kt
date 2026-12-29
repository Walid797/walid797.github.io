package net.hoshmand.ramji.engine

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** حرکت‌های نادرست و زمان‌بندی میز. */
class SoloTableTest {
    private fun building(): SoloTable {
        val random = Random(7)
        var seed = 0
        while (true) {
            val deck = (0..51).shuffled(Random(seed++))
            val t = SoloTable(random = { random.nextInt(it) }, shuffle = { deck }, dealer = 0)
            t.start(0)
            t.advance(SoloTable.START_DELAY)
            if (t.phase == SoloTable.Phase.BUILD && Rules.arrange(t.deal!!.all[0]).size == 5) return t
        }
    }

    @Test
    fun `wrong moves are refused and change nothing`() {
        val t = building()
        val now = t.roundAt + SoloTable.DEAL + 1000
        val mine = t.deal!!.all[0]
        val hands = Rules.arrange(mine)
        val foreign = (0..51).first { it !in mine }
        assertEquals(SoloTable.Refused.OLD, t.ready(t.round + 1, hands, now))
        assertEquals(SoloTable.Refused.BAD, t.ready(t.round, listOf(listOf(foreign, mine[0], mine[1])), now))
        assertEquals(SoloTable.Refused.BAD, t.ready(t.round, listOf(hands[0], hands[0], hands[1]), now))
        assertEquals(SoloTable.Refused.BAD, t.ready(t.round, listOf(hands[0].take(2)), now))
        assertEquals(SoloTable.Refused.FEW, t.ready(t.round, hands.take(2), now))
        assertEquals(SoloTable.Refused.LATE, t.minus(t.round, t.buildEnd + 1))
        assertEquals(SoloTable.Refused.OLD, t.next(t.round, now))
        assertNull(t.laid(0))
        assertNull(t.ready(t.round, hands, now))
        assertNotNull(t.laid(0))
        assertEquals(SoloTable.Refused.DONE, t.ready(t.round, hands, now))
        assertEquals(SoloTable.Refused.LOCKED, t.minus(t.round, now))
    }

    @Test
    fun `a silent player is played for, and the next round starts by itself`() {
        val t = building()
        t.advance(t.buildEnd + SoloTable.GRACE)
        assertEquals(SoloTable.Phase.REST, t.phase)
        assertNotNull(t.laid(0))
        val first = t.round
        t.advance(t.restEnd)
        assertEquals(first + 1, t.round)
    }

    @Test
    fun `due always leads the table forward`() {
        val t = building()
        repeat(200) {
            val at = t.due()
            assertEquals(true, t.advance(at), "nothing happened at the due time in ${t.phase}")
        }
    }
}
