package net.hoshmand.ramji

import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.assertIsNotEnabled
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
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image

private val quiet = object : Http {
    override suspend fun send(method: String, path: String, headers: Map<String, String>, body: String?): Reply = error("no network")
}

@OptIn(ExperimentalTestApi::class)
internal fun show(fa: Boolean, name: String, w: Int = 412, h: Int = 800, store: MemoryStore.() -> Unit = {}, platform: (MemoryStore) -> Platform = { Platform(it, { 5_000L }, quiet) }, steps: androidx.compose.ui.test.ComposeUiTest.(AppState) -> Unit = {}) = runDesktopComposeUiTest(w, h) {
    val state = AppState(platform(MemoryStore().apply { put("lang", if (fa) "fa" else "en"); put("look", "9"); store() }))
    mainClock.autoAdvance = false
    setContent { CompositionLocalProvider(LocalDensity provides Density(1f)) { Box(Modifier.size(w.dp, h.dp)) { App(state) } } }
    fun pass() = repeat(5) { mainClock.advanceTimeBy(200); waitForIdle() }
    pass()
    steps(state)
    pass()
    File("build/shots").mkdirs()
    File("build/shots/menu-$name.png").writeBytes(Image.makeFromBitmap(onRoot().captureToImage().asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)!!.bytes)
}

/** ورود و منو در اندازه‌های گوناگون گوشی؛ عکس‌ها کنار عکس سایت گذاشته می‌شود. */
@OptIn(ExperimentalTestApi::class)
class MenuTest {
    private val account = """{"coin":12500,"gm":3,"dn":%d,"q":{"d":[{"n":1,"of":1},{"n":0,"of":2},{"n":0,"of":1}]},"reqs":[{"id":"r"}],
        "friends":[{"id":"a","name":"Sara","look":3,"on":1,"lv":3},{"id":"b","name":"Omid","look":6,"on":0,"lv":2}],"inv":[]}"""

    @Test
    fun `the pages of the website menu`() {
        for (fa in listOf(true, false)) {
            val l = if (fa) "fa" else "en"
            show(fa, "$l-login")
            show(fa, "$l-guest", store = { put("guest", "1"); put("name", if (fa) "مهمان ۵۲۵" else "Guest 587") }) { state ->
                assertTrue(state.fresh && onAllNodesWithTag("navFriends").fetchSemanticsNodes().isEmpty())
                onNodeWithTag("near").performClick()
                mainClock.advanceTimeBy(100)
                assertEquals(Strings(fa).soon, state.note)
                mainClock.advanceTimeBy(6_000)
                assertEquals(null, state.note, "the message goes away")
            }
        }
        val signed: MemoryStore.() -> Unit = {
            put("session", "x"); put("live", account.format(500))
            put("profile", Profile("Nadia", 5, 4, frame = 0).pack())
        }
        show(true, "fa-account", store = signed) { state ->
            onNodeWithTag("friend-a").performClick()
            mainClock.advanceTimeBy(300)
            assertEquals(listOf("a"), state.picks)
        }
        show(false, "en-gift", store = { signed(); put("live", account.format(0).replace("\"on\":1", "\"on\":0")) })
        show(true, "fa-small", 360, 640, store = { put("guest", "1"); put("name", "علی") })
    }
}
