package net.hoshmand.ramji

import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.runComposeUiTest
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image

/** دو حساب واقعی روی سرور محلی: لینک دوستی، قبول، دعوت به میز، تماشا، حذف و مسدود کردن. */
@OptIn(ExperimentalTestApi::class)
class FriendsTest {
    /** درخواست‌هایی که با حساب [token] می‌رود. */
    private class As(private val http: Http, private val token: String) : Http {
        override suspend fun send(method: String, path: String, headers: Map<String, String>, body: String?) =
            http.send(method, path, if ("authorization" in headers) headers else headers + ("Cookie" to "rs=$token"), body)
    }

    @Test
    fun `two accounts become friends and play together`() {
        val base = System.getenv("RAMJI_AUTH") ?: return println("RAMJI_AUTH is not set: friends test skipped")
        val db = System.getenv("RAMJI_DB")!!
        // دو حساب تازه یکراست در پایگاه آزمایشی
        val seed = """
            const {DatabaseSync}=require('node:sqlite'),c=require('crypto'),d=new DatabaseSync(process.argv[1]);d.exec('PRAGMA busy_timeout=3000');
            const t=Date.now(),out=[];for(const n of ['Rahim','Sima']){const id=n+t,k=c.randomBytes(32).toString('base64url'),l=c.randomBytes(9).toString('base64url'),pid=String(20000000+c.randomInt(9e6));
            d.prepare('INSERT INTO users(id,name,prov,link,made,at,chk,pid) VALUES(?,?,?,?,?,?,?,?)').run(id,n,'google',l,t,t,t,pid);
            d.prepare('INSERT INTO sess(h,uid,at) VALUES(?,?,?)').run(c.createHash('sha256').update(k).digest('hex'),id,t);out.push(id,k,l,pid)}console.log(out.join(' '))"""
        val made = ProcessBuilder("node", "--no-warnings", "-e", seed, db).redirectError(ProcessBuilder.Redirect.INHERIT).start().inputStream.readBytes().decodeToString().trim().split(' ')
        val (me, mine) = made
        val (her, hers, herLink, herPid) = made.drop(4)
        val local = LocalHttp(base)
        val sima = As(local, hers)
        fun hers(kind: String, vararg v: Pair<String, String>) = runBlocking { accountAct(sima, kind, mapOf(*v)) }
        fun hersNow() = runBlocking { Live.of((Auth.profile(sima) as Auth.Fetched.Account).let { kotlinx.serialization.json.Json.parseToJsonElement(it.raw) as kotlinx.serialization.json.JsonObject }) }

        val state = AppState(Platform(MemoryStore().apply { put("lang", "en"); put("session", mine) }, System::currentTimeMillis, local, share = { true }, load = { path -> runCatching { java.net.URI(base + path).toURL().readBytes() }.getOrNull() }, cookie = "rs", random = secure))
        val s = Strings(false)
        val other = CoroutineScope(Dispatchers.Default)
        try {
            runComposeUiTest(testTimeout = 5.minutes) {
                mainClock.autoAdvance = false
                fun pass(ms: Long = 100) { mainClock.advanceTimeBy(ms, ignoreFrameDuration = true); Thread.sleep(20); waitForIdle() }
                fun until(what: String, done: () -> Boolean) {
                    val end = System.currentTimeMillis() + 30_000
                    while (!done()) { assertTrue(System.currentTimeMillis() < end, "waited too long: $what (note: ${state.note}, page: ${state.page}, live: ${state.live?.friends})"); pass() }
                }
                fun has(tag: String) = onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
                fun tap(tag: String) { onNodeWithTag(tag).performClick(); repeat(4) { pass() } }
                fun shot(name: String) {
                    Zoom.now = 1f
                    repeat(5) { pass(200) }
                    File("build/shots").mkdirs()
                    File("build/shots/two-$name.png").writeBytes(Image.makeFromBitmap(onRoot().captureToImage().asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)!!.bytes)
                    narrowLook("two-$name")
                    Zoom.now = Zoom.SMALL
                    repeat(3) { mainClock.advanceTimeByFrame(); waitForIdle() }
                }
                // کسی روی لینک دوستی زده و اپ باز شده
                state.openLink("https://ramji.hoshmand.net/f/$herLink")
                setContent { Small { App(state) } }
                pass(500)
                until("the request is sent") { state.note == s.asked("asked") }
                assertEquals(listOf("Rahim"), hersNow().requests.map { it.name })
                assertEquals("friends", hers("yes", "id" to me).word.ifEmpty { "friends" })
                runOnIdle { state.refresh() }
                until("we are friends") { state.live?.friends?.any { it.id == her } == true }
                assertEquals(s.nowFriends("Sima"), state.note)

                // شناسه‌اش را هم می‌شود جست
                tap("navFriends")
                if (state.guide) tap("closeGuide")
                onNodeWithTag("pid").performTextInput(herPid)
                pass()
                tap("search")
                pass(300)
                shot("friends")

                // دعوت: میز ساخته می‌شود و دعوت همان دم می‌رسد
                hersNow()
                runOnIdle { state.refresh() }
                until("she is online") { has("ask-$her") }
                tap("ask-$her")
                assertEquals(listOf(her), state.picks)
                tap("stakefalse")
                tap("make")
                until("the lobby opens") { has("rules") }
                until("she is invited") { hersNow().invites.isNotEmpty() }
                val code = hersNow().invites.single().code
                assertEquals((state.game as Online).seat.code, code)
                shot("lobby")
                val sat = runBlocking { Lobby.join(sima, "Sima", 3, code) } as Lobby.Answer.Sat
                until("she sits down") { state.game!!.view.seats.any { it?.uid == her } }
                val chair = Online(sat.seat, local, other, MemoryStore(), System::currentTimeMillis)
                other.launch { chair.run() }
                onRoot().performTouchInput { swipeUp(bottom * .9f, bottom * .2f) }
                pass(500)
                tap("away")
                until("I left") { state.game == null }

                // حالا او لیدر است و تماشا را باز می‌گذارد
                until("she leads") { chair.view.lead == 0 }
                other.launch { chair.openWatching(true) }
                chair.addComputer(1)
                chair.addComputer(2)
                until("the cards are dealt") { chair.view.stage == Stage.BUILD }
                runOnIdle { state.refresh() }
                tap("navFriends")
                until("her table can be watched") { runOnIdle { if (state.live?.friends?.any { it.watch } != true) state.refresh() }; pass(500); has("watch-$her") }
                tap("watch-$her")
                until("I watch her table") { state.game?.view?.let { it.watching && it.stage == Stage.BUILD } == true && has("scores") }
                assertTrue(state.game!!.view.cards.isEmpty(), "her hidden cards are never sent")
                repeat(30) { pass(200) }
                shot("watch")
                tap("scores")
                tap("quit")
                if (state.game != null) tap("quit")
                until("watching ended") { state.game == null && has("navFriends") }

                // گزارش و مسدود کردن
                tap("navFriends")
                until("she is in the list") { has("open-$her") }
                tap("open-$her")
                tap("report")
                tap("why-name")
                until("the report is sent") { !has("why-name") }
                tap("block")
                tap("block")
                until("she is blocked") { state.live?.friends?.isEmpty() == true && state.page == "friends" }
                assertEquals(s.blocked("Sima"), state.note)
            }
        } finally {
            other.cancel()
        }
    }
}
