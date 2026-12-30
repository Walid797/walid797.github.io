package net.hoshmand.ramji

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Handler
import android.os.HandlerThread

/** صداهای کوتاه بازی از assets/snd؛ همه پیش از بازی خوانده می‌شود تا بی‌درنگ شنیده شود. */
class GameSounds(context: Context) : Speaker {
    private val pool = SoundPool.Builder().setMaxStreams(12).setAudioAttributes(
        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
    ).build()
    private val thread = HandlerThread("sounds").apply { start() }
    private val line = Handler(thread.looper)
    /** تنها در نخ خود صدا خوانده و نوشته می‌شود. */
    private val ids = HashMap<String, Int>()

    init {
        val assets = context.applicationContext.assets
        line.post {
            for (file in Sounds.files) runCatching { assets.openFd("snd/$file.ogg").use { ids[file] = pool.load(it, 1) } }
        }
    }

    override fun play(file: String, rate: Float, left: Float, right: Float, late: Long) {
        line.postDelayed({ ids[file]?.let { pool.play(it, left, right, 1, 0, rate) } }, late)
    }

    fun close() {
        line.removeCallbacksAndMessages(null)
        line.post { pool.release() }
        thread.quitSafely()
    }
}
