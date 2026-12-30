package net.hoshmand.ramji

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex

/** دکمه برگشت گوشی از صفحه وب می‌پرسد: خودت عقب رفتی؟ */
class WebBack {
    var ask: (((Boolean) -> Unit) -> Unit)? = null
}

/** آنچه هر سکو برای نشان دادن صفحه سایت داخل اپ می‌سازد. */
class WebPage(
    val url: String,
    /** متن کوکی نشست، برای همان دامنه. */
    val cookie: String,
    val back: WebBack,
    /** فرمان صفحه: signin، signout، play یا drive. */
    val command: (String) -> Unit,
    val failed: () -> Unit,
)

/** «من»: لیول، سکه، ماموریت‌ها، چهره، جایزه‌ها و فروشگاه از سرور، تا تغییرشان اپ نو نخواهد. */
@Composable
fun MePage(state: AppState, s: Strings, token: String) {
    val back = remember { WebBack() }
    var failed by remember { mutableStateOf(false) }
    var attempt by remember { mutableStateOf(0) }
    state.platform.backHandler(true) {
        val ask = back.ask
        if (ask == null || failed) state.closeMe() else ask { moved -> if (!moved) state.closeMe() }
    }
    Column(Modifier.fillMaxSize().background(Ink.night)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Pill(s.back, Modifier.width(96.dp).height(40.dp).testTag("meBack"), size = 14) { state.closeMe() }
            Label(state.profile?.name ?: s.me, Modifier.weight(1f), size = 18, weight = FontWeight.Black)
            Box(Modifier.width(96.dp))
        }
        Box(Modifier.fillMaxWidth().weight(1f)) {
            key(attempt) {
                state.platform.web(
                    WebPage(
                        url = "https://ramji.hoshmand.net/?app=me&lang=${if (state.fa) "fa" else "en"}",
                        cookie = "${state.platform.cookie}=$token; Path=/; Secure; HttpOnly; SameSite=Lax",
                        back = back,
                        command = state::command,
                        failed = { failed = true },
                    ),
                    Modifier.fillMaxSize(),
                )
            }
            if (failed) Column(
                Modifier.fillMaxSize().zIndex(5f).background(Ink.night).clickable { }.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
            ) {
                Label(s.error("net"), color = Ink.coral, size = 17)
                Pill(s.retry, Modifier.fillMaxWidth().height(56.dp), fill = Ink.champ, ink = Ink.night) { failed = false; attempt++ }
            }
        }
    }
}

/** پیش از ورود. */
@Composable
fun SignInPanel(state: AppState, s: Strings) {
    Box(Modifier.fillMaxSize().zIndex(20f).background(Ink.night).clickable { }.padding(20.dp)) {
        Column(Modifier.fillMaxWidth().padding(top = 180.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Label(s.me, Modifier.fillMaxWidth(), size = 28, weight = FontWeight.Black)
            Label(s.signWhy, Modifier.fillMaxWidth(), color = Ink.soft)
            Pill(s.signIn, Modifier.fillMaxWidth().height(64.dp).testTag("signIn"), fill = Ink.champ, ink = Ink.night, size = 19, enabled = !state.signingIn) { state.signIn() }
            if (state.signingIn) Label(s.connecting, Modifier.fillMaxWidth(), color = Ink.mint)
            else if (state.signFailed) Label(s.signFailed, Modifier.fillMaxWidth(), color = Ink.coral)
        }
        Pill(s.back, Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(56.dp)) { state.closeMe() }
    }
}
