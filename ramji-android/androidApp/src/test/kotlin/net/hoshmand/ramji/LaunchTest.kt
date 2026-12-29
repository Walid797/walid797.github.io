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
        assertTrue("home screen", has("play"))
        shot("android-home")
        app.onNodeWithTag("play").performClick()
        app.mainClock.advanceTimeBy(500)
        assertTrue("table", has("scores"))
        Thread.sleep(2_500) // کارت‌ها با ساعت واقعی پخش می‌شوند
        app.mainClock.advanceTimeBy(1_000)
        assertTrue("cards dealt", has("minus") && has("ready") && has("tray0"))
        shot("android-table")
        app.activityRule.scenario.recreate()
        app.mainClock.advanceTimeBy(1_000)
        assertTrue("home offers to continue", has("resume"))
    }
}
