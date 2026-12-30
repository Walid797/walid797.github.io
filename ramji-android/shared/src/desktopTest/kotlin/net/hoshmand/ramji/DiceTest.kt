package net.hoshmand.ramji

import java.security.SecureRandom
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** تصادف امن برای همه آزمون‌هایی که بازی با کمپیوتر را باز می‌کنند. */
internal val secure: (Int) -> ByteArray = { n -> ByteArray(n).also { SecureRandom().nextBytes(it) } }

/** بُر زدن: همه ۵۲ کارت، هر کارت در هر جا هم‌شانس، و هیچ چینشی دوباره نمی‌آید. */
class DiceTest {
    @Test fun `every card is equally likely in every place`() {
        val dice = Dice(secure)
        val n = 52_000
        val at = Array(52) { IntArray(52) }
        val seen = HashSet<List<Int>>()
        repeat(n) {
            val deck = (0..51).shuffled(dice)
            assertEquals(52, deck.toSet().size)
            assertTrue(seen.add(deck), "the same order came twice")
            deck.forEachIndexed { place, card -> at[place][card]++ }
        }
        // خی‌دو با ۵۱×۵۱ درجه آزادی: میانگین ۲۶۰۱، انحراف ۷۲
        val chi = at.sumOf { row -> row.sumOf { (it - 1000.0) * (it - 1000.0) / 1000 } }
        println("chi square $chi")
        assertTrue(abs(chi - 2601) < 6 * 73, "chi square $chi")
    }

    @Test fun `it takes every bit from the phone`() {
        val dice = Dice { n -> ByteArray(n) { (0xF0 + it).toByte() } }
        assertEquals(0xF0F1F2F3.toInt(), dice.nextBits(32))
        assertEquals(0xF0F1, dice.nextBits(16))
        assertEquals(1, dice.nextBits(1))
        assertEquals(0, dice.nextBits(0))
    }
}
