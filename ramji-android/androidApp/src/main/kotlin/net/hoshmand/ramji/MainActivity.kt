package net.hoshmand.ramji

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.media.AudioManager
import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import java.security.MessageDigest
import java.security.SecureRandom

class MainActivity : ComponentActivity() {
    private lateinit var state: AppState
    private val sounds by lazy { GameSounds(this) }
    // پرسیدن اجازه باید پیش از آغاز صفحه ثبت شود
    private val voice = PhoneVoice(this)

    private val near = PhoneNear(this)
    private var awake = 0
    private val photos = PhonePhoto(this)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        volumeControlStream = AudioManager.STREAM_MUSIC
        enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT))
        val prefs = getSharedPreferences("ramji", Context.MODE_PRIVATE)
        val store = object : Store {
            override fun get(key: String): String? = prefs.getString(key, null)
            override fun put(key: String, value: String?) {
                prefs.edit().apply { if (value == null) remove(key) else putString(key, value) }.apply()
            }
        }
        val art = ArtFiles(cacheDir)
        state = AppState(
            Platform(
                store = store,
                clock = System::currentTimeMillis,
                http = WebHttp(),
                google = GoogleSignIn(this),
                photo = photos::ask,
                version = packageManager.getPackageInfo(packageName, 0).versionName.orEmpty(),
                web = { page, modifier -> MeWeb(page, modifier) },
                browse = { url -> runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } },
                random = { n -> ByteArray(n).also { SecureRandom().nextBytes(it) } },
                sha256 = { MessageDigest.getInstance("SHA-256").digest(it) },
                speaker = sounds,
                voice = voice,
                load = art::load,
                saved = art::saved,
                near = near,
                share = { link ->
                    startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, link), null))
                    false
                },
                backHandler = { enabled, onBack -> BackHandler(enabled, onBack) },
                // سر میز صفحه خاموش نمی‌شود
                keepAwake = {
                    DisposableEffect(Unit) {
                        // میز و صفحه وصل شدن هر دو می‌خواهند؛ بسته شدن یکی دیگری را خاموش نمی‌کند
                        if (awake++ == 0) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        onDispose { if (--awake == 0) window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
                    }
                },
            ),
        )
        setContent { App(state) }
        // پس از ساخته شدن دوباره صفحه، همان لینک دوباره اجرا نمی‌شود
        if (savedInstanceState == null) intent?.dataString?.let(state::openLink)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.dataString?.let(state::openLink)
    }

    override fun onStart() {
        super.onStart()
        state.shown()
    }

    override fun onStop() {
        state.hidden()
        super.onStop()
    }

    override fun onDestroy() {
        sounds.close()
        voice.end()
        near.end()
        super.onDestroy()
    }
}
