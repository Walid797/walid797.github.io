package net.hoshmand.ramji

import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h892dp-xhdpi")
class LinkTest {
    @get:Rule
    val app = createEmptyComposeRule()

    @Test
    fun `an invite link says so before signing in`() {
        val link = "https://ramji.hoshmand.net/t/abcdefghjk"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(link), ApplicationProvider.getApplicationContext(), MainActivity::class.java)
        ActivityScenario.launch<MainActivity>(intent).use {
            app.waitForIdle()
            app.mainClock.advanceTimeBy(500)
            // مثل سایت: نخست ورود، بعد خودکار سر همان میز
            assertTrue(app.onAllNodesWithTag("guest").fetchSemanticsNodes().isNotEmpty())
            assertTrue(app.onAllNodesWithText(Strings(false).invitedBy).fetchSemanticsNodes().isNotEmpty())
        }
    }

    @Test
    fun `a friend link opens the app`() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://ramji.hoshmand.net/f/AbCdEfGh1234")).addCategory(Intent.CATEGORY_BROWSABLE).setPackage(app.packageName)
        assertTrue(app.packageManager.queryIntentActivities(intent, 0).any { it.activityInfo.name == MainActivity::class.java.name })
    }
}
