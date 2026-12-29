package net.hoshmand.ramji

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect

class MainActivity : ComponentActivity() {
    private lateinit var state: AppState

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT))
        val prefs = getSharedPreferences("ramji", Context.MODE_PRIVATE)
        val store = object : Store {
            override fun get(key: String): String? = prefs.getString(key, null)
            override fun put(key: String, value: String?) {
                prefs.edit().apply { if (value == null) remove(key) else putString(key, value) }.apply()
            }
        }
        state = AppState(
            Platform(
                store = store,
                clock = System::currentTimeMillis,
                http = WebHttp(),
                share = { link ->
                    startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, link), null))
                    false
                },
                backHandler = { enabled, onBack -> BackHandler(enabled, onBack) },
                // سر میز صفحه خاموش نمی‌شود
                keepAwake = {
                    DisposableEffect(Unit) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        onDispose { window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
                    }
                },
            ),
        )
        setContent { App(state) }
        intent?.dataString?.let(state::openLink)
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
}
