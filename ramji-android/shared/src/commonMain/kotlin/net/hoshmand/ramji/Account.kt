package net.hoshmand.ramji

import kotlin.coroutines.cancellation.CancellationException
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** آنچه اپ از حساب لازم دارد: نام و طرح‌هایی که روی میز نشان داده می‌شود. */
data class Profile(
    val name: String,
    val look: Int,
    val level: Int,
    val pic: String = "",
    val table: Int = 1,
    val back: Int = 1,
    val chair: Int = 0,
    val frame: Int = 0,
) {
    fun pack() = listOf(look, level, table, back, chair, frame, pic, name).joinToString("\n")

    companion object {
        fun unpack(text: String?): Profile? {
            val p = text?.split('\n', limit = 8) ?: return null
            if (p.size != 8) return null
            val n = p.take(6).map { it.toIntOrNull() ?: return null }
            return Profile(name = p[7], look = n[0], level = n[1], pic = p[6], table = n[2], back = n[3], chair = n[4], frame = n[5])
        }
    }
}

/** نشست حساب با هر درخواست فرستاده می‌شود، پس بازی آنلاین هم به همان حساب حساب می‌شود. */
class SignedHttp(private val inner: Http, private val cookie: String, private val token: () -> String?) : Http {
    override suspend fun send(method: String, path: String, headers: Map<String, String>, body: String?): Reply {
        val t = token()
        return inner.send(method, path, if (t == null) headers else headers + ("Cookie" to "$cookie=$t"), body)
    }
}

/** پاسخ پنجره گوگلِ خود گوشی. */
sealed interface SignIn {
    data class Token(val idToken: String) : SignIn
    data object Cancelled : SignIn
    /** این گوشی نتوانست؛ راه مرورگر. */
    data object Unavailable : SignIn
}

interface NativeSignIn {
    suspend fun ask(clientId: String, nonce: String): SignIn
    suspend fun forget()
}

/**
 * ورود با گوگل: مرورگر گوشی باز می‌شود و یک کد یک‌بارمصرف به اپ برمی‌گردد.
 * کد تنها با رمزی که همین اپ ساخته به نشست عوض می‌شود (PKCE).
 */
object Auth {
    @OptIn(ExperimentalEncodingApi::class)
    fun base64(bytes: ByteArray): String = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT).encode(bytes)

    private fun parse(body: String) = runCatching { Json.parseToJsonElement(body) as? JsonObject }.getOrNull()
    private fun JsonObject.text(key: String) = (get(key) as? JsonPrimitive)?.takeIf { it.isString }?.content
    private fun JsonObject.int(key: String) = (get(key) as? JsonPrimitive)?.content?.toIntOrNull()

    /** نشست تازه، یا null اگر کد پذیرفته نشد یا انترنت نبود. */
    suspend fun exchange(http: Http, code: String, verifier: String): String? = try {
        val body = buildJsonObject { put("code", code); put("verifier", verifier) }.toString()
        val r = http.send("POST", "/g/app/token", mapOf("content-type" to "application/json"), body)
        if (r.status == 200) parse(r.body)?.text("t") else null
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    private val json = mapOf("content-type" to "application/json")

    /** شناسه کلاینت وب سایت و nonce یک‌بارمصرف. */
    suspend fun config(http: Http): Pair<String, String>? = try {
        val r = http.send("POST", "/g/app/google", json, "{}")
        val v = if (r.status == 200) parse(r.body) else null
        val id = v?.text("id")
        val nonce = v?.text("nonce")
        if (id != null && nonce != null) id to nonce else null
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    /** توکن گوگل را سرور می‌آزماید و نشست می‌دهد. */
    suspend fun google(http: Http, idToken: String): String? = try {
        val r = http.send("POST", "/g/app/google", json, buildJsonObject { put("idToken", idToken) }.toString())
        if (r.status == 200) parse(r.body)?.text("t") else null
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    sealed interface Fetched {
        data class Account(val profile: Profile, val live: Live, val raw: String) : Fetched
        /** سرور دیگر این نشست را نمی‌شناسد. */
        data object SignedOut : Fetched
        data object Offline : Fetched
    }

    suspend fun profile(http: Http): Fetched = try {
        val r = http.send("GET", "/g/me", emptyMap(), null)
        val v = if (r.status == 200) parse(r.body) else null
        val u = v?.get("u") as? JsonObject
        when {
            v == null -> Fetched.Offline
            u == null -> Fetched.SignedOut
            else -> Fetched.Account(
                Profile(
                    name = u.text("name").orEmpty().replace("\n", " "),
                    look = u.int("look") ?: 0,
                    level = u.int("lv") ?: 1,
                    pic = u.text("pic").orEmpty(),
                    table = u.int("tb") ?: 1,
                    back = u.int("bk") ?: 1,
                    chair = u.int("ch") ?: 0,
                    frame = u.int("fr") ?: 0,
                ),
                Live.of(u),
                u.toString(),
            )
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Fetched.Offline
    }
}
