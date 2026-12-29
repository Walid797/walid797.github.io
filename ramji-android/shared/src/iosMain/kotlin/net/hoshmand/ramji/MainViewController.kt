package net.hoshmand.ramji

import androidx.compose.runtime.remember
import androidx.compose.ui.window.ComposeUIViewController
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

/** ورودی برنامه آیفون. */
fun MainViewController(): UIViewController = ComposeUIViewController {
    val state = remember { AppState(Platform(Defaults, { (NSDate().timeIntervalSince1970 * 1000).toLong() }, IosHttp, share = { link ->
        UIPasteboard.generalPasteboard.string = link
        true
    })) }
    App(state)
}
