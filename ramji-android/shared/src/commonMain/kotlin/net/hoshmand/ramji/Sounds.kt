package net.hoshmand.ramji

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** پخش یک فایل کوتاه صدا؛ هر سکو پیاده‌سازی خود را می‌دهد. [rate] زیر و بمی، [late] میلی‌ثانیه درنگ. */
fun interface Speaker {
    fun play(file: String, rate: Float, left: Float, right: Float, late: Long)
}

/**
 * صداهای بازی، همان ضبط‌های سایت (sfx.js): هر فایل همان چیزی است که از بلندگوی سایت بیرون می‌آید.
 * کارت‌ها هر بار نمونه‌ای دیگر با زیر و بمی کمی متفاوت است، مثل دست واقعی.
 */
class Sounds(private val store: Store, private val speaker: Speaker?) {
    /** کاربر صدا را بسته است؛ در گوشی می‌ماند. */
    var off by mutableStateOf(store.get("mute") == "1")
        private set
    /** اپ پیش چشم نیست. */
    var hidden = false
    private val last = mutableMapOf<String, Int>()

    fun toggle() {
        off = !off
        store.put("mute", if (off) "1" else null)
    }

    /** [n]: برای کارت‌ها جای نشستن (چپ یا راست)، برای win شماره دست، برای tick ثانیه. */
    fun play(name: String, late: Long = 0, n: Int = 0) {
        if (off || hidden || speaker == null) return
        val takes = TAKES[name] ?: 1
        val card = name in CARDS
        val take = when {
            takes == 1 -> 0
            name in FIXED -> n % takes
            else -> Random.nextInt(takes - 1).let { r -> last[name]?.let { if (r >= it) r + 1 else r } ?: r }
        }
        last[name] = take
        val rate = if (card) .95f + Random.nextFloat() * .11f else if (name == "win") STEPS[n.coerceIn(0, 4)] else 1f
        val volume = if (card) (.82f + Random.nextFloat() * .26f) / 1.08f else 1f
        val pan = if (name in SIDES) when (n) { 1 -> .38f; 2 -> -.38f; else -> 0f } else 0f
        val at = (pan + 1) / 2 * PI.toFloat() / 2
        speaker.play("$name${take + 1}", rate, if (pan == 0f) volume else volume * cos(at), if (pan == 0f) volume else volume * sin(at), late)
    }

    companion object {
        private val TAKES = mapOf("deal" to 7, "flip" to 4, "cut" to 2, "tick" to 2,
            "riffle" to 2, "bridge" to 3, "tap" to 2, "place" to 3, "pick" to 4)
        private val CARDS = setOf("deal", "flip", "cut", "gather", "place", "pick", "tap", "riffle", "bridge", "sort", "clear")
        private val SIDES = setOf("deal", "flip", "gather", "ready")
        private val FIXED = setOf("cut", "tick", "riffle")
        private val STEPS = listOf(1f, 9 / 8f, 5 / 4f, 3 / 2f, 5 / 3f)
        /** نام همه فایل‌ها، برای آماده کردن پیش از نخستین پخش. */
        val files = listOf(
            "deal", "flip", "cut", "gather", "ready", "owner", "win", "minus", "tick", "emoji", "message", "seat", "leave",
            "hammer", "cheer", "four", "end", "request", "timeup", "prize", "bet", "refund", "gift",
            "lose", "spread", "wave", "tap", "riffle", "bridge", "bloom", "swirl", "place", "pick", "sort", "clear", "valid", "count",
        ).flatMap { n -> List(TAKES[n] ?: 1) { "$n${it + 1}" } }
    }
}

/** کسانی که پیام و شکلکشان به شما نمی‌رسد: بی‌صداشده‌ها (فقط در همین گوشی) و مسدودشده‌های حساب. */
class Mutes(private val store: Store) {
    private var keys by mutableStateOf(store.get("mutes")?.split('\n')?.filter { it.isNotEmpty() } ?: emptyList())
    var blocked by mutableStateOf(emptyList<String>())

    private fun key(uid: String, name: String) = uid.ifEmpty { "g:" + name.replace('\n', ' ') }
    fun has(uid: String, name: String) = key(uid, name) in keys || uid.isNotEmpty() && uid in blocked
    fun toggle(uid: String, name: String) {
        val k = key(uid, name)
        keys = (if (k in keys) keys - k else keys + k).takeLast(200)
        store.put("mutes", keys.joinToString("\n"))
    }
}
