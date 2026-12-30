package net.hoshmand.ramji

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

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

/** «من» و صفحه‌های آن، کامل از سایت: هر تغییر سایت بی به‌روز کردن اپ همین‌جا دیده می‌شود. */
@Composable
fun MePage(state: AppState, s: Strings, page: String) {
    val back = remember { WebBack() }
    val token = state.token
    var failed by remember { mutableStateOf(false) }
    var attempt by remember { mutableStateOf(0) }
    state.platform.backHandler(true) {
        val ask = back.ask
        if (ask == null || failed) state.openMenu() else ask { moved -> if (!moved) state.openMenu() }
    }
    Box(Modifier.fillMaxSize().background(Ink.night)) {
        key(attempt, token, page) {
            state.platform.web(
                WebPage(
                    url = remember { state.meAddress(page) },
                    // مهمان نشست ندارد؛ کوکی کهنه پاک می‌شود
                    cookie = "${state.platform.cookie}=${token.orEmpty()}; Path=/; Secure; HttpOnly; SameSite=Lax" + if (token == null) "; Max-Age=0" else "",
                    back = back,
                    command = state::command,
                    failed = { failed = true },
                ),
                Modifier.fillMaxSize(),
            )
        }
        if (failed) {
            Column(
                Modifier.fillMaxSize().background(Ink.night).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
            ) {
                Txt(s.error("net"), size = 17f)
                BigButton(s.retry, fill = Ink.champ, ink = Ink.night) { failed = false; attempt++ }
            }
            Nav(state, s, "acct", Modifier.align(Alignment.BottomCenter))
        }
        state.note?.let { Notice(it) }
    }
}
