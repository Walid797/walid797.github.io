package net.hoshmand.ramji

import kotlin.coroutines.cancellation.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** یک دوست، چنان که سرور می‌فرستد. on: صفر آفلاین، ۱ آنلاین، ۲ سر میز. */
data class Friend(val id: String, val name: String, val look: Int, val pic: String, val frame: Int, val level: Int, val on: Int, val code: String)

/** چیزهای زنده حساب که منو نشان می‌دهد (سکه، جایزه امروز، ماموریت‌ها، دوستان و دعوت‌ها). */
data class Live(
    val coins: Int,
    val games: Int,
    /** جایزه امروز آماده است. */
    val gift: Boolean,
    /** ماموریت‌های امروز: کدام انجام شده. */
    val missions: List<Boolean>,
    val friends: List<Friend>,
    val invites: List<Friend>,
    val requests: Int,
) {
    val online get() = friends.filter { it.on > 0 }

    companion object {
        private fun JsonObject.str(k: String) = (get(k) as? JsonPrimitive)?.takeIf { it !is JsonNull }?.content.orEmpty()
        private fun JsonObject.num(k: String) = str(k).toDoubleOrNull()?.toInt()
        private fun JsonElement?.list() = (this as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }
        private fun friend(x: JsonObject) = Friend(
            x.str("id"), x.str("name").replace("\n", " "), x.num("look") ?: 0, x.str("pic"), x.num("fr") ?: 0, x.num("lv") ?: 1, x.num("on") ?: 0, x.str("c"),
        )

        fun of(u: JsonObject) = Live(
            coins = u.num("coin") ?: 0,
            games = u.num("gm") ?: 0,
            gift = u.num("dn") == 0,
            missions = (u["q"] as? JsonObject)?.get("d").list().map { (it.num("n") ?: 0) >= (it.num("of") ?: 1) },
            friends = u["friends"].list().map(::friend),
            invites = u["inv"].list().map(::friend),
            requests = u["reqs"].list().size,
        )

        fun unpack(text: String?): Live? = text?.let { t -> runCatching { of(Json.parseToJsonElement(t) as JsonObject) }.getOrNull() }
    }
}

/** کارهای حساب (‎/g/acc)؛ پاسخ سرور، "net" برای قطعی. */
suspend fun accountAct(http: Http, kind: String, vararg values: Pair<String, String>): String = try {
    val body = buildJsonObject { put("k", kind); for ((k, v) in values) put(k, v) }.toString()
    val r = http.send("POST", "/g/acc", mapOf("content-type" to "application/json"), body)
    val v = runCatching { Json.parseToJsonElement(r.body) as? JsonObject }.getOrNull()
    if (r.status == 200) (v?.get("r") as? JsonPrimitive)?.content.orEmpty() else "net"
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    "net"
}
