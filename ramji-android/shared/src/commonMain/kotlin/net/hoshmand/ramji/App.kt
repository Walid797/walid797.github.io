package net.hoshmand.ramji

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.min

/** چیزهایی که هر سکو باید بدهد. */
class Platform(
    val store: Store,
    val clock: () -> Long,
    /** دکمه «برگشت» گوشی (در آیفون لازم نیست). */
    val backHandler: @Composable (enabled: Boolean, onBack: () -> Unit) -> Unit = { _, _ -> },
    /** تا وقتی این جزء روی صفحه است گوشی نمی‌خوابد. */
    val keepAwake: @Composable () -> Unit = {},
)

/** صفحه طراحی ۴۱۲×۸۰۰ مثل سایت؛ در هر گوشی به یک نسبت بزرگ یا کوچک می‌شود. */
const val STAGE_W = 412f
const val STAGE_H = 800f

class AppState(val platform: Platform) {
    var fa by mutableStateOf(platform.store.get("lang") == "fa")
        private set
    var goal by mutableStateOf(if (platform.store.get("goal") == "50") 50 else 100)
        private set
    var game by mutableStateOf<Game?>(null)
        private set
    var hasSaved by mutableStateOf(Game.saved(platform.store, platform.clock) != null)
        private set
    private var hiddenAt = 0L

    fun language(persian: Boolean) {
        fa = persian
        platform.store.put("lang", if (persian) "fa" else "en")
    }

    fun playTo(points: Int) {
        goal = points
        platform.store.put("goal", "$points")
    }

    fun newGame() {
        game = Game.new(platform.store, platform.clock, goal)
    }

    fun resume() {
        game = Game.saved(platform.store, platform.clock)
        if (game == null) newGame()
    }

    fun leave() {
        game?.save()
        game = null
        hasSaved = true
    }

    /** برنامه از پیش چشم رفت / برگشت. */
    fun hidden() {
        hiddenAt = platform.clock()
        game?.save()
    }

    fun shown() {
        val g = game ?: return
        if (hiddenAt == 0L) return
        val away = platform.clock() - hiddenAt
        hiddenAt = 0
        if (away > Game.KEEP) newGame() else g.resumeAfter(away)
    }
}

@Composable
fun App(state: AppState) {
    val strings = remember(state.fa) { Strings(state.fa) }
    val back = Brush.linearGradient(listOf(Color(0xFF0C3A47), Ink.night, Ink.night))
    // رنگ زمینه تا لبه‌ها می‌رود ولی صفحه بازی زیر نوار ساعت و دکمه‌های گوشی نمی‌رود
    Box(Modifier.fillMaxSize().background(back).windowInsetsPadding(WindowInsets.safeDrawing)) {
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val density = min(constraints.maxWidth / STAGE_W, constraints.maxHeight / STAGE_H)
            CompositionLocalProvider(
                LocalDensity provides Density(density, 1f),
                // جای‌ها روی میز چپ به راست حساب می‌شود؛ متن فارسی خودش راست به چپ خوانده می‌شود
                LocalLayoutDirection provides LayoutDirection.Ltr,
            ) {
                Box(Modifier.size(STAGE_W.dp, STAGE_H.dp)) {
                    val game = state.game
                    if (game == null) HomeScreen(state, strings) else TableScreen(state, game, strings)
                }
            }
        }
    }
}
