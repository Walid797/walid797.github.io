package net.hoshmand.ramji

import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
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

/** دوستان، صفحه دوست، گزارش، رهنما، ساختن میز و میدان‌ها؛ هر زبان جدا تا با هم بروند. */
@OptIn(ExperimentalTestApi::class)
abstract class Pages {
    private val rich = """{"id":"me","link":"AbCdEfGh1234","coin":2500,"gm":12,"dn":9000,"q":{"d":[]},
        "reqs":[{"id":"r","name":"Laila","look":7,"on":1,"lv":2}],
        "friends":[{"id":"a","name":"Sara","look":3,"on":1,"lv":3,"fr":3,"ti":2,"pts":1450,"gm":40,"wn":17,"hm":3},
        {"id":"c","name":"Farhad","look":10,"on":2,"lv":5,"fr":5,"w":1,"ti":4,"pts":14200,"gm":310,"wn":140,"hm":22},
        {"id":"d","name":"Zohra","look":8,"on":1,"lv":1},
        {"id":"b","name":"Omid","look":6,"on":0,"lv":2},{"id":"e","name":"Karim","look":2,"on":0,"lv":2}],"inv":[]}"""

    /** دوستان، صفحه دوست، گزارش، رهنما، ساختن میز و میدان‌ها. */
    protected fun check(fa: Boolean) {
        run {
            val l = if (fa) "fa" else "en"
            val s = Strings(fa)
            val signed: MemoryStore.() -> Unit = {
                put("session", "x"); put("live", rich); put("guide", "me")
                put("profile", Profile("Nadia", 5, 4, frame = 0).pack())
            }
            show(fa, "$l-friends", store = signed) { onNodeWithTag("navFriends").performClick() }
            show(fa, "$l-friend", store = signed) { state ->
                state.openFriend("c")
                mainClock.advanceTimeBy(300)
                onNodeWithTag("unfriend").performClick()
                mainClock.advanceTimeBy(300)
                assertEquals(1, onAllNodesWithText(s.unfriendSure).fetchSemanticsNodes().size)
                mainClock.advanceTimeBy(5_000)
                assertEquals(0, onAllNodesWithText(s.unfriendSure).fetchSemanticsNodes().size)
            }
            show(fa, "$l-report", store = signed) { state ->
                state.openFriend("a")
                mainClock.advanceTimeBy(300)
                scroll()
                onNodeWithTag("report").performClick()
            }
            for (step in 0..3) show(fa, "$l-guide$step", store = { signed(); if (step == 0) put("guide", "") }) { state ->
                state.openFriends()
                if (step > 0) state.guide = true
                mainClock.advanceTimeBy(300)
                repeat(step) { onNodeWithTag("guideNext").performClick(); mainClock.advanceTimeBy(300) }
                assertTrue(state.guide, "the guide opens by itself only once")
            }
            show(fa, "$l-bet", store = signed) { state ->
                state.inviteFriend("a")
                mainClock.advanceTimeBy(300)
                onNodeWithTag("staketrue").performClick()
                mainClock.advanceTimeBy(300)
                onNodeWithTag("more").performClick()
                mainClock.advanceTimeBy(300)
                assertEquals(150, state.stake)
                onNodeWithTag("stake").performTextReplacement("۳۰۰۰")
                mainClock.advanceTimeBy(300)
                assertEquals(3000, state.stake)
                onNodeWithTag("make").assertIsNotEnabled()
                onNodeWithTag("stake").performTextReplacement("1200")
                mainClock.advanceTimeBy(300)
                assertEquals(1200, state.stake)
                assertEquals(listOf("a"), state.picks)
            }
            show(fa, "$l-betguest", store = { put("guest", "1"); put("name", "Ali") }) { state ->
                state.openCreate()
                mainClock.advanceTimeBy(300)
                onNodeWithTag("staketrue").assertIsNotEnabled()
            }
            show(fa, "$l-arena", store = signed) { state ->
                onNodeWithTag("arena").performClick()
                mainClock.advanceTimeBy(300)
                scroll()
                onNodeWithTag("arena5").performClick()
                mainClock.advanceTimeBy(300)
                assertEquals(s.needCoins(7500), state.note)
                mainClock.advanceTimeBy(6_000)
                scroll(up = true)
            }
            show(fa, "$l-arenaguest", store = { put("guest", "1"); put("name", "Ali") }) { state ->
                state.openArena()
                mainClock.advanceTimeBy(300)
                onNodeWithTag("arena1").performClick()
                mainClock.advanceTimeBy(300)
                assertEquals(s.arenaLogin, state.note)
            }
        }
    }

    private fun androidx.compose.ui.test.ComposeUiTest.scroll(up: Boolean = false) {
        onRoot().performTouchInput { if (up) swipeDown(120f, 780f) else swipeUp(780f, 300f) }
        repeat(10) { mainClock.advanceTimeBy(100); waitForIdle() }
    }
}

class PersianPagesTest : Pages() {
    @Test fun `friends, making a table and arenas`() = check(true)
}

class EnglishPagesTest : Pages() {
    @Test fun `friends, making a table and arenas`() = check(false)

    @Test
    fun `amounts and digits`() {
        assertEquals(150, stepped(100, true)); assertEquals(50, stepped(100, false)); assertEquals(10, stepped(50, false))
        assertEquals(2500, stepped(2000, true)); assertEquals(25_000, stepped(20_000, true)); assertEquals(1_000_000, stepped(1_000_000, true))
        assertEquals("12345678", digits("۱۲۳۴ 5678"))
    }
}
