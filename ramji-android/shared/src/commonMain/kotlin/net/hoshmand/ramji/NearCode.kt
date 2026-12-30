package net.hoshmand.ramji

import kotlin.io.encoding.Base64

/*
 * کد کوتاه QR برای وصل شدن بی سرور: تنها چیزهای لازم مشخصات اتصال، تا کد درشت و خوانا بماند.
 * نویسه به نویسه مثل near.js سایت است، پس گوشی سایت و گوشی اپ کد هم را می‌خوانند.
 */
internal val BYTES = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT_OPTIONAL)

/** @param kind «o» کد میزبان و «a» کد مهمان. [places]: نشانی و درگاه گوشی روی هات‌سپات. */
internal class NearCode(val kind: Char, val id: String, val user: String, val word: String, val print: String, val places: List<Pair<String, Int>>) {
    override fun toString() = listOf("RL1", "$kind", id, user, word, print, places.joinToString(",") { (a, p) -> "$a~$p" }).joinToString("|")

    /** مشخصات اتصال (SDP)، دوباره ساخته‌شده. */
    fun sdp(withPlaces: Boolean): String = (
        listOf(
            "v=0", "o=- 1 2 IN IP4 127.0.0.1", "s=-", "t=0 0", "a=group:BUNDLE 0", "m=application 9 UDP/DTLS/SCTP webrtc-datachannel", "c=IN IP4 0.0.0.0",
            "a=ice-ufrag:$user", "a=ice-pwd:$word",
            "a=fingerprint:sha-256 " + BYTES.decode(print).joinToString(":") { (it.toInt() and 255).toString(16).padStart(2, '0').uppercase() },
            "a=setup:" + if (kind == 'o') "actpass" else "active", "a=mid:0", "a=sctp-port:5000", "a=max-message-size:262144",
        ) + (if (withPlaces) lines().map { "a=$it" } else emptyList()) + ""
        ).joinToString("\r\n")

    fun lines() = places.mapIndexed { i, (a, p) -> "candidate:${i + 1} 1 udp ${2122260223L - i * 1000} $a $p typ host" }

    /** نشانی‌های عددی، برای وصل دوباره. */
    val numbers get() = places.map { it.first }.filter(NUMBER::containsMatchIn)

    companion object {
        private val NUMBER = Regex("^\\d+\\.")
        private val HOME = Regex("^(192\\.168|172\\.|10\\.)")
        private val PLACE = Regex("^[A-Za-z0-9_.:-]{3,64}$")
        private val ID = Regex("^[A-Za-z0-9_]{4}$")
        private val USER = Regex("^[A-Za-z0-9_+/=-]{4,256}$")
        private val WORD = Regex("^[A-Za-z0-9_+/=-]{22,256}$")
        private val PRINT = Regex("^[A-Za-z0-9_-]{43}$")
        private val CANDIDATE = Regex("a=candidate:\\S+ 1 udp \\d+ (\\S+) (\\d+) typ host", RegexOption.IGNORE_CASE)

        private fun rank(a: String) = if (NUMBER.containsMatchIn(a)) (if (HOME.containsMatchIn(a)) 0 else 1) else if (a.endsWith(".local")) 2 else 3

        /** از مشخصاتی که کتابخانه ساخته است. */
        fun of(sdp: String, kind: Char, id: String): NearCode {
            fun find(r: String) = Regex(r, RegexOption.IGNORE_CASE).find(sdp)?.groupValues?.get(1).orEmpty()
            val print = find("a=fingerprint:sha-256 ([0-9A-F:]+)").split(':').map { it.toInt(16).toByte() }.toByteArray()
            val places = CANDIDATE.findAll(sdp).map { it.groupValues[1] to it.groupValues[2].toInt() }.filter { (a, _) -> !a.startsWith("127.") && a != "::1" }.distinct().sortedBy { rank(it.first) }.take(5).toList()
            return NearCode(kind, id, find("a=ice-ufrag:(\\S+)"), find("a=ice-pwd:(\\S+)"), BYTES.encode(print), places)
        }

        fun parse(text: String): NearCode? {
            val p = text.split('|')
            if (p.size != 7 || p[0] != "RL1" || p[1] != "o" && p[1] != "a" || !ID.matches(p[2]) || !USER.matches(p[3]) || !WORD.matches(p[4]) || !PRINT.matches(p[5])) return null
            val places = p[6].split(',').mapNotNull { x ->
                val at = x.split('~')
                val port = at.getOrNull(1)?.toIntOrNull()?.takeIf { it in 1..65535 }
                if (port != null && PLACE.matches(at[0])) at[0] to port else null
            }
            return NearCode(p[1][0], p[2], p[3], p[4], p[5], places)
        }
    }
}
