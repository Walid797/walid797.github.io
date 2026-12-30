package net.hoshmand.ramji

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.view.View
import android.webkit.CookieManager
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

private const val HOST = "ramji.hoshmand.net"

/** صفحه‌های سایت که از «من» باز می‌شود. تنها همین دامنه داخل اپ باز می‌شود؛ هر نشانی دیگر به مرورگر می‌رود. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun MeWeb(page: WebPage, modifier: Modifier) {
    val current = rememberUpdatedState(page)
    // گزیدن عکس خود از گوشی
    val picking = remember { arrayOfNulls<ValueCallback<Array<Uri>>>(1) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        picking[0]?.onReceiveValue(if (uri == null) emptyArray() else arrayOf(uri))
        picking[0] = null
    }
    AndroidView(
        modifier = modifier,
        factory = { context ->
            WebView(context).apply {
                setBackgroundColor(0xFF04161C.toInt())
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.allowFileAccess = false
                CookieManager.getInstance().setCookie("https://$HOST", page.cookie)
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                        val url = request.url
                        if (url.scheme == "ramji-app") current.value.command(url.host.orEmpty() + (url.encodedQuery?.let { "?$it" } ?: ""))
                        else if (url.scheme == "https" && url.host == HOST && url.path != "/privacy") return false
                        else runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, url)) }
                        return true
                    }

                    override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                        if (request.isForMainFrame) current.value.failed()
                    }
                }
                webChromeClient = object : WebChromeClient() {
                    override fun onShowFileChooser(view: WebView, callback: ValueCallback<Array<Uri>>, params: FileChooserParams): Boolean {
                        picking[0]?.onReceiveValue(emptyArray())
                        picking[0] = callback
                        picker.launch("image/*")
                        return true
                    }
                }
                page.back.run = { script, done -> evaluateJavascript(script) { done(it == "true") } }
                page.back.ask = { done ->
                    evaluateJavascript("window.ramjiBack ? window.ramjiBack() : false") { done(it == "true") }
                }
                loadUrl(page.url)
            }
        },
        // تا دیده نمی‌شود صفحه هم می‌داند پنهان است و کار پیوسته نمی‌کند
        update = { it.visibility = if (current.value.hidden) View.INVISIBLE else View.VISIBLE },
        onRelease = {
            page.back.ask = null
            page.back.run = null
            it.destroy()
        },
    )
}
