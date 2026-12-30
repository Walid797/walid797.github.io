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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.min
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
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
    /** سکه، دوستان، دعوت‌ها و ماموریت‌ها؛ آخرین چیزی که سرور گفته. */
    var live by mutableStateOf(Live.unpack(store.get("live")).takeIf { store.get("session") != null })
        private set
    /** صفحه حساب که باز است (acct، learn، quest، gifts)، یا null. */
    var me by mutableStateOf<String?>(null)
        private set
    /** «ورود به عنوان مهمان» زده شده. */
    private var guest by mutableStateOf(store.get("guest") == "1" || !store.get("name").isNullOrBlank())
    val entered get() = token != null || guest
    /** دوستان آنلاینی که پیش از باز کردن میز برگزیده شده‌اند. */
    var picks by mutableStateOf(listOf<String>())
        private set
    /** پیام کوتاه بالای صفحه. */
    var note by mutableStateOf<String?>(null)
        private set
    private var learned by mutableStateOf(store.get("learned") == "1")
    private val strings get() = Strings(fa)
    var signingIn by mutableStateOf(false)
        private set
    var signFailed by mutableStateOf(false)
        private set
    /** نامی که سر میز دیده می‌شود: نام حساب، وگرنه نام مهمان. */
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
    private var look by mutableStateOf(store.get("look")?.toIntOrNull() ?: Random.nextInt(12).also { store.put("look", "$it") })
    val face get() = profile?.look?.takeIf { token != null } ?: look
    /** تازه‌کار: هنوز نه آموزش را دیده و نه یک بازی را تمام کرده است. */
    val fresh get() = !learned && store.get("pc.games") == null && (token == null || live?.games == 0)
    /** کسی با لینک دعوت آمده و هنوز وارد نشده است. */
    val invited get() = pending != null && !entered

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

    /** یک بازی با کامپیوتر تمام شد؛ پوینت کامپیوتر جدا از لیول است و روی همین گوشی می‌ماند. */
    fun soloWon(place: Int) {
        val at = game?.view?.roundAt ?: return
        if (store.get("pc.at") == "$at") return
        fun add(key: String, n: Int) = store.put(key, "${(store.get(key)?.toIntOrNull() ?: 0) + n}")
        store.put("pc.at", "$at")
        add("pc.points", listOf(5, 2, 0)[place])
        add("pc.won", if (place == 0) 1 else 0)
    }

    /** نام مهمان، مثل سایت: مهمان ۵۲۵. */
    fun enterAsGuest() {
        if (name.isBlank()) {
            name = strings.guest(100 + Random.nextInt(900))
            store.put("name", name)
        }
        guest = true
        store.put("guest", "1")
        joinPending()
    }

    fun say(text: String) {
        note = text
        val scope = scope ?: return
        noteTimer?.cancel()
        noteTimer = scope.launch { delay(5500); note = null }
    }
    private var noteTimer: Job? = null

    /** دوستی را روی چوکی خالی می‌نشاند یا برمی‌دارد (دو نفر آخر می‌مانند). */
    fun pick(id: String) {
        picks = if (id in picks) picks - id else picks.takeLast(1) + id
    }

    fun fillSeat() {
        val next = live?.online?.firstOrNull { it.id !in picks }
        if (next != null) picks = picks + next.id else openCreate()
    }

    fun openMenu() {
        me = null
        friends = false
        refresh()
    }

    fun openCreate() = openFriends()

    // این دو صفحه هنوز از سایت به اپ آورده نشده است
    fun openArena() = say(strings.soon)
    fun openNear() = say(strings.soon)

    fun takeGift() {
        val scope = scope ?: return
        if (busy) return
        busy = true
        scope.launch {
            when (accountAct(http, "daily")) {
                "got" -> say(strings.giftTaken)
                "net" -> say(strings.error("net"))
            }
            busy = false
            refresh()
        }
    }

    fun acceptInvite(from: Friend) {
        scope?.launch { accountAct(http, "uninv", "id" to from.id) }
        invite = from.code
        joinTable()
    }

    fun openFriends() {
        failure = null
        me = null
        note = null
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
        me = null
        pending = code
        if (entered && scope != null) joinPending()
    }

    /** لینکی که پیش از ورود یا آماده شدن صفحه رسیده. */
    private var pending by mutableStateOf<String?>(null)
    private fun joinPending() {
        val code = pending ?: return
        pending = null
        invite = code
        joinTable()
    }

    internal fun ready(scope: CoroutineScope) {
        this.scope = scope
        // مثل سایت: اگر جایتان سر میزی مانده، بازی همان‌جا ادامه می‌یابد
        if (entered && pending != null) joinPending() else if (table != null && game == null) returnToTable()
        answer?.let { answer = null; signedBack(it) } ?: refresh()
    }

    /** «من» از سایت، یا یکی از صفحه‌های آن. */
    fun openMe(page: String = "acct") {
        signFailed = false
        friends = false
        note = null
        me = page
    }

    /** فرمانی که صفحه سایت به اپ می‌دهد. */
    fun command(what: String) {
        when (what) {
            "signout" -> signOut()
            "signin" -> signIn()
            "menu" -> openMenu()
            "friends" -> openFriends()
            "lang-fa" -> language(true)
            "lang-en" -> language(false)
            // پایان آموزش: بازی با کامپیوتر، مثل سایت
            "play" -> {
                learned = true
                store.put("learned", "1")
                me = null
                resume()
            }
            // گوگل اجازه وصل کردن درایو را داخل اپ نمی‌دهد؛ صاحب بازی یک بار در سایت وصل می‌کند
            "drive" -> platform.browse("https://ramji.hoshmand.net/")
            else -> if (what.startsWith("guest?")) guestCard(what.removePrefix("guest?"))
        }
    }

    /** نام و چهره تازه مهمان از صفحه «من»: چهره.نام به شانزده‌شانزدهی. */
    private fun guestCard(text: String) {
        val number = text.substringBefore('.').toIntOrNull()?.takeIf { it in 0..11 } ?: return
        val hex = text.substringAfter('.', "")
        if (hex.length % 2 != 0) return
        val bytes = hex.chunked(2).map { (it.toIntOrNull(16) ?: return).toByte() }
        val fresh = bytes.toByteArray().decodeToString().replace("\n", " ").trim().take(14)
        if (fresh.isEmpty()) return
        name = fresh
        look = number
        store.put("name", fresh)
        store.put("look", "$number")
    }

    /** نشانی صفحه «من» برای همین کس. */
    internal fun meAddress(page: String): String {
        val who = if (token != null) "" else "&g=1"
        val card = if (token != null) "" else "#$look." + name.encodeToByteArray().joinToString("") { (it.toInt() and 0xFF).toString(16).padStart(2, '0') }
        return "https://ramji.hoshmand.net/?app=full&lang=${if (fa) "fa" else "en"}&p=$page$who$card"
    }

    fun closeMe() {
        me = null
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
        me = null
        store.put("session", session)
        token = session
        refresh()
        joinPending()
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
        if (code == null || verifier == null) {
            failedSign()
            return
        }
        if (signingIn) return
        signingIn = true
        scope.launch {
            val fresh = Auth.exchange(platform.http, code, verifier)
            if (fresh != null) {
                store.put("verifier", null)
                signedIn(fresh)
            } else failedSign()
            signingIn = false
        }
    }

    private fun failedSign() {
        signFailed = token == null
        if (signFailed && entered) say(strings.signFailed)
    }

    fun signOut() {
        scope?.launch { platform.google?.forget() }
        token = null
        profile = null
        live = null
        guest = false
        me = null
        friends = false
        picks = emptyList()
        store.put("guest", null)
        store.put("name", null)
        name = ""
        store.put("live", null)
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
                    live = got.live
                    store.put("live", got.raw)
                    picks = picks.filter { id -> got.live.online.any { it.id == id } }
                }
                Auth.Fetched.SignedOut -> signOut()
                Auth.Fetched.Offline -> {}
            }
        }
    }

    /** میز باز می‌شود و دوستان برگزیده همان دم دعوت می‌شوند. */
    fun createTable() = sit({ code ->
        val asked = picks
        picks = emptyList()
        for (id in asked) accountAct(http, "invite", "id" to id, "c" to code)
    }) { Lobby.create(http, player, look, goal) }

    fun joinTable() {
        val code = Lobby.codeFrom(invite) ?: return
        if (table?.code == code) returnToTable() else sit({}) { Lobby.join(http, player, look, code) }
    }

    private fun sit(after: suspend (String) -> Unit, ask: suspend () -> Lobby.Answer) {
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
                is Lobby.Answer.Sat -> {
                    enter(answer.seat)
                    scope.launch { after(answer.seat.code) }
                }
                is Lobby.Answer.Refused -> {
                    failure = answer.why
                    if (!friends) say(strings.error(answer.why))
                }
            }
            busy = false
        }
    }

    private fun enter(seat: Seat) {
        val scope = scope ?: return
        table = seat
        store.put("online.seat", "${seat.code} ${seat.token}")
        friends = false
        me = null
        note = null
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
        if (why != "left") say(strings.error(why))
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
    if (game != null) game.board.fa = state.fa
    if (game is Game) {
        val profile = state.profile?.takeIf { state.token != null }
        val me = Person(state.player, look = state.face, pic = profile?.pic.orEmpty(), chair = profile?.chair ?: 1, frame = profile?.frame ?: 1)
        LaunchedEffect(game, me) { game.me = me }
    }
    val won = game?.board?.won == true
    val back = Brush.linearGradient(listOf(Color(0xFF0C3A47), Ink.night, Ink.night))
    // رنگ زمینه تا لبه‌ها می‌رود ولی صفحه بازی زیر نوار ساعت و دکمه‌های گوشی نمی‌رود
    Box(Modifier.fillMaxSize().background(back).windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))) {
        val page = state.me
        // صفحه‌های سایت با اندازه واقعی گوشی چیده می‌شوند؛ تنها میز یک صفحه ثابت است که بزرگ و کوچک می‌شود
        CompositionLocalProvider(
            LocalDensity provides Density(LocalDensity.current.density, 1f),
            LocalLayoutDirection provides if (state.fa) LayoutDirection.Rtl else LayoutDirection.Ltr,
            LocalArt provides state.art,
            LocalReading provides if (state.fa) TextDirection.Rtl else TextDirection.Ltr,
        ) {
            if (game == null && page != null) MePage(state, strings, page)
            else if (game == null && !state.friends) {
                HomeScreen(state, strings)
                if (state.token != null) LaunchedEffect(state.token) { while (true) { delay(20_000); state.refresh() } }
            } else BoxWithConstraints(Modifier.fillMaxSize().then(if (game != null) Modifier.drawBehind { air() } else Modifier), contentAlignment = Alignment.Center) {
                val density = min(constraints.maxWidth / STAGE_W, constraints.maxHeight / STAGE_H)
                CompositionLocalProvider(
                    LocalDensity provides Density(density, 1f),
                    // جای‌ها روی میز چپ به راست حساب می‌شود؛ متن فارسی خودش راست به چپ خوانده می‌شود
                    LocalLayoutDirection provides LayoutDirection.Ltr,
                ) {
                    Box(Modifier.size(STAGE_W.dp, STAGE_H.dp)) {
                        if (game != null) TableScreen(state, game, strings) else {
                            state.platform.backHandler(true) { state.closeFriends() }
                            FriendsPanel(state, strings)
                        }
                    }
                }
                if (game != null && won) CompositionLocalProvider(
                    LocalLayoutDirection provides if (state.fa) LayoutDirection.Rtl else LayoutDirection.Ltr,
                ) { WinPage(state, game, strings) }
            }
        }
    }
}

/** نور آرام پشت میز (#air). */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.air() {
    val r = size.maxDimension * .65f
    drawCircle(Brush.radialGradient(0f to Color(0x661D7A8A), .58f to Color(0x001D7A8A), center = center, radius = r), r)
    val c = androidx.compose.ui.geometry.Offset(size.width * .85f, size.height * .75f)
    drawCircle(Brush.radialGradient(0f to Color(0x33FF6A55), .46f to Color(0x00FF6A55), center = c, radius = r), r, c)
}
