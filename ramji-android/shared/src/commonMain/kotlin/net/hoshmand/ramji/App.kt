package net.hoshmand.ramji

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** چیزهایی که هر سکو باید بدهد. */
class Platform(
    val store: Store,
    val clock: () -> Long,
    val http: Http,
    /** لینک دعوت را می‌فرستد یا کاپی می‌کند؛ true یعنی کاپی شد. */
    val share: (String) -> Boolean = { false },
    /** دکمه «برگشت» گوشی (در آیفون لازم نیست). */
    val backHandler: @Composable (enabled: Boolean, onBack: () -> Unit) -> Unit = { _, _ -> },
    /** تا وقتی این جزء روی صفحه است گوشی نمی‌خوابد. */
    val keepAwake: @Composable () -> Unit = {},
)

/** صفحه طراحی ۴۱۲×۸۰۰ مثل سایت؛ در هر گوشی به یک نسبت بزرگ یا کوچک می‌شود. */
const val STAGE_W = 412f
const val STAGE_H = 800f

class AppState(val platform: Platform) {
    private val store = platform.store
    var fa by mutableStateOf(store.get("lang") == "fa")
        private set
    var goal by mutableStateOf(if (store.get("goal") == "50") 50 else 100)
        private set
    var game by mutableStateOf<Play?>(null)
        private set
    var hasSaved by mutableStateOf(Game.saved(store, platform.clock) != null)
        private set
    var name by mutableStateOf(store.get("name").orEmpty())
        private set
    /** میز آنلاینی که جایتان آنجا مانده. */
    var table by mutableStateOf(savedSeat())
        private set
    var friends by mutableStateOf(false)
        private set
    var invite by mutableStateOf("")
    var busy by mutableStateOf(false)
        private set
    var failure by mutableStateOf<String?>(null)
        private set
    internal var scope: CoroutineScope? = null
    private var hiddenAt = 0L
    private val look = store.get("look")?.toIntOrNull() ?: Random.nextInt(12).also { store.put("look", "$it") }

    private fun savedSeat(): Seat? {
        val parts = store.get("online.seat")?.split(' ') ?: return null
        return if (parts.size == 2) Seat(parts[0], parts[1]) else null
    }

    fun language(persian: Boolean) {
        fa = persian
        store.put("lang", if (persian) "fa" else "en")
    }

    fun playTo(points: Int) {
        goal = points
        store.put("goal", "$points")
    }

    fun newGame() {
        game = Game.new(store, platform.clock, goal)
    }

    fun resume() {
        game = Game.saved(store, platform.clock)
        if (game == null) newGame()
    }

    /** خانه: بازی با کامپیوتر ذخیره می‌ماند. */
    fun leave() {
        (game as? Game)?.let {
            it.save()
            hasSaved = true
        }
        game = null
    }

    fun rename(value: String) {
        name = value
        store.put("name", value.trim())
    }

    fun openFriends() {
        failure = null
        friends = true
    }

    fun closeFriends() {
        friends = false
    }

    /** کسی روی لینک دعوت زده است. */
    fun openLink(link: String) {
        val code = Lobby.codeFrom(link) ?: return
        invite = "https://ramji.hoshmand.net/t/$code"
        val current = game as? Online
        if (current?.seat?.code == code) return
        leave()
        openFriends()
        if (table?.code == code) returnToTable() else if (name.isNotBlank() && scope != null) joinTable()
        else pending = code
    }

    /** لینکی که پیش از آماده شدن صفحه رسیده. */
    private var pending: String? = null
    internal fun ready(scope: CoroutineScope) {
        this.scope = scope
        if (pending != null && name.isNotBlank()) joinTable()
        pending = null
    }

    fun createTable() = sit { Lobby.create(platform.http, name.trim(), look, goal) }

    fun joinTable() {
        val code = Lobby.codeFrom(invite) ?: return
        if (table?.code == code) returnToTable() else sit { Lobby.join(platform.http, name.trim(), look, code) }
    }

    private fun sit(ask: suspend () -> Lobby.Answer) {
        val scope = scope ?: return
        if (busy) return
        if (name.isBlank()) {
            failure = "name"
            return
        }
        busy = true
        failure = null
        scope.launch {
            when (val answer = ask()) {
                is Lobby.Answer.Sat -> enter(answer.seat)
                is Lobby.Answer.Refused -> failure = answer.why
            }
            busy = false
        }
    }

    private fun enter(seat: Seat) {
        val scope = scope ?: return
        table = seat
        store.put("online.seat", "${seat.code} ${seat.token}")
        friends = false
        invite = ""
        game = Online(seat, platform.http, scope, store, platform.clock)
    }

    fun returnToTable() {
        val seat = table ?: return
        enter(seat)
    }

    /** سرور گفت این میز دیگر برای شما نیست. */
    fun tableEnded(why: String) {
        table = null
        store.put("online.seat", null)
        game = null
        if (why != "left") {
            failure = why
            friends = true
        }
    }

    /** برنامه از پیش چشم رفت / برگشت. */
    fun hidden() {
        hiddenAt = platform.clock()
        game?.save()
        (game as? Online)?.hidden = true
    }

    fun shown() {
        (game as? Online)?.hidden = false
        val g = game as? Game ?: return
        if (hiddenAt == 0L) return
        val away = platform.clock() - hiddenAt
        hiddenAt = 0
        if (away > Game.KEEP) newGame() else g.resumeAfter(away)
    }
}

@Composable
fun App(state: AppState) {
    val strings = remember(state.fa) { Strings(state.fa) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(state) { state.ready(scope) }
    val game = state.game
    if (game is Online) LaunchedEffect(game) { game.run() }
    val back = Brush.linearGradient(listOf(Color(0xFF0C3A47), Ink.night, Ink.night))
    // رنگ زمینه تا لبه‌ها می‌رود ولی صفحه بازی زیر نوار ساعت و دکمه‌های گوشی نمی‌رود
    Box(Modifier.fillMaxSize().background(back).windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))) {
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val density = min(constraints.maxWidth / STAGE_W, constraints.maxHeight / STAGE_H)
            CompositionLocalProvider(
                LocalDensity provides Density(density, 1f),
                // جای‌ها روی میز چپ به راست حساب می‌شود؛ متن فارسی خودش راست به چپ خوانده می‌شود
                LocalLayoutDirection provides LayoutDirection.Ltr,
            ) {
                Box(Modifier.size(STAGE_W.dp, STAGE_H.dp)) {
                    if (game == null) HomeScreen(state, strings) else TableScreen(state, game, strings)
                }
            }
        }
    }
}
