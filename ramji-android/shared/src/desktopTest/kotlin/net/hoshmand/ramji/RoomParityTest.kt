package net.hoshmand.ramji

import java.security.MessageDigest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

/** میز گوشی میزبان، قدم به قدم برابر engine.js سایت (tools/make-room.js): همان کارت‌ها، همان جواب‌ها، همان دید هر نفر. */
class RoomParityTest {
    private fun canon(v: JsonElement): String = when (v) {
        is JsonArray -> v.joinToString(",", "[", "]", transform = ::canon)
        is JsonObject -> v.entries.sortedBy { it.key }.joinToString(",", "{", "}") { "\"${it.key}\":" + canon(it.value) }
        else -> v.toString()
    }

    /** همان عددهای «تصادفی» که اسکریپت به سایت داده است. */
    private class Dice(var x: Int) {
        fun next(n: Int): Int {
            x = x xor (x shl 13); x = x xor (x ushr 17); x = x xor (x shl 5)
            return (x.toUInt() % n.toUInt()).toInt()
        }
    }

    @Test fun `every step of fourteen tables`() {
        val names = listOf("Ali", "سارا", "Parwiz <b>")
        var room: NearRoom? = null
        var step = 0
        var kept = 0
        for (line in javaClass.getResource("/room.txt")!!.readText().trim().lines()) {
            val o = Json.parseToJsonElement(line).jsonObject
            val kind = o["k"].text()
            if (kind == "new") { val dice = Dice(o["seed"].int()!!); room = NearRoom(dice::next, "abcdefgh"); continue }
            step++
            var r = room!!
            val now = o["now"].long()!!
            val on = o["on"].ints().map { it != 0 }
            val i = o["i"].int() ?: 0
            val answer = when (kind) {
                "sit" -> {
                    if (o["c"].flag()) r.clear(i)
                    r.sit(i, Sitter(cleanName(names[i]), i * 3, level = i + 1, frame = i, chair = i + 1, table = i + 2, back = 3 - i, title = 1))
                    if (o["s"].flag()) r.seated(now)
                    ""
                }
                "act" -> r.act(i, o["a"].text()!!, o["d"]!!.jsonObject, now)
                "time" -> { val a = r.watch(on, now); val b = r.advance(now); if (a || b) "1" else "" }
                "shift" -> { r.shift(o["d"].long()!!); "" }
                "wake" -> { r.wake(now); "" }
                else -> error(line)
            }
            assertEquals(o["ret"].text(), answer, "step $step: $line")
            assertEquals(o["due"].long(), r.due(), "due, step $step: $line")
            fun views(r: NearRoom) = listOf(Seen(), Seen(r.game, maxOf(0, r.logged - 2), maxOf(0, r.lastEvent - 1)), Seen(r.game - 1, 3, 0)).mapIndexed { n, s -> canon(r.view(n, now, s, on)) }.joinToString("\n")
            val seen = views(r)
            val hash = MessageDigest.getInstance("SHA-256").digest(seen.toByteArray()).joinToString("") { "%02x".format(it) }.take(20)
            assertEquals(o["v"].text(), hash, "step $step: $line\n$seen")
            // گوشی میزبان بسته و باز شود: همان میز
            val back = NearRoom.restore(Json.parseToJsonElement(r.save().toString()).jsonObject) { 0 }
            assertEquals(seen, views(back!!), "saved, step $step"); kept++
        }
        println("$step steps, $kept saved tables")
    }
}
