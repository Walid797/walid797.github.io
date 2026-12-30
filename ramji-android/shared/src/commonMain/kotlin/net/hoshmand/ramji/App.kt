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
    /** صفحه سایت داخل اپ («من»). */
    val web: @Composable (WebPage, Modifier) -> Unit = { _, _ -> },
    /** نشانی را در مرورگر گوشی باز می‌کند (برای ورود). */
    val browse: (String) -> Unit = {},
    /** بایت‌های تصادفی امن. */
    val random: (Int) -> ByteArray = { error("no secure random") },
    val sha256: (ByteArray) -> ByteArray = { error("no sha256") },
    /** یک فایل از سرور (عکس طرح‌ها). */
    val load: suspend (String) -> ByteArray? = { null },
    /** ورود داخلی گوشی (فقط اندروید)؛ null یعنی مرورگر. */
    val google: NativeSignIn? = null,
    /** نام کوکی نشست؛ فقط آزمایش روی http نام دیگری دارد. */
    val cookie: String = "__Host-rs",
)

/** صفحه طراحی ۴۱۲×۸۰۰ مثل سایت؛ در هر گوشی به یک نسبت بزرگ یا کوچک می‌شود. */
const val STAGE_W = 412f
const val STAGE_H = 800f

class AppState(val platform: Platform) {
    private val store = platform.store
    private val http: Http = SignedHttp(platform.http, platform.cookie) { token }
    internal val art = Art(platform.load)
    /** نشست حساب گوگل؛ null یعنی وارد نشده. */
    var token by mutableStateOf(store.get("session"))
        private set
    var profile by mutableStateOf(Profile.unpack(store.get("profile")))
        private set
    /** صفحه «من» باز است. */
    var me by mutableStateOf(false)
        private set
    var signingIn by mutableStateOf(false)
        private set
    var signFailed by mutableStateOf(false)
        private set
    /** نامی که سر میز دیده می‌شود: نام حساب، وگرنه نامی که نوشته‌اید. */
    val player get() = profile?.name?.takeIf { token != null } ?: name.trim()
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
        if (link.startsWith("net.hoshmand.ramji://auth")) return signedBack(link)
        val code = Lobby.codeFrom(link) ?: return
        invite = "https://ramji.hoshmand.net/t/$code"
        val current = game as? Online
        if (current?.seat?.code == code) return
        leave()
        me = false
        openFriends()
        if (table?.code == code) returnToTable() else if (player.isNotBlank() && scope != null) joinTable()
        else pending = code
    }

    /** لینکی که پیش از آماده شدن صفحه رسیده. */
    private var pending: String? = null
    internal fun ready(scope: CoroutineScope) {
        this.scope = scope
        if (pending != null && player.isNotBlank()) joinTable()
        pending = null
        answer?.let { answer = null; signedBack(it) } ?: refresh()
    }

    fun openMe() {
        signFailed = false
        me = true
        refresh()
    }

    /** فرمانی که صفحه سایت به اپ می‌دهد. */
    fun command(what: String) {
        when (what) {
            "signout" -> signOut()
            "signin" -> signIn()
            // پایان آموزش: بازی با کامپیوتر، مثل سایت
            "play" -> {
                me = false
                resume()
            }
            // گوگل اجازه وصل کردن درایو را داخل اپ نمی‌دهد؛ صاحب بازی یک بار در سایت وصل می‌کند
            "drive" -> platform.browse("https://ramji.hoshmand.net/")
        }
    }

    fun closeMe() {
        me = false
        refresh()
    }

    /** رمز تازه می‌سازد و صفحه ورود گوگل را در مرورگر باز می‌کند. */
    fun signIn() {
        val native = platform.google ?: return signInWithBrowser()
        val scope = scope ?: return
        if (signingIn) return
        signingIn = true
        signFailed = false
        scope.launch {
            val config = Auth.config(platform.http)
            if (config == null) signFailed = true
            else when (val got = native.ask(config.first, config.second)) {
                is SignIn.Token -> Auth.google(platform.http, got.idToken).let { if (it == null) signFailed = true else signedIn(it) }
                SignIn.Unavailable -> signInWithBrowser()
                SignIn.Cancelled -> {}
            }
            signingIn = false
        }
    }

    private fun signedIn(session: String) {
        leave()
        friends = false
        store.put("session", session)
        token = session
        refresh()
    }

    private fun signInWithBrowser() {
        val verifier = Auth.base64(platform.random(32))
        store.put("verifier", verifier)
        signFailed = false
        platform.browse("https://ramji.hoshmand.net/g/auth/google?app=" + Auth.base64(platform.sha256(verifier.encodeToByteArray())))
    }

    /** پاسخ ورود که پیش از آماده شدن صفحه رسیده (اپ در پشت مرورگر بسته شده بود). */
    private var answer: String? = null

    private fun signedBack(link: String) {
        val scope = scope ?: run { answer = link; return }
        val code = link.substringAfter('?', "").split('&').firstOrNull { it.startsWith("code=") }?.removePrefix("code=")
        val verifier = store.get("verifier")
        me = true
        if (code == null || verifier == null) {
            signFailed = token == null
            return
        }
        if (signingIn) return
        signingIn = true
        scope.launch {
            val fresh = Auth.exchange(platform.http, code, verifier)
            if (fresh != null) {
                store.put("verifier", null)
                signedIn(fresh)
            } else signFailed = token == null
            signingIn = false
        }
    }

    fun signOut() {
        scope?.launch { platform.google?.forget() }
        token = null
        profile = null
        store.put("session", null)
        store.put("profile", null)
    }

    /** نام، لیول و طرح‌های تازه حساب. */
    fun refresh() {
        val scope = scope ?: return
        val asked = token ?: return
        scope.launch {
            val got = Auth.profile(http)
            if (token != asked) return@launch
            when (got) {
                is Auth.Fetched.Account -> {
                    profile = got.profile
                    store.put("profile", got.profile.pack())
                }
                Auth.Fetched.SignedOut -> signOut()
                Auth.Fetched.Offline -> {}
            }
        }
    }

    fun createTable() = sit { Lobby.create(http, player, look, goal) }

    fun joinTable() {
        val code = Lobby.codeFrom(invite) ?: return
        if (table?.code == code) returnToTable() else sit { Lobby.join(http, player, look, code) }
    }

    private fun sit(ask: suspend () -> Lobby.Answer) {
        val scope = scope ?: return
        if (busy) return
        if (player.isBlank()) {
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
        game = Online(seat, http, scope, store, platform.clock)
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
        refresh()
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
        val token = state.token
        // صفحه سایت تمام جای گوشی را می‌گیرد و کوچک و بزرگ نمی‌شود
        if (state.me && token != null && game == null) MePage(state, strings, token)
        else BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val density = min(constraints.maxWidth / STAGE_W, constraints.maxHeight / STAGE_H)
            CompositionLocalProvider(
                LocalDensity provides Density(density, 1f),
                // جای‌ها روی میز چپ به راست حساب می‌شود؛ متن فارسی خودش راست به چپ خوانده می‌شود
                LocalLayoutDirection provides LayoutDirection.Ltr,
                LocalArt provides state.art,
            ) {
                Box(Modifier.size(STAGE_W.dp, STAGE_H.dp)) {
                    if (game == null) HomeScreen(state, strings) else TableScreen(state, game, strings)
                }
            }
        }
    }
}
