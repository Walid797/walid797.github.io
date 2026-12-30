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
data class Friend(val id: String, val name: String, val look: Int, val pic: String, val frame: Int, val level: Int, val on: Int, val code: String,
    val title: Int = 1, val points: Int = 0, val games: Int = 0, val wins: Int = 0, val hammers: Int = 0,
    /** میزش را می‌شود تماشا کرد. */
    val watch: Boolean = false,
)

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
    val requests: List<Friend>,
    val id: String = "",
    /** کد لینک دوستی. */
    val link: String = "",
    /** تا چند میلی‌ثانیه دیگر بازی آنلاین بسته است. */
    val ban: Long = 0,
    val points: Int = 0,
    val wins: Int = 0,
    val hammers: Int = 0,
    val title: Int = 1,
    /** کسانی که از آن‌ها خواسته‌ام دوست شوند. */
    val asked: List<String> = emptyList(),
    val blocked: List<String> = emptyList(),
    /** شناسه هشت‌رقمی. */
    val pid: String = "",
    /** راه‌های ورود وصل‌شده: google و دیگران. */
    val nets: List<String> = emptyList(),
    val showChairs: Boolean = false,
    /** حساب گوگل عکس دارد. */
    val linked: Boolean = false,
    /** عکسی که خودش گذاشته است. */
    val ownPhoto: Boolean = false,
    /** صاحب بازی: پنل مدیر و گزارش‌ها. */
    val owner: Boolean = false,
    val reports: Int = 0,
    /** پشتیبان درایو: null یعنی ندارد؛ وگرنه نشان کنار آن. */
    val drive: String? = null,
) {
    val online get() = friends.filter { it.on > 0 }

    companion object {
        private fun JsonObject.str(k: String) = (get(k) as? JsonPrimitive)?.takeIf { it !is JsonNull }?.content.orEmpty()
        private fun JsonObject.num(k: String) = str(k).toDoubleOrNull()?.toInt()
        private fun JsonElement?.list() = (this as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }
        private fun friend(x: JsonObject) = Friend(
            x.str("id"), x.str("name").replace("\n", " "), x.num("look") ?: 0, x.str("pic"), x.num("fr") ?: 0, x.num("lv") ?: 1, x.num("on") ?: 0, x.str("c"),
            x.num("ti") ?: 1, x.num("pts") ?: 0, x.num("gm") ?: 0, x.num("wn") ?: 0, x.num("hm") ?: 0, x.num("w") == 1,
        )

        fun of(u: JsonObject) = Live(
            coins = u.num("coin") ?: 0,
            games = u.num("gm") ?: 0,
            gift = u.num("dn") == 0,
            missions = (u["q"] as? JsonObject)?.get("d").list().map { (it.num("n") ?: 0) >= (it.num("of") ?: 1) },
            friends = u["friends"].list().map(::friend),
            invites = u["inv"].list().map(::friend),
            requests = u["reqs"].list().map(::friend),
            id = u.str("id"),
            link = u.str("link"),
            ban = u.str("ban").toDoubleOrNull()?.toLong() ?: 0,
            points = u.num("pts") ?: 0,
            wins = u.num("wn") ?: 0,
            hammers = u.num("hm") ?: 0,
            title = u.num("ti") ?: 1,
            asked = (u["out"] as? JsonArray).orEmpty().mapNotNull { (it as? JsonPrimitive)?.content },
            blocked = u["blk"].list().map { it.str("id") },
            pid = u.str("pid"),
            nets = (u["nets"] as? JsonArray).orEmpty().mapNotNull { (it as? JsonPrimitive)?.content },
            showChairs = u.num("shw") == 1,
            linked = u.num("acc") == 1,
            ownPhoto = u.num("own") == 1,
            owner = u.num("all") == 1,
            reports = u.num("rn") ?: 0,
            drive = (u["dv"] as? JsonObject)?.let { if (!it["on"].flag()) "" else if (it.str("err").isNotEmpty()) "!" else "✓" },
        )

        fun unpack(text: String?): Live? = text?.let { t -> runCatching { of(Json.parseToJsonElement(t) as JsonObject) }.getOrNull() }
    }
}

/** پاسخ یک کار حساب. [error]: خالی یعنی شد؛ login، slow، net یا کد سرور. [user]: حال تازه حساب، اگر سرور فرستاد. */
class AccountReply(val error: String, val word: String = "", val found: Found? = null, val user: JsonObject? = null)

/** کسی که با شناسه یافت شده. [relation]: self، friend، sent، asked یا new. */
data class Found(val pid: String, val name: String, val look: Int, val pic: String, val relation: String)

/** کارهای حساب (‎/g/acc). */
suspend fun accountAct(http: Http, kind: String, values: Map<String, String> = emptyMap()): AccountReply = try {
    val body = buildJsonObject { put("k", kind); for ((k, v) in values) if (kind == "look" || kind == "show") put(k, v.toInt()) else put(k, v) }.toString()
    val r = http.send("POST", "/g/acc", mapOf("content-type" to "application/json"), body)
    val v = runCatching { Json.parseToJsonElement(r.body) as? JsonObject }.getOrNull()
    fun JsonObject.str(k: String) = (get(k) as? JsonPrimitive)?.takeIf { it !is JsonNull }?.content.orEmpty()
    val got = v?.get("r")
    when {
        r.status == 401 -> AccountReply("login")
        r.status != 200 || v == null -> AccountReply(v?.str("e")?.ifEmpty { null } ?: "net")
        got is JsonObject && got.str("pid").isNotEmpty() ->
            AccountReply("", found = Found(got.str("pid"), got.str("name").replace("\n", " "), got.str("look").toIntOrNull() ?: 0, got.str("pic"), got.str("rel")), user = v["u"] as? JsonObject)
        else -> AccountReply("", word = v.str("r"), user = v["u"] as? JsonObject)
    }
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    AccountReply("net")
}
