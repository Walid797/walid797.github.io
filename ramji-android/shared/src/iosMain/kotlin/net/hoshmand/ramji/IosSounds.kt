@file:OptIn(ExperimentalForeignApi::class)

package net.hoshmand.ramji

import kotlinx.cinterop.ExperimentalForeignApi
import platform.AVFAudio.AVAudioPlayer
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryAmbient
import platform.Foundation.NSBundle
import platform.darwin.DISPATCH_TIME_NOW
import platform.darwin.dispatch_after
import platform.darwin.dispatch_get_main_queue
import platform.darwin.dispatch_time

/**
 * صداهای بازی در آیفون، از پوشه snd کنار اپ (iosApp/snd). کلید بی‌صدای گوشی را رعایت می‌کند.
 * AVAudioPlayer با تغییر rate زیر و بمی را نگه می‌دارد؛ تنها فرق آن با اندروید و سایت همین است.
 */
object IosSounds : Speaker {
    private val players = mutableMapOf<String, List<AVAudioPlayer>>()

    init { AVAudioSession.sharedInstance().setCategory(AVAudioSessionCategoryAmbient, null) }

    /** سه نسخه از هر صدا، تا پشت سر هم روی یکدیگر شنیده شود. */
    private fun ready(file: String) = players.getOrPut(file) {
        val url = NSBundle.mainBundle.URLForResource(file, "m4a", "snd") ?: return@getOrPut emptyList()
        List(3) { AVAudioPlayer(contentsOfURL = url, error = null).apply { enableRate = true; prepareToPlay() } }
    }

    override fun play(file: String, rate: Float, left: Float, right: Float, late: Long) {
        dispatch_after(dispatch_time(DISPATCH_TIME_NOW, late * 1_000_000), dispatch_get_main_queue()) {
            val all = ready(file)
            val p = all.firstOrNull { !it.playing } ?: all.firstOrNull() ?: return@dispatch_after
            p.currentTime = 0.0
            p.rate = rate
            p.pan = if (left == right) 0f else (right - left) / (right + left)
            p.volume = maxOf(left, right)
            p.play()
        }
    }
}
