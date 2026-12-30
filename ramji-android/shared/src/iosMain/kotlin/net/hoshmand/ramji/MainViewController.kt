@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package net.hoshmand.ramji

import androidx.compose.runtime.remember
import androidx.compose.ui.window.ComposeUIViewController
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.CoreCrypto.CC_SHA256
import platform.Foundation.NSURL
import platform.Security.SecRandomCopyBytes
import platform.Security.kSecRandomDefault
import platform.UIKit.UIApplication
import platform.Foundation.NSDate
import platform.Foundation.NSUserDefaults
import platform.Foundation.timeIntervalSince1970
import platform.UIKit.UIPasteboard
import platform.UIKit.UIViewController

private object Defaults : Store {
    private val d = NSUserDefaults.standardUserDefaults
    override fun get(key: String): String? = d.stringForKey(key)
    override fun put(key: String, value: String?) {
        if (value == null) d.removeObjectForKey(key) else d.setObject(value, key)
    }
}

private var current: AppState? = null

/** لینک‌هایی که آیفون به اپ می‌دهد (برگشت از ورود و لینک دعوت). */
fun openLink(link: String) {
    current?.openLink(link)
}

@OptIn(ExperimentalForeignApi::class)
private fun random(n: Int) = ByteArray(n).also { bytes ->
    bytes.usePinned { check(SecRandomCopyBytes(kSecRandomDefault, n.toULong(), it.addressOf(0)) == 0) }
}

@OptIn(ExperimentalForeignApi::class)
private fun sha256(data: ByteArray): ByteArray {
    val out = UByteArray(32)
    data.usePinned { input -> out.usePinned { CC_SHA256(input.addressOf(0), data.size.toUInt(), it.addressOf(0)) } }
    return out.toByteArray()
}

/** ورودی برنامه آیفون. */
fun MainViewController(): UIViewController = ComposeUIViewController {
    val state = remember {
        AppState(
            Platform(
                Defaults,
                { (NSDate().timeIntervalSince1970 * 1000).toLong() },
                IosHttp,
                share = { link ->
                    UIPasteboard.generalPasteboard.string = link
                    true
                },
                web = { page, modifier -> MeWeb(page, modifier) },
                browse = { url -> UIApplication.sharedApplication.openURL(NSURL(string = url), emptyMap<Any?, Any>(), null) },
                random = ::random,
                sha256 = ::sha256,
                load = ::iosLoad,
                speaker = IosSounds,
            ),
        ).also { current = it }
    }
    App(state)
}
