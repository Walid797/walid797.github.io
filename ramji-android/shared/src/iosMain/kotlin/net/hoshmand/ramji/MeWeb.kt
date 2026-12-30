@file:OptIn(ExperimentalForeignApi::class)

package net.hoshmand.ramji

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitView
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.readValue
import platform.CoreGraphics.CGRectZero
import platform.Foundation.NSHTTPCookie
import platform.Foundation.NSHTTPCookieDomain
import platform.Foundation.NSHTTPCookieName
import platform.Foundation.NSHTTPCookiePath
import platform.Foundation.NSHTTPCookieSecure
import platform.Foundation.NSHTTPCookieValue
import platform.Foundation.NSURL
import platform.Foundation.NSURLRequest
import platform.UIKit.UIApplication
import platform.WebKit.WKNavigationAction
import platform.WebKit.WKNavigationActionPolicy
import platform.WebKit.WKNavigationDelegateProtocol
import platform.WebKit.WKWebView
import platform.WebKit.WKWebViewConfiguration
import platform.WebKit.WKWebsiteDataStore
import platform.darwin.NSObject

private const val HOST = "ramji.hoshmand.net"

private class Guard(private val page: () -> WebPage) : NSObject(), WKNavigationDelegateProtocol {
    override fun webView(webView: WKWebView, decidePolicyForNavigationAction: WKNavigationAction, decisionHandler: (WKNavigationActionPolicy) -> Unit) {
        val url = decidePolicyForNavigationAction.request.URL
        if (url?.scheme == "https" && url.host == HOST && url.path != "/privacy") {
            decisionHandler(WKNavigationActionPolicy.WKNavigationActionPolicyAllow)
            return
        }
        if (url?.scheme == "ramji-app") page().command(url.host.orEmpty() + (url.query?.let { "?$it" } ?: ""))
        else if (url != null) UIApplication.sharedApplication.openURL(url, emptyMap<Any?, Any>(), null)
        decisionHandler(WKNavigationActionPolicy.WKNavigationActionPolicyCancel)
    }
}

/** صفحه‌های سایت که از «من» باز می‌شود. */
@Composable
fun MeWeb(page: WebPage, modifier: Modifier) {
    val current = rememberUpdatedState(page)
    // مرجع نماینده در خود صفحه وب ضعیف است، پس اینجا نگه داشته می‌شود
    val guard = remember { Guard { current.value } }
    UIKitView(
        modifier = modifier,
        factory = {
            val web = WKWebView(CGRectZero.readValue(), WKWebViewConfiguration().apply { // صفحه‌ها و آخرین حال در گوشی می‌ماند. ذخیره بی‌انترنت (Service Worker) در آیفون تنها با دامنه بسته به اپ کار می‌کند (WKAppBoundDomains)
                websiteDataStore = WKWebsiteDataStore.defaultDataStore()
                limitsNavigationsToAppBoundDomains = true
            })
            web.navigationDelegate = guard
            val pair = page.cookie.substringBefore(';')
            // مهمان نشست ندارد
            val cookie = if (pair.endsWith('=')) null else NSHTTPCookie.cookieWithProperties(
                mapOf<Any?, Any?>(
                    NSHTTPCookieName to pair.substringBefore('='),
                    NSHTTPCookieValue to pair.substringAfter('='),
                    NSHTTPCookieDomain to HOST,
                    NSHTTPCookiePath to "/",
                    NSHTTPCookieSecure to "TRUE",
                ),
            )
            val load = { web.loadRequest(NSURLRequest(uRL = NSURL(string = page.url))); Unit }
            val jar = web.configuration.websiteDataStore.httpCookieStore
            if (cookie != null) jar.setCookie(cookie, load)
            else jar.getAllCookies { all ->
                all?.forEach { c -> (c as? NSHTTPCookie)?.takeIf { it.domain == HOST }?.let { jar.deleteCookie(it, null) } }
                load()
            }
            page.back.run = { script, done -> web.evaluateJavaScript(script) { r, _ -> done(r == true || r.toString() == "1") } }
            page.back.ask = { done -> web.evaluateJavaScript("window.ramjiBack ? window.ramjiBack() : false") { r, _ -> done(r == true || r.toString() == "1") } }
            web
        },
        update = { it.hidden = current.value.hidden },
        onRelease = { page.back.ask = null; page.back.run = null },
    )
}
