package net.hoshmand.ramji

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import java.security.MessageDigest
import java.security.SecureRandom
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image

/**
 * ورود، صفحه «من» و میز با حساب، روی سرور محلی با گوگل ساختگی.
 * با RAMJI_AUTH (نشانی سرور) و RAMJI_DB (پایگاه آن) روشن می‌شود.
 */
@OptIn(ExperimentalTestApi::class)
class AccountTest {
    /** کاری که مرورگر گوشی می‌کند: دنبال کردن ورود تا لینک برگشت به اپ. */
    private fun browser(start: String): String {
        var url = start
        val jar = mutableMapOf<String, String>()
        repeat(5) {
            val c = URI(url).toURL().openConnection() as HttpURLConnection
            c.instanceFollowRedirects = false
            if (jar.isNotEmpty()) c.setRequestProperty("Cookie", jar.entries.joinToString("; ") { "${it.key}=${it.value}" })
            val status = c.responseCode
            c.headerFields["Set-Cookie"]?.forEach { line -> line.substringBefore(';').let { jar[it.substringBefore('=')] = it.substringAfter('=') } }
            if (status == 302) url = URI(url).resolve(c.getHeaderField("Location")).toString()
            else return Regex("net\\.hoshmand\\.ramji://auth\\?[\\w=-]+").find(c.inputStream.readBytes().decodeToString())!!.value
        }
        error("too many redirects")
    }

    @Test
    fun `sign in, the me page and a table with the account`() {
        val base = System.getenv("RAMJI_AUTH") ?: return println("RAMJI_AUTH is not set: account test skipped")
        val db = System.getenv("RAMJI_DB")!!
        val pages = mutableListOf<WebPage>()
        var opened = ""
        var nativeToo = false
        val google = object : NativeSignIn {
            override suspend fun ask(clientId: String, nonce: String): SignIn {
                if (!nativeToo) return SignIn.Unavailable
                val body = URI("http://localhost:3102/idtoken?aud=$clientId&nonce=$nonce").toURL().readText()
                return SignIn.Token(body.substringAfter("\"t\":\"").substringBefore('"'))
            }
            override suspend fun forget() {}
        }
        val state = AppState(
            Platform(
                MemoryStore().apply { put("lang", "fa") }, System::currentTimeMillis, LocalHttp(base),
                web = { page, _ -> pages.add(page) },
                browse = { opened = it },
                random = { n -> ByteArray(n).also { SecureRandom().nextBytes(it) } },
                sha256 = { MessageDigest.getInstance("SHA-256").digest(it) },
                load = { path -> runCatching { URI(base + path).toURL().readBytes() }.getOrNull() },
                google = google,
                cookie = "rs",
            ),
        )
        runComposeUiTest(testTimeout = 10.minutes) {
            mainClock.autoAdvance = false
            fun pass(ms: Long = 100) {
                mainClock.advanceTimeBy(ms, ignoreFrameDuration = true)
                Thread.sleep(20)
                waitForIdle()
            }
            fun until(what: String, done: () -> Boolean) {
                val end = System.currentTimeMillis() + 60_000
                while (!done()) {
                    assertTrue(System.currentTimeMillis() < end, "waited too long: $what")
                    pass()
                }
            }
            fun has(tag: String) = onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
            fun tap(tag: String) {
                onNodeWithTag(tag).performClick()
                repeat(4) { pass() }
            }
            fun shot(name: String) {
                Zoom.now = 1f
                repeat(5) { pass(200) }
                File("build/shots").mkdirs()
                File("build/shots/account-$name.png").writeBytes(Image.makeFromBitmap(onRoot().captureToImage().asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)!!.bytes)
                Zoom.now = Zoom.SMALL
                repeat(3) { mainClock.advanceTimeByFrame(); waitForIdle() }
            }
            fun signIn() {
                tap("signIn")
                until("the browser is asked") { opened.isNotEmpty() }
                assertTrue(opened.startsWith("https://ramji.hoshmand.net/g/auth/google?app="), opened)
                val link = browser(base + opened.removePrefix("https://ramji.hoshmand.net"))
                runOnIdle { state.openLink(link) }
                until("signed in") { state.token != null && state.profile != null }
            }

            setContent { Small { App(state) } }
            pass(500)
            shot("sign-in")
            signIn()
            assertEquals("Nadia", state.profile?.name)
            nativeToo = true
            shot("home")
            tap("me")
            until("the me page") { pages.isNotEmpty() }
            assertTrue(pages.last().url.endsWith("/?app=full&lang=fa&p=acct"), pages.last().url)
            assertTrue(pages.last().cookie.startsWith("rs=${state.token};"))

            // خروج از داخل صفحه
            runOnIdle { pages.last().command("signout") }
            until("signed out") { state.token == null && has("signIn") }
            assertNull(state.profile)
            // ورود داخلی گوشی: توکن امضاشده گوگل ساختگی، بی مرورگر
            opened = ""
            tap("signIn")
            until("signed in inside the app") { state.token != null && state.profile != null }
            assertEquals("", opened)
            assertEquals("Nadia", state.profile?.name)

            // لیول ۴ می‌شود؛ طرح‌های تازه باید روی میز اپ بیایند
            val sql = "const{DatabaseSync}=require('node:sqlite');const d=new DatabaseSync(process.argv[1]);d.exec('PRAGMA busy_timeout=3000');d.exec('UPDATE users SET pts=5000')"
            assertEquals(0, ProcessBuilder("node", "--no-warnings", "-e", sql, db).inheritIO().start().waitFor())
            tap("me")
            runOnIdle { pages.last().command("menu") }
            until("the new level") { state.profile?.level == 4 }
            assertEquals(4, state.profile?.table)

            tap("friends")
            shot("friends")
            assertTrue(onAllNodesWithTag("account", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
            tap("newTable")
            until("the table opens") { (state.game as? Online)?.view?.seats?.get(0) != null }
            val game = state.game as Online
            assertEquals("Nadia", game.view.seats[0]?.name)
            assertEquals(4, game.view.seats[0]?.chair)
            assertEquals(4, game.view.table)
            tap("bot1")
            tap("bot2")
            until("cards are dealt") { game.view.stage == Stage.BUILD && game.view.cards.isNotEmpty() }
            until("the designs arrive") { listOf("/i/tall4.webp", "/i/chair4.webp", "/i/back4.webp", "/i/frame4.webp").all { state.art.cached(it) != null } }
            repeat(30) { pass(200) }
            shot("table")
            assertNotNull(state.token)
        }
    }
}
