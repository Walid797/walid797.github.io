package net.hoshmand.ramji

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import java.net.URI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** صفحه «من»؛ عکس‌ها کنار عکس سایت گذاشته می‌شود. صفحه‌های وب این‌جا ساختگی است. */
@OptIn(ExperimentalTestApi::class)
abstract class Me {
    private val account = """{"id":"me","pid":"12345678","coin":2500,"gm":12,"pts":5000,"ti":2,"dn":9000,"q":{"d":[]},"reqs":[],"friends":[],"inv":[],
        "blk":[{"id":"z"}],"all":1,"rn":3,"dv":{"on":1},"shw":1,"acc":1,"own":0,"nets":["google"]}"""
    private val signed: MemoryStore.() -> Unit = {
        put("session", "x"); put("live", account); put("guide", "me")
        put("profile", Profile("Nadia", 5, 4, table = 4, frame = 4).pack())
    }
    private val guest: MemoryStore.() -> Unit = { put("guest", "1"); put("name", "Ali"); put("look", "3") }

    /** سرور و صفحه وب ساختگی. */
    protected class Site(var ready: Boolean = true, var online: Boolean = true) : Http {
        val asked = mutableListOf<String>()
        val scripts = mutableListOf<String>()
        var page: WebPage? = null
        var loads = 0
        var menu: String? = null
        override suspend fun send(method: String, path: String, headers: Map<String, String>, body: String?): Reply {
            asked += "$path ${body.orEmpty()}".trim()
            if (!online) error("offline")
            return if (path == "/me.json" && menu != null) Reply(200, menu!!) else if (path == "/g/acc") Reply(200, "{\"r\":\"\"}") else Reply(503, "")
        }
        fun platform(store: MemoryStore) = Platform(
            store, { 5_000L }, this, version = "1.0.0",
            load = { path -> System.getenv("RAMJI_SERVER")?.let { runCatching { URI(it + path).toURL().readBytes() }.getOrNull() } },
            photo = { Photo.Picked("data:image/jpeg;base64,AA==") },
            web = { p, _ ->
                androidx.compose.runtime.LaunchedEffect(p.url) { loads++; if (!online && !ready) p.failed() }
                p.back.run = { script, done -> scripts += script; done(ready) }
                page = p
            }, random = secure,
        )
    }

    private fun ComposeUiTest.wait(ms: Long = 1000) = repeat((ms / 100).toInt()) { mainClock.advanceTimeBy(100); Thread.sleep(2); waitForIdle() }
    private fun ComposeUiTest.tap(tag: String) { onNodeWithTag(tag).performClick(); wait(600) }
    private fun ComposeUiTest.has(tag: String) = onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
    private fun ComposeUiTest.up() { onRoot().performTouchInput { swipeUp(640f, 60f) }; wait() }

    protected fun pictures(fa: Boolean) {
        val l = if (fa) "fa" else "en"
        fun page(name: String, store: MemoryStore.() -> Unit, steps: ComposeUiTest.() -> Unit = {}) = show(fa, "$l-$name", store = store, platform = Site()::platform) { state ->
            tap("me")
            for (i in 0..40) { if (state.token == null || state.art.cached("/i/table4.webp") != null && state.art.cached("/i/hand4.webp") != null && state.art.cached("/i/frame4.webp") != null) break; Thread.sleep(50); wait(200) }
            steps()
        }
        page("me", signed)
        page("me-end", signed) { up() }
        page("me-faces", signed) { tap("faces") }
        page("me-name", signed) { tap("faces"); tap("rename") }
        page("me-guest", guest) { assertTrue(!has("myId") && !has("level") && !has("open-hist") && !has("delete") && has("open-learn") && has("signIn")) }
    }

    protected fun works() {
        val site = Site()
        show(true, "fa-me-works", store = signed, platform = site::platform) { state ->
            tap("me")
            assertTrue(site.page!!.hidden, "the web page gets ready behind")
            assertTrue(site.page!!.url.endsWith("/?app=full&lang=fa&p=acct&n=me"), site.page!!.url)
            // هر چیزی که رویش زده می‌شود همان صفحه وب آماده است
            for ((tag, page) in listOf("level" to "level", "coins" to "gifts", "quest" to "quest", "gifts" to "gifts")) {
                tap(tag)
                assertTrue(site.scripts.last().contains("ramjiOpen('$page','fa',false)"), site.scripts.last())
                assertTrue(!site.page!!.hidden && !has("me"))
                runOnIdle { site.page!!.command("acct") }
                wait(300)
                assertTrue(site.page!!.hidden && has("me"))
            }
            up()
            for (page in listOf("hist", "learn", "blk", "panel", "reps", "cloud")) {
                tap("open-$page")
                assertTrue(site.scripts.last().contains("'$page'"))
                runOnIdle { state.closePage() }
                wait(300)
                up()
            }
            assertEquals(1, site.loads, "one web page for all of them")
            // کارهای خود صفحه
            onRoot().performTouchInput { swipeDown(100f, 780f) }
            wait()
            tap("rename")
            onNodeWithTag("newName").performTextReplacement("Nadia Jan")
            tap("saveName")
            assertTrue(site.asked.any { it == """/g/acc {"k":"name","x":"Nadia Jan"}""" }, "${site.asked}")
            assertEquals(Strings(true).saved, state.note)
            assertTrue(!has("newName"))
            tap("faces")
            tap("photo")
            assertTrue(site.asked.last().startsWith("""/g/acc {"k":"photo","x":"data:image/jpeg"""))
            tap("look7")
            assertTrue(site.asked.any { it == """/g/acc {"k":"look","x":7}""" }, "${site.asked}")
            assertTrue(!has("look7"))
            tap("sound")
            assertTrue(state.sounds.off)
            assertTrue(!state.bigCards)
            tap("cards-large")
            assertTrue(state.bigCards)
            tap("cards-small")
            assertTrue(!state.bigCards)
            tap("chairs")
            assertTrue(site.asked.any { it == """/g/acc {"k":"show","x":0}""" })
            tap("lang-en")
            assertTrue(!state.fa)
            tap("level")
            assertTrue(site.scripts.last().contains("ramjiOpen('level','en',true)"))
            runOnIdle { state.closePage() }
            wait(300)
            up()
            tap("delete")
            assertTrue(site.asked.none { "delete" in it }, "deleting needs a second tap")
            tap("delete")
            assertTrue(site.asked.any { "\"k\":\"delete\"" in it }, "${site.asked.takeLast(3)} note=${state.note}")
            assertNull(state.token)
            assertEquals(Strings(false).accountGone, state.note)
        }
        // نخستین بار و بی انترنت: پیام و دوباره؛ پس از وصل شدن باز می‌شود
        val far = Site(ready = false, online = false)
        show(true, "fa-me-offline", store = signed, platform = far::platform) { state ->
            tap("me")
            tap("level")
            wait(3000)
            assertTrue(has("retry"))
            far.ready = true; far.online = true
            tap("retry")
            wait(1000)
            assertTrue(!has("retry") && !far.page!!.hidden)
            runOnIdle { state.closePage() }
        }
        // از منو باز شده به منو برمی‌گردد
        val quests: MemoryStore.() -> Unit = { signed(); put("live", account.replace("\"d\":[]", "\"d\":[{\"n\":0,\"of\":2}]")) }
        show(false, "en-me-menu", store = quests, platform = Site()::platform) { state ->
            tap("missions")
            assertEquals("quest", state.me)
            runOnIdle { state.command("acct") }
            wait(300)
            assertNull(state.me)
        }
        // سطر نو از سرور، بی اپ تازه؛ و بی انترنت همان می‌ماند
        val fresh = Site().apply { menu = """{"links":[{"page":"rules","icon":"M4 4h16","en":"Rules","fa":"قانون‌ها"},{"page":"../x","icon":"M0 0","en":"bad","fa":"bad"}]}""" }
        lateinit var kept: MemoryStore
        show(false, "en-me-fresh", store = guest, platform = { kept = it; fresh.platform(it) }) { state ->
            tap("me")
            assertEquals(listOf("rules"), state.links.map { it.page })
            tap("open-rules")
            assertTrue(fresh.scripts.last().contains("'rules'"))
        }
        assertNotNull(kept.get("me.links"))
        assertEquals("rules", AppState(Site(online = false).platform(kept)).links.single().page)
        assertEquals(listOf("hist", "learn", "blk", "panel", "reps", "cloud"), MeLink.unpack(MeLink.FIRST)!!.map { it.page })
    }
}

class PersianMeTest : Me() { @Test fun `the me page like the website`() = pictures(true) }
class EnglishMeTest : Me() { @Test fun `the me page like the website`() = pictures(false) }
class MeWorksTest : Me() { @Test fun `everything on the me page works`() = works() }
