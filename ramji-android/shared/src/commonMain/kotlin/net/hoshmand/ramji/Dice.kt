package net.hoshmand.ramji

import kotlin.random.Random

/**
 * تصادف امن گوشی برای بُر زدن. تصادف ساده از یک عدد ۶۴ بیتی آغاز می‌شود، پس تنها بخش کوچکی از
 * ۵۲! (نزدیک ۸×۱۰^۶۷) چینش ممکن را می‌سازد؛ این از [bytes] هر بار بایت تازه می‌گیرد و همه چینش‌ها ممکن و هم‌شانس است.
 */
internal class Dice(private val bytes: (Int) -> ByteArray) : Random() {
    override fun nextBits(bitCount: Int): Int {
        if (bitCount == 0) return 0
        val u = bytes(4).fold(0) { a, b -> a shl 8 or (b.toInt() and 255) }
        return u ushr (32 - bitCount)
    }
}
