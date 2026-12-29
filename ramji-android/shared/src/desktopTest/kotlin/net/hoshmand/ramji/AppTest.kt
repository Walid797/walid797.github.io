package net.hoshmand.ramji

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import java.io.File
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import net.hoshmand.ramji.engine.Rules
import net.hoshmand.ramji.engine.SoloTable
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image

private object NoNet : Http {
    override suspend fun send(method: String, path: String, headers: Map<String, String>, body: String?): Reply = error("no network")
}

class MemoryStore : Store {
    val map = HashMap<String, String>()
    override fun get(key: String) = map[key]
    override fun put(key: String, value: String?) {
        if (value == null) map.remove(key) else map[key] = value
    }
}

/** برنامه را واقعاً می‌کشد و با لمس بازی می‌کند؛ عکس‌ها در build/shots. */
@OptIn(ExperimentalTestApi::class)
class AppTest {
    private var time = 1_000_000L

    // کشیدن تصویر بدون کارت گرافیک کُند است: زمان با گام‌های بزرگ جلو می‌رود
    private fun ComposeUiTest.pass(ms: Long, step: Long = 500) {
        var left = ms
        while (left > 0) {
            val d = minOf(step, left)
            time += d
            mainClock.advanceTimeBy(d, ignoreFrameDuration = true)
            left -= d
        }
        waitForIdle()
    }

    private fun ComposeUiTest.shot(name: String) {
        pass(600)
        val bytes = Image.makeFromBitmap(onRoot().captureToImage().asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)!!.bytes
        File("build/shots").mkdirs()
        File("build/shots/$name.png").writeBytes(bytes)
    }

    private fun ComposeUiTest.has(tag: String) = onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
    private fun ComposeUiTest.tap(tag: String) {
        onNodeWithTag(tag).performClick()
        pass(400, 100) // تا کارت به جایش برسد
    }

    private fun play(fa: Boolean) = runComposeUiTest(testTimeout = 30.minutes) {
        val store = MemoryStore().apply { put("lang", if (fa) "fa" else "en"); put("goal", "50") }
        val state = AppState(Platform(store, { time }, NoNet))
        mainClock.autoAdvance = false
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f)) { Box(Modifier.size(412.dp, 800.dp)) { App(state) } }
        }
        val l = if (fa) "fa" else "en"
        pass(1000)
        shot("$l-home")
        tap("play")
        pass(5000)
        var game = assertNotNull(state.game as? Game)
        var rounds = 0
        var shotBuild = false
        var shotReveal = false
        while (rounds < 40) {
            val t = game.table
            if (t.phase == SoloTable.Phase.BUILD && t.laid(0) == null) {
                pass(3000)
                if (!shotBuild) shot("$l-deal")
                val best = Rules.arrange(t.deal!!.all[0])
                if (best.size < 3) {
                    tap("minus")
                } else {
                    for (hand in best) for (card in hand) tap("card$card")
                    assertTrue(game.canReady, "hands on the table are accepted: ${game.trays}")
                    if (!shotBuild) shot("$l-built")
                    shotBuild = true
                    tap("ready")
                    if (game.table.phase == SoloTable.Phase.BUILD) {
                        assertTrue(onAllNodesWithText(Strings(fa).readyNow).fetchSemanticsNodes().isNotEmpty(), "my seat shows ready")
                        assertTrue(!has("ready"), "the ready button goes away")
                    }
                }
            }
            // منتظر کامپیوترها و باز شدن دست‌ها
            var waited = 0
            while (game.table.phase == SoloTable.Phase.BUILD && waited < 30) { pass(2000, 2000); waited++ }
            assertTrue(game.table.phase == SoloTable.Phase.REST, "the round ends")
            if (has("skip")) {
                if (!shotReveal) { pass(2500); shot("$l-reveal"); shotReveal = true }
                if (has("skip")) tap("skip")
            }
            assertTrue(has("next"), "the summary shows the next button")
            rounds++
            println("$l round $rounds: ${game.table.total} ${game.table.result?.kind} at ${System.currentTimeMillis() / 1000}")
            if (rounds == 1) {
                shot("$l-summary")
                tap("scores"); shot("$l-scores")
                state.leave(); pass(500); shot("$l-home-saved")
                assertTrue(has("resume"), "the game can be continued")
                tap("resume")
                game = assertNotNull(state.game as? Game)
                pass(500)
                if (has("skip")) tap("skip")
            }
            val over = game.table.result!!.over
            if (over) { shot("$l-over"); break }
            tap("next")
            pass(3000)
        }
        assertTrue(game.table.result!!.over, "a whole game to 50 finishes (rounds: $rounds)")
        println("$l: a game finished in $rounds rounds, totals ${game.table.total}")
    }

    @Test fun `a whole game in English`() = play(false)
    @Test fun `a whole game in Persian`() = play(true)
}
