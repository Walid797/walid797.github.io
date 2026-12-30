package net.hoshmand.ramji

import android.graphics.Bitmap
import android.graphics.Canvas
import java.io.File
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h892dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LaunchTest {
    @get:Rule
    val app = createAndroidComposeRule<MainActivity>()

    private fun has(tag: String) = app.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

    private fun shot(name: String) {
        app.waitForIdle()
        app.runOnUiThread {
            val view = app.activity.window.decorView
            val image = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(image))
            File("build/shots").mkdirs()
            File("build/shots/$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    @Test
    fun `the app opens, deals a table and survives leaving and returning`() {
        app.mainClock.advanceTimeBy(1_000)
        assertTrue("sign-in screen", has("signIn"))
        shot("android-login")
        app.onNodeWithTag("guest").performClick()
        app.mainClock.advanceTimeBy(1_000)
        assertTrue("home screen", has("play"))
        shot("android-home")
        // بازی بدون انترنت: صفحه باز و بسته می‌شود؛ بی اجازه دوربین، پیام می‌آید و کسی سر میز نمی‌نشیند
        app.onNodeWithTag("near").performClick()
        app.mainClock.advanceTimeBy(500)
        assertTrue("no-internet page", has("nrHost") && has("nrGuest"))
        shot("android-near")
        app.onNodeWithTag("nrHost").performClick()
        app.mainClock.advanceTimeBy(500)
        assertTrue("without a camera", has("nrAgain"))
        app.onNodeWithTag("pairx").performClick()
        app.mainClock.advanceTimeBy(500)
        app.onNodeWithTag("play").performClick()
        app.mainClock.advanceTimeBy(500)
        assertTrue("table", has("seat0"))
        // بُر زدن و پخش با ساعت واقعی: حدود ۲۵ ثانیه
        val end = System.currentTimeMillis() + 60_000
        while (!has("tray0") && !(has("title") && has("clock")) && System.currentTimeMillis() < end) {
            Thread.sleep(200)
            app.mainClock.advanceTimeBy(200)
        }
        // اگر چهاروالی آمده باشد، چیدن نیست و دور همان‌جا تمام می‌شود
        assertTrue("cards dealt", has("scores") && has("go") && (has("tray0") && has("minus") && has("hand") || has("title")))
        shot("android-table")
        app.activityRule.scenario.recreate()
        app.mainClock.advanceTimeBy(1_000)
        app.onNodeWithTag("play").performClick()
        app.mainClock.advanceTimeBy(500)
        assertTrue("home asks: continue or new", has("resume") && has("newGame"))
    }
}
