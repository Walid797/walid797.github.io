package net.hoshmand.ramji

import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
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

/** عرض گوشی در آزمایش‌ها. هر کلاس فرایند خودش را دارد. */
internal var screenWidth by androidx.compose.runtime.mutableStateOf(412)

/** نوشته‌های خراب صفحه: کلمه‌ای که از میان شکسته، نوشته‌ای که بریده شده یا از کنار صفحه بیرون زده. */
@OptIn(ExperimentalTestApi::class)
internal fun androidx.compose.ui.test.ComposeUiTest.badTexts(w: Int): List<String> =
    onAllNodes(androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult), useUnmergedTree = true).fetchSemanticsNodes().mapNotNull { node ->
        val found = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        node.config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult].action?.invoke(found)
        val r = found.firstOrNull() ?: return@mapNotNull null
        // نوشته بزرگ چکش از بیرون صفحه می‌آید؛ حرکت است نه خرابی
        if (generateSequence(node) { it.parent }.any { it.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.TestTag) == "slam" }) return@mapNotNull null
        val text = r.layoutInput.text.text
        val split = (0 until r.lineCount - 1).any { val e = r.getLineEnd(it); e in 1 until text.length && text[e - 1].isLetterOrDigit() && text[e].isLetterOrDigit() }
        // پهنای خود نوشته؛ جای آن در کادر پهن‌تر، میانه گرفته می‌شود
        val ink = (0 until r.lineCount).maxOf { r.getLineRight(it) - r.getLineLeft(it) }
        val wide = node.size.width.toFloat()
        val x = node.positionInRoot.x + if (wide > w) (wide - ink) / 2 else 0f
        val end = x + if (wide > w) ink else wide
        // ردیفی که با انگشت به پهلو می‌رود، بیرون صفحه هم ادامه دارد
        val rolls = generateSequence(node.parent) { it.parent }.any { androidx.compose.ui.semantics.SemanticsProperties.HorizontalScrollAxisRange in it.config }
        val out = !rolls && (x < -1 || end > w + 1)
        // بلندی واقعی متن از جایش بیشتر است: نوشته روی همسایه می‌رود یا بریده می‌شود
        val tall = r.lineCount * with(r.layoutInput.density) { r.layoutInput.style.lineHeight.let { if (it.isSp) it.toPx() else 0f } } > node.size.height + 2
        listOfNotNull("broken word".takeIf { split }, "outside the screen ($x..$end)".takeIf { out }, "cut".takeIf { !rolls && (tall || ink > wide + 2) }).ifEmpty { null }?.let { "'$text': $it" }
    }

/** اندازه‌های باریک؛ کنار هر صفحه نام آن می‌آید تا یک بار همه خرابی‌ها دیده شود. */
internal val broken = mutableListOf<String>()

@OptIn(ExperimentalTestApi::class)
internal fun show(fa: Boolean, name: String, w: Int = screenWidth, h: Int = 800, store: MemoryStore.() -> Unit = {}, platform: (MemoryStore) -> Platform = { Platform(it, { 5_000L }, quiet, random = secure) }, steps: androidx.compose.ui.test.ComposeUiTest.(AppState) -> Unit = {}) = runDesktopComposeUiTest(w, h) {
    val state = AppState(platform(MemoryStore().apply { put("lang", if (fa) "fa" else "en"); put("look", "9"); store() }))
    mainClock.autoAdvance = false
    setContent { CompositionLocalProvider(LocalDensity provides Density(1f)) { Box(Modifier.size(w.dp, h.dp)) { App(state) } } }
    fun pass() = repeat(5) { mainClock.advanceTimeBy(200); waitForIdle() }
    pass()
    steps(state)
    pass()
    File("build/shots").mkdirs()
    broken += badTexts(w).map { "$name at $w: $it" }
    File("build/shots/menu-$name${if (w == 412 || h != 800) "" else "-$w"}.png").writeBytes(Image.makeFromBitmap(onRoot().captureToImage().asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)!!.bytes)
}

/** ورود و منو در اندازه‌های گوناگون گوشی؛ عکس‌ها کنار عکس سایت گذاشته می‌شود. */
@OptIn(ExperimentalTestApi::class)
class MenuTest {
    private val account = """{"coin":12500,"gm":3,"dn":%d,"q":{"d":[{"n":1,"of":1},{"n":0,"of":2},{"n":0,"of":1}]},"reqs":[{"id":"r"}],
        "friends":[{"id":"a","name":"Sara","look":3,"on":1,"lv":3},{"id":"b","name":"Omid","look":6,"on":0,"lv":2}],"inv":[]}"""

    @Test
    fun `the pages of the website menu`() = pages()

    internal fun pages() {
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

/** همه صفحه‌ها در گوشی‌های باریک: هیچ کلمه‌ای نشکند و هیچ نوشته‌ای بریده نشود. */
abstract class Narrow(private val w: Int, private val fa: Boolean) {
    @Test
    fun `no broken text on a narrow phone`() {
        screenWidth = w
        broken.clear()
        if (fa) MenuTest().pages()
        object : Pages() { fun go() = check(fa) }.go()
        object : Me() { fun go() = pictures(fa) }.go()
        assertTrue(broken.isEmpty(), "\n" + broken.distinct().joinToString("\n"))
    }
}

class Narrow360FaTest : Narrow(360, true)
class Narrow360EnTest : Narrow(360, false)
class Narrow320FaTest : Narrow(320, true)
class Narrow320EnTest : Narrow(320, false)
