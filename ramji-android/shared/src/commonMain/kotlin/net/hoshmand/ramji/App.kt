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
    /** پخش صدا؛ null یعنی این سکو هنوز صدا ندارد. */
    val speaker: Speaker? = null,
    /** میکروفون و اتصال مستقیم؛ null یعنی این سکو هنوز گپ صوتی ندارد. */
    val voice: VoiceGear? = null,
    /** یک فایل از سرور (عکس طرح‌ها). */
    val load: suspend (String) -> ByteArray? = { null },
    /** همان عکس، تنها اگر پیش‌تر بارگیری شده و در گوشی مانده باشد. */
    val saved: suspend (String) -> ByteArray? = { null },
    /** اتصال گوشی به گوشی و دوربین برای بازی بدون انترنت؛ null یعنی این سکو هنوز ندارد. */
    val near: NearGear? = null,
    /** ورود داخلی گوشی (فقط اندروید)؛ null یعنی مرورگر. */
    val google: NativeSignIn? = null,
    /** عکسی از گوشی، مربع ۱۹۲ پیکسلی (data:image/jpeg)؛ null یعنی هیچ برگزیده نشد. */
    val photo: (suspend () -> Photo)? = null,
    /** نسخه اپ، برای پای صفحه «من». */
    val version: String = "",
    /** نام کوکی نشست؛ فقط آزمایش روی http نام دیگری دارد. */
    val cookie: String = "__Host-rs",
)

/** صفحه طراحی ۴۱۲×۸۰۰ مثل سایت؛ در هر گوشی به یک نسبت بزرگ یا کوچک می‌شود. */
const val STAGE_W = 412f
const val STAGE_H = 800f

class AppState(val platform: Platform) {
    private val store = platform.store
    private val http: Http = SignedHttp(platform.http, platform.cookie) { token }
    internal val art = Art(platform.load, platform.saved)
    val sounds = Sounds(store, platform.speaker)
    val mutes = Mutes(store)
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
    init { mutes.blocked = live?.blocked.orEmpty() }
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
    var game by mutableStateOf<Play?>(null)
        private set
    private val dice = Dice(platform.random)
    var hasSaved by mutableStateOf(Game.saved(store, platform.clock, dice) != null)
        private set
    var name by mutableStateOf(store.get("name").orEmpty())
        private set
    /** میز آنلاینی که جایتان آنجا مانده. */
    var table by mutableStateOf(savedSeat())
        private set
    /** صفحه باز بیرون از میز: menu، friends، prof، bet یا arena. */
    var page by mutableStateOf("menu")
        private set
    /** دوستی که صفحه‌اش باز است. */
    var friend by mutableStateOf("")
        private set
    /** رهنمای دوست شدن باز است. */
    var guide by mutableStateOf(false)
    /** کسی که گزارش یا مسدود می‌شود. */
    var report by mutableStateOf<Friend?>(null)
    /** طول بازی: در میدان‌ها ۵۰ و سر میز دوستان ۱۰۰، تا کسی چیز دیگری برگزیند. */
    var arenaGoal by mutableStateOf(store.get("goal.arena")?.toIntOrNull()?.takeIf { it == 50 || it == 100 } ?: 50)
        private set
    var tableGoal by mutableStateOf(store.get("goal.table")?.toIntOrNull()?.takeIf { it == 50 || it == 100 } ?: 100)
        private set
    /** میز دوستان با شرط سکه است. */
    var staked by mutableStateOf(false)
    var stake by mutableStateOf(store.get("stake")?.toIntOrNull()?.takeIf { it in STAKES } ?: 100)
    var busy by mutableStateOf(false)
        private set
    internal var scope: CoroutineScope? = null
    private var hiddenAt = 0L
    /** بازی بدون انترنت با دوستان. */
    val near = platform.near?.let { Near(this, it) }
    internal val offGrid get() = near?.playing == true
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

    /** کارت‌های دست هنگام چیدن: بزرگ در سه ردیف، یا دو ردیف. */
    var bigCards by mutableStateOf(store.get("cards.big") == "1")
        private set
    fun cardSize(big: Boolean) {
        bigCards = big
        store.put("cards.big", if (big) "1" else null)
    }

    fun language(persian: Boolean) {
        fa = persian
        store.put("lang", if (persian) "fa" else "en")
    }

    fun arenaTo(points: Int) {
        arenaGoal = points
        store.put("goal.arena", "$points")
    }

    fun tableTo(points: Int) {
        tableGoal = points
        store.put("goal.table", "$points")
    }

    /** کارت «با کامپیوتر»: بازی نیمه‌کاره هست، پس پرسیده می‌شود ادامه یا بازی جدید. */
    var choosing by mutableStateOf<List<Int>?>(null)

    fun playComputer() {
        val old = Game.saved(store, platform.clock, dice)
        if (old != null) choosing = old.table.total.toList() else newGame()
    }

    fun newGame() {
        choosing = null
        game = Game.new(store, platform.clock, if (store.get("goal.solo") == "50") 50 else 100, dice)
    }

    fun resume() {
        choosing = null
        game = Game.saved(store, platform.clock, dice)
        if (game == null) newGame()
    }

    /** خانه: بازی با کامپیوتر ذخیره می‌ماند. */
    fun leave() {
        near?.drop()
        (game as? Game)?.let {
            it.save()
            hasSaved = !it.over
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

    fun openMenu() = go("menu")

    /** صفحه دیگری باز می‌شود (go در سایت). */
    fun go(id: String) {
        choosing = null
        me = null
        note = null
        report = null
        page = if (id in listOf("friends", "prof") && token == null) "menu" else id
        refresh()
        if (page == "friends") firstGuide()
    }

    fun openCreate() = go("bet")
    fun openArena() = go("arena")
    fun openNear() { if (near != null) near.open() else say(strings.soon) }

    /** سر میز بی‌انترنت نشستم. */
    internal fun sitNear(online: Online) {
        choosing = null
        me = null
        note = null
        (game as? Game)?.save()
        game = online
    }

    /** میز بی‌انترنت تمام شد. */
    internal fun nearEnded(why: String?) {
        game = null
        me = null
        go("menu")
        if (why != null) say(why)
    }
    fun openFriends() = go("friends")

    fun openFriend(id: String) {
        friend = id
        go("prof")
    }

    /** دعوت از صفحه دوست: میزی برای او ساخته می‌شود. */
    fun inviteFriend(id: String) {
        picks = listOf(id)
        go("bet")
    }

    /** رهنما برای هر حساب یک بار خودش باز می‌شود. */
    private fun firstGuide() {
        val id = live?.id?.ifEmpty { null } ?: return
        val seen = store.get("guide").orEmpty().split(' ')
        if (id in seen) return
        store.put("guide", (seen + id).takeLast(20).joinToString(" ").trim())
        guide = true
    }

    /**
     * کاری روی حساب (acc در سایت): حال تازه حساب نشان داده می‌شود و خطا گفته می‌شود.
     * پاسخ: واژه سرور، یا err و login.
     */
    suspend fun act(kind: String, vararg values: Pair<String, String>): String = reply(kind, *values).let { if (it.error.isEmpty()) it.word else if (it.error == "login") "login" else "err" }

    private suspend fun reply(kind: String, vararg values: Pair<String, String>): AccountReply {
        val asked = token
        val r = accountAct(http, kind, mapOf(*values))
        if (asked != token) return r
        when {
            r.error == "login" -> signOut()
            r.error == "pic" -> tell(strings.badPhoto)
            r.error.isNotEmpty() -> tell(strings.error(if (r.error == "slow") "slow" else "net"))
            r.user != null -> hold(Auth.account(r.user))
        }
        return r
    }

    fun launch(block: suspend () -> Unit) {
        scope?.launch { block() }
    }

    /** پیام روی میز یا بالای صفحه. */
    internal fun tell(text: String) {
        val game = game
        if (game != null && game.view.stage != Stage.LOBBY) game.board.tell(text) else say(text)
    }

    fun takeGift() {
        if (busy) return
        busy = true
        launch {
            if (act("daily") == "got") {
                sounds.play("gift")
                say(strings.giftTaken)
            }
            busy = false
        }
    }

    fun acceptInvite(from: Friend) {
        launch { accountAct(http, "uninv", mapOf("id" to from.id)) }
        join(from.code)
    }

    /** نتیجه درخواست دوستی. */
    private fun asked(word: String) {
        strings.asked(word)?.let(::tell)
    }

    /** دوست شدن با کسی که سر همین میز است. */
    suspend fun befriend(game: Online, shown: Int) = asked(act("seat", "c" to game.seat.code, "i" to "${game.place(shown)}"))

    suspend fun addFriend(pid: String): String = act("add", "x" to pid).also(::asked)

    /** جستجوی دوست با شناسه؛ null یعنی یافت نشد یا خطا گفته شد. */
    suspend fun find(pid: String): Pair<Boolean, Found?> = reply("find", "x" to pid).let { (it.word == "none") to it.found }

    /** لینک دوستی من. */
    val friendLink get() = live?.link?.ifEmpty { null }?.let { "ramji.hoshmand.net/f/$it" }

    private var link: String? = null
    private fun linkPending() {
        val code = link ?: return
        if (token == null) return
        link = null
        launch { asked(act("link", "x" to code)) }
    }

    /** کسی روی لینک دعوت زده است. */
    fun openLink(link: String) {
        if (link.startsWith("net.hoshmand.ramji://auth")) return signedBack(link)
        FRIEND_LINK.find(link)?.let {
            this.link = it.groupValues[1]
            when {
                token != null -> if (scope != null) linkPending()
                entered -> say(strings.friendNeedsGoogle)
            }
            return
        }
        val code = Lobby.codeFrom(link) ?: return
        fromLink = true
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
        join(code)
    }

    internal fun ready(scope: CoroutineScope) {
        this.scope = scope
        linkPending()
        // مثل سایت: اگر جایتان سر میزی مانده، بازی همان‌جا ادامه می‌یابد
        if (table != null && longAway()) quitTable()
        store.put("away.at", null)
        if (entered && pending != null) joinPending() else if (table != null && game == null) returnToTable()
        answer?.let { answer = null; signedBack(it) } ?: refresh()
    }

    /** «من»، یا یکی از صفحه‌های سایت که از آن (یا از منو) باز می‌شود. */
    fun openMe(page: String = "acct") {
        signFailed = false
        note = null
        fromMenu = me == null
        me = page
        if (page == "acct") refresh()
    }
    private var fromMenu = false

    /** صفحه سایت بسته شد: به همان جا که از آن آمده بود. */
    fun closePage() {
        if (fromMenu || me == "acct") return openMenu()
        me = "acct"
        refresh()
    }

    /** سطرهای فهرست «من». */
    var links by mutableStateOf(MeLink.unpack(store.get("me.links")) ?: MeLink.unpack(MeLink.FIRST)!!)
        private set

    suspend fun refreshLinks() {
        val text = try {
            platform.http.send("GET", "/me.json", emptyMap(), null).takeIf { it.status == 200 }?.body
        } catch (e: kotlin.coroutines.cancellation.CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
        val fresh = MeLink.unpack(text) ?: return
        links = fresh
        store.put("me.links", text)
    }

    fun rename(text: String, done: () -> Unit) {
        val fresh = text.replace("\n", " ").trim().take(14)
        if (fresh.isEmpty()) return say(strings.error("name"))
        launch {
            if (token != null && act("name", "x" to fresh).isNotEmpty()) return@launch
            if (token == null) {
                name = fresh
                store.put("name", fresh)
            }
            say(strings.saved)
            done()
        }
    }

    fun choose(n: Int, done: () -> Unit) {
        launch {
            if (token != null && act("look", "x" to "$n").isNotEmpty()) return@launch
            if (token == null) {
                look = n
                store.put("look", "$n")
            }
            say(strings.saved)
            done()
        }
    }

    fun newPhoto() {
        val ask = platform.photo ?: return
        launch {
            when (val got = ask()) {
                Photo.None -> {}
                Photo.Bad -> say(strings.badPhoto)
                is Photo.Picked -> if (act("photo", "x" to got.data).isEmpty()) say(strings.saved)
            }
        }
    }

    fun showChairs(on: Boolean) {
        if (busy) return
        busy = true
        launch { act("show", "x" to if (on) "1" else "0"); busy = false }
    }

    /** خروج یا حذف حساب؛ مهمان بی سرور بیرون می‌رود. */
    fun leaveAccount(delete: Boolean) {
        if (token == null) return signOut()
        launch {
            if (act(if (delete) "delete" else "out").isEmpty()) {
                signOut()
                if (delete) say(strings.accountGone)
            }
        }
    }

    /** فرمانی که صفحه سایت به اپ می‌دهد. */
    fun command(what: String) {
        when (what) {
            "signout" -> signOut()
            "signin" -> signIn()
            "acct" -> if (me != "acct") closePage()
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
    internal fun meAddress(): String {
        // n: «من» در خود اپ است؛ با شناسه حساب، صفحه می‌داند حال ذخیره‌شده از همین کس است
        val who = if (token != null) "&n=${live?.id?.ifEmpty { null } ?: "1"}" else "&n=1&g=1"
        val card = if (token != null) "" else "#$look." + name.encodeToByteArray().joinToString("") { (it.toInt() and 0xFF).toString(16).padStart(2, '0') }
        return "https://ramji.hoshmand.net/?app=full&lang=${if (fa) "fa" else "en"}&p=acct$who$card${if (sounds.off) "&q=1" else ""}"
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
        page = "menu"
        me = null
        store.put("session", session)
        token = session
        refresh()
        linkPending()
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
        mutes.blocked = emptyList()
        guest = false
        me = null
        page = "menu"
        guide = false
        report = null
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
                is Auth.Fetched.Account -> hold(got)
                Auth.Fetched.SignedOut -> signOut()
                Auth.Fetched.Offline -> {}
            }
        }
    }

    /** حال تازه حساب؛ دعوت، درخواست یا دوست تازه همان دم گفته می‌شود. */
    private fun hold(got: Auth.Fetched.Account) {
        val was = live
        val now = got.live
        profile = got.profile
        store.put("profile", got.profile.pack())
        live = now
        mutes.blocked = now.blocked
        store.put("live", got.raw)
        near?.thumb()
        picks = picks.filter { id -> now.online.any { it.id == id } }
        if (page == "prof" && now.friends.none { it.id == friend }) page = "friends"
        if (was == null || was.id != now.id) return
        fun fresh(a: List<Friend>, b: List<Friend>) = b.firstOrNull { x -> a.none { it.id == x.id && it.code == x.code } }
        val invited = fresh(was.invites, now.invites)
        val asks = now.requests.firstOrNull { x -> was.requests.none { it.id == x.id } }
        val friend = now.friends.firstOrNull { x -> was.friends.none { it.id == x.id } }
        when {
            invited != null && (game as? Online)?.seat?.code != invited.code -> tell(strings.invitedTo(invited.name))
            asks != null -> tell(strings.wantsFriend(asks.name))
            friend != null -> tell(strings.nowFriends(friend.name))
        }
    }

    /** به هر دوست، دعوت چه وقت فرستاده شده. */
    val sent = androidx.compose.runtime.mutableStateMapOf<String, Long>()

    suspend fun invite(id: String, code: String) {
        sent[id] = platform.clock()
        if (act("invite", "id" to id, "c" to code) == "err") sent.remove(id)
    }

    /** میز باز می‌شود و دوستان برگزیده همان دم دعوت می‌شوند. */
    fun createTable() {
        val bet = if (staked) stake else 0
        if (staked) store.put("stake", "$stake")
        sit({ code ->
            if (bet > 0) sounds.play("bet")
            val asked = picks
            picks = emptyList()
            for (id in asked) invite(id, code)
            refresh()
        }) { Lobby.create(http, player, look, tableGoal, bet) }
    }

    fun join(code: String) {
        if (table?.code == code) return returnToTable()
        sit({ refresh() }) {
            val answer = Lobby.join(http, player, look, code)
            // میز پر است: حساب‌دار همان میز را تماشا می‌کند، اگر باز باشد
            if (answer is Lobby.Answer.Refused && answer.why == "full" && token != null)
                Lobby.watchTable(http, player, look, code).takeIf { it is Lobby.Answer.Sat } ?: answer
            else answer
        }
    }

    fun watchFriend(id: String) = sit({}) { Lobby.watch(http, player, look, id) }

    /** نشستن در میدان سکه، پس از بررسی سکه. */
    fun enterArena(number: Int, goal: Int = arenaGoal) {
        val coins = live?.coins
        if (token == null || coins == null) return say(strings.arenaLogin)
        val entry = ARENAS[number - 1]
        if (coins < entry) return say(strings.needCoins(entry - coins))
        sit({ sounds.play("bet"); refresh() }) { Lobby.arena(http, player, look, number, goal) }
    }

    /** کاری که پس از رفتن از میز می‌شود. */
    private var after: (() -> Unit)? = null

    /** لغو جستجو: سکه برمی‌گردد و فهرست میدان‌ها باز می‌شود. */
    fun cancelSearch(game: Online) {
        sounds.play("refund")
        after = { go("arena"); say(strings.coinsBack) }
        game.leave()
    }

    private fun arenaAgain(game: Online) {
        val number = game.view.arena
        val goal = game.view.goal
        after = {
            // ورودی تازه با شمار تازه سکه سنجیده می‌شود
            sit({ sounds.play("bet"); refresh() }) { Lobby.arena(http, player, look, number, goal) }
        }
        game.leave()
    }

    private fun sit(done: suspend (String) -> Unit, ask: suspend () -> Lobby.Answer) {
        val scope = scope ?: return
        if (busy) return
        if (player.isBlank()) return say(strings.error("name"))
        busy = true
        scope.launch {
            when (val answer = ask()) {
                is Lobby.Answer.Sat -> {
                    enter(answer.seat)
                    if (answer.returned) scope.launch { delay(1500); tell(strings.unfinished) }
                    scope.launch { done(answer.seat.code) }
                }
                is Lobby.Answer.Refused -> {
                    go("menu")
                    say(if (answer.why == "ban") strings.banned(live?.ban ?: 0) else strings.error(answer.why))
                }
            }
            busy = false
        }
    }

    private fun enter(seat: Seat) {
        val scope = scope ?: return
        table = seat
        store.put("online.seat", "${seat.code} ${seat.token}")
        after = null
        leave()
        game = Online(seat, http, scope, store, platform.clock, platform.voice).also { it.again = { arenaAgain(it) } }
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
        me = null
        val then = after
        after = null
        if (why == "left" && then != null) return then()
        page = if (why == "none") "arena" else "menu"
        refresh()
        if (why != "left") say(strings.error(why))
    }

    /**
     * کسی که ۱۰ دقیقه بیرون بوده، از مینو آغاز می‌کند. میز دوستان که هنوز شروع نشده می‌ماند،
     * چون شاید لینکش را می‌فرستاده؛ و کسی که با لینک آمده سر همان میز می‌رود.
     */
    private var fromLink = false
    private fun longAway(): Boolean {
        val at = store.get("away.at")?.toLongOrNull() ?: return false
        return !fromLink && platform.clock() - at >= REST
    }

    /** از میز آنلاین بیرون می‌شود؛ خبرش در پس‌زمینه به سرور می‌رسد. */
    private fun quitTable() {
        val seat = table ?: return
        val scope = scope ?: return
        val old = game as? Online ?: Online(seat, http, scope, store, platform.clock)
        table = null
        store.put("online.seat", null)
        after = null
        game = null
        old.leave()
    }

    /** برنامه از پیش چشم رفت / برگشت. */
    fun hidden() {
        near?.hidden()
        hiddenAt = platform.clock()
        fromLink = false
        store.put("away.at", if (offGrid || (game as? Online)?.view?.stage == Stage.LOBBY) null else "$hiddenAt")
        away = true
        sounds.hidden = true
        game?.save()
        (game as? Game)?.paused = true
        (game as? Online)?.hidden = true
    }

    /** اپ پیش چشم نیست. */
    internal var away = false
        private set

    fun shown() {
        away = false
        sounds.hidden = false
        refresh()
        (game as? Online)?.hidden = false
        if (hiddenAt == 0L) return
        val gone = platform.clock() - hiddenAt
        hiddenAt = 0
        if (offGrid) return
        val rest = longAway()
        store.put("away.at", null)
        if (!rest) {
            (game as? Game)?.resumeAfter(gone)
            return
        }
        if (game is Online) quitTable()
        // بازی با کامپیوتر همان دم بیرون رفتن ذخیره شده است
        (game as? Game)?.let { hasSaved = !it.over }
        game = null
        go("menu")
    }
}

@Composable
fun App(state: AppState) {
    val strings = remember(state.fa) { Strings(state.fa) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(state) { state.ready(scope) }
    val game = state.game
    if (game is Online) {
        LaunchedEffect(game) { game.run() }
        LaunchedEffect(game, game.ended) { game.ended?.let(state::tableEnded) }
    }
    if (game != null) {
        game.board.fa = state.fa
        game.board.big = state.bigCards
        game.sounds = state.sounds
        game.mutes = state.mutes
    }
    if (game is Game) {
        val profile = state.profile?.takeIf { state.token != null }
        val me = Person(state.player, look = state.face, pic = profile?.pic.orEmpty(), chair = profile?.chair ?: 1, frame = profile?.frame ?: 1, level = profile?.level ?: 0, title = state.live?.title ?: 0)
        LaunchedEffect(game, me) { game.me = me }
    }
    val won = game?.board?.won == true
    val back = Brush.linearGradient(listOf(Color(0xFF0C3A47), Ink.night, Ink.night))
    // رنگ زمینه تا لبه‌ها می‌رود ولی صفحه بازی زیر نوار ساعت و دکمه‌های گوشی نمی‌رود
    BoxWithConstraints(Modifier.fillMaxSize().background(back).windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))) {
        val page = state.me
        // گوشی باریک‌تر از ۳۶۰: همه صفحه یک اندازه کوچک می‌شود تا هیچ نوشته‌ای نشکند
        val narrow = (maxWidth / 360.dp).coerceAtMost(1f)
        // صفحه‌های سایت با اندازه واقعی گوشی چیده می‌شوند؛ تنها میز یک صفحه ثابت است که بزرگ و کوچک می‌شود
        CompositionLocalProvider(
            LocalDensity provides Density(LocalDensity.current.density * narrow, 1f),
            LocalLayoutDirection provides if (state.fa) LayoutDirection.Rtl else LayoutDirection.Ltr,
            LocalArt provides state.art,
            LocalReading provides if (state.fa) TextDirection.Rtl else TextDirection.Ltr,
        ) {
            // تا حال میز نرسیده، صفحه پیشین باز می‌ماند؛ پیش از آغاز، صفحه انتظار یا جستجو است
            val table = game?.takeIf { it !is Online || it.view.seats.any { p -> p != null } }
            if (state.token != null && game !is Game && !state.offGrid) LaunchedEffect(state.token, table == null || table.view.stage == Stage.LOBBY) {
                while (true) {
                    delay(if (table == null || table.view.stage == Stage.LOBBY) 20_000 else 60_000)
                    if (!state.away) state.refresh()
                }
            }
            if (table == null && page != null) MePage(state, strings, page)
            else if (table == null || table.view.stage == Stage.LOBBY && table is Online) {
                HomeScreen(state, strings, table as? Online)
            } else BoxWithConstraints(Modifier.fillMaxSize().drawBehind { air() }, contentAlignment = Alignment.Center) {
                val density = min(constraints.maxWidth / STAGE_W, constraints.maxHeight / STAGE_H)
                CompositionLocalProvider(
                    LocalDensity provides Density(density, 1f),
                    // جای‌ها روی میز چپ به راست حساب می‌شود؛ متن فارسی خودش راست به چپ خوانده می‌شود
                    LocalLayoutDirection provides LayoutDirection.Ltr,
                ) {
                    Box(Modifier.size(STAGE_W.dp, STAGE_H.dp)) {
                        TableScreen(state, table, strings)
                    }
                }
                if (won) CompositionLocalProvider(
                    LocalLayoutDirection provides if (state.fa) LayoutDirection.Rtl else LayoutDirection.Ltr,
                ) { WinPage(state, table, strings) }
                CompositionLocalProvider(
                    LocalLayoutDirection provides if (state.fa) LayoutDirection.Rtl else LayoutDirection.Ltr,
                ) { Panels(state, table, strings) }
            }
            state.near?.let { NearLayer(state, it, strings) }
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

private val FRIEND_LINK = Regex("^https://ramji\\.hoshmand\\.net/f/([\\w-]{12})$")
/** ورودی هشت میدان سکه، کم و بیش هر شرط؛ همان عددهای engine.js. */
val ARENAS = listOf(100, 200, 500, 1000, 10_000, 50_000, 100_000, 200_000)
val STAKES = 10..1_000_000
/** بیرون ماندن بیشتر از این، از مینو آغاز می‌شود. */
private const val REST = 600_000L
