package net.hoshmand.ramji

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.test.swipeUp
import java.io.File
import java.util.Collections
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image

/**
 * پنجره‌های میز: شکلک، پیام، کارت بازیکن، تماشاچی‌ها و خواست‌هایشان، بی‌صدا کردن و صداها.
 * سه حساب واقعی روی سرور محلی: من (لیدر)، کریم سر میز، و سیما که دوست من است و تماشا می‌کند.
 */
@OptIn(ExperimentalTestApi::class)
abstract class Room {
    private class As(private val http: Http, private val token: String) : Http {
        override suspend fun send(method: String, path: String, headers: Map<String, String>, body: String?) =
            http.send(method, path, if ("authorization" in headers) headers else headers + ("Cookie" to "rs=$token"), body)
    }

    protected fun panels(fa: Boolean) {
        val base = System.getenv("RAMJI_AUTH") ?: return println("RAMJI_AUTH is not set: room test skipped")
        val l = if (fa) "fa" else "en"
        val (myName, karim, sima) = if (fa) listOf("مریم", "کریم", "سیما") else listOf("Maryam", "Karim", "Sima")
        val seed = """
            const {DatabaseSync}=require('node:sqlite'),c=require('crypto'),d=new DatabaseSync(process.argv[1]);d.exec('PRAGMA busy_timeout=3000');
            const t=Date.now(),out=[];for(const [i,n] of process.argv.slice(2).map(decodeURIComponent).entries()){const id='room$l'+i+t,k=c.randomBytes(32).toString('base64url'),l=c.randomBytes(9).toString('base64url'),pid=String(20000000+c.randomInt(9e6));
            d.prepare('INSERT INTO users(id,name,prov,link,made,at,chk,pid,look,pts,gm,wn,hm) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?)').run(id,n,'google',l,t,t,t,pid,[4,3,6][i],[640,2140,100][i],[31,88,4][i],[14,35,1][i],[2,6,0][i]);
            d.prepare('INSERT INTO sess(h,uid,at) VALUES(?,?,?)').run(c.createHash('sha256').update(k).digest('hex'),id,t);out.push(id,k)}
            const p=[out[0],out[4]].sort();d.prepare('INSERT INTO friends(a,b) VALUES(?,?)').run(...p);console.log(out.join(' '))"""
        val made = ProcessBuilder("node", "--no-warnings", "-e", seed, System.getenv("RAMJI_DB")!!, *listOf(myName, karim, sima).map { java.net.URLEncoder.encode(it, "UTF-8") }.toTypedArray()).redirectError(ProcessBuilder.Redirect.INHERIT).start()
            .inputStream.readBytes().decodeToString().trim().split(' ')
        val (me, myKey, his, hisKey) = made
        val (her, herKey) = made.drop(4)
        val local = LocalHttp(base)
        val heard = Collections.synchronizedList(mutableListOf<String>())
        fun app(token: String) = AppState(
            Platform(
                MemoryStore().apply { put("lang", l); put("session", token); put("goal.table", "50") }, System::currentTimeMillis, local, share = { true }, cookie = "rs",
                load = { path -> runCatching { java.net.URI(base + path).toURL().readBytes() }.getOrNull() },
                speaker = { file, _, _, _, _ -> heard += file },
                voice = DeskVoice(1100, straight = false), random = secure,
            ),
        )
        val state = app(myKey)
        val hers = app(herKey)
        val s = Strings(fa)
        val other = CoroutineScope(Dispatchers.Default)
        try {
            runDesktopComposeUiTest(412, 800, testTimeout = 8.minutes) {
                mainClock.autoAdvance = false
                val shown = mutableStateOf(state)
                fun pass(ms: Long = 100) { mainClock.advanceTimeBy(ms, ignoreFrameDuration = true); Thread.sleep(20); waitForIdle() }
                fun until(what: String, seconds: Int = 30, done: () -> Boolean) {
                    val end = System.currentTimeMillis() + seconds * 1000
                    while (!done()) { assertTrue(System.currentTimeMillis() < end, "waited too long: $what (${shown.value.game?.view?.watchers} ${shown.value.game?.board?.toast} heard $heard)"); pass() }
                }
                fun has(tag: String) = onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
                fun tap(tag: String) { onNodeWithTag(tag).performClick(); repeat(4) { pass() } }
                fun shot(name: String, quiet: Int = 5) {
                    Zoom.now = 1f
                    repeat(quiet) { pass(150) }
                    File("build/shots").mkdirs()
                    File("build/shots/room-$l-$name.png").writeBytes(Image.makeFromBitmap(onRoot().captureToImage().asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)!!.bytes)
                    narrowLook("room-$l-$name")
                    Zoom.now = Zoom.SMALL
                    repeat(3) { mainClock.advanceTimeByFrame(); waitForIdle() }
                }
                setContent { Small { androidx.compose.runtime.key(shown.value) { App(shown.value) } } }
                until("I am signed in") { state.live != null && has("play") }

                // ---- با کمپیوتر: شکلک، پرواز، پاسخ، کارت‌ها، صدا
                tap("play")
                until("the cards are dealt", 60) { state.game?.board?.arranging == true || state.game?.view?.stage == Stage.REST }
                // صدای دیرمانده پخش نمی‌شود؛ روی کامپیوتر کند تا سه بازی فرصت دارد
                for (n in 1..2) {
                    if (heard.any { it.startsWith("cut") } && "owner1" in heard) break
                    state.leave(); pass(); state.newGame()
                    until("the cards are dealt again", 60) { state.game?.board?.arranging == true || state.game?.view?.stage == Stage.REST }
                }
                assertTrue(heard.any { it.startsWith("deal") } && heard.any { it.startsWith("cut") } && "owner1" in heard, "dealing is heard: $heard")
                assertFalse(has("chat") || has("eye") || has("mic"), "nobody to talk to")
                shot("solo")
                tap("face")
                shot("faces")
                tap("to0")
                tap("face🔥")
                assertEquals(2, state.game!!.flying.count { it.from == 0 }, "a face for everyone flies to both")
                assertTrue(state.game!!.panel == Panel.NONE)
                shot("fly", 2)
                until("the computer answers") { heard.count { it == "emoji1" } >= 3 }
                tap("seat1")
                assertTrue(has("card") && !has("mute"), "the card of a computer")
                shot("pccard")
                tap("closeCard")
                tap("seat0")
                until("my own statistics") { has("card") }
                shot("mycard")
                tap("closeCard")
                tap("sound")
                assertTrue(state.sounds.off && state.game!!.board.toast == state.game!!.board.words.soundOff)
                heard.clear()
                tap("face"); tap("face👏")
                assertTrue(heard.isEmpty(), "sounds are off")
                tap("sound")
                assertTrue(heard.any { it.startsWith("flip") }, "a card is heard when sounds come back")
                tap("scores"); tap("quit")
                if (state.game != null) tap("quit")
                until("home") { state.game == null }

                // ---- میز با دوستان
                tap("friends"); tap("stakefalse"); tap("make")
                until("the lobby") { has("rules") }
                val mine = state.game as Online
                val sat = runBlocking { Lobby.join(As(local, hisKey), karim, 3, mine.seat.code) } as Lobby.Answer.Sat
                val chair = Online(sat.seat, local, other, MemoryStore(), System::currentTimeMillis)
                val sitting = other.launch { chair.run() }
                until("Karim sits") { mine.view.seats.any { it?.uid == his } }
                assertTrue("seat1" in heard, "someone sitting down is heard")
                val karimSeat = mine.view.seats.indexOfFirst { it?.uid == his }
                val botSeat = 3 - karimSeat
                assertEquals("", runBlocking { mine.openWatching(true) })
                mine.addComputer(botSeat)
                until("the cards are dealt", 60) { mine.view.stage == Stage.BUILD && mine.board.arranging || mine.view.stage == Stage.REST }

                // سیما تماشا می‌کند
                val stand = runBlocking { Lobby.watch(As(local, herKey), sima, 6, me) } as Lobby.Answer.Sat
                val sheChair = Online(stand.seat, local, other, MemoryStore(), System::currentTimeMillis)
                val standing = other.launch { sheChair.run() }
                until("Sima is watching") { mine.view.watchers.any { it.uid == her } }
                until("told that she came", 5) { mine.board.toast == mine.board.words.comes(sima) }
                assertTrue(has("eye"))
                val number = mine.view.watchers.single().number

                // میکروفون من و کریم
                shot("micoff")
                tap("mic")
                until("my microphone is on") { mine.voice!!.on && mine.board.toast == mine.board.words.micOn }
                until("Karim sees it", 5) { chair.view.seats.any { it?.uid == me && it.mic } }
                runBlocking { chair.talk(true) }
                until("Karim's microphone is shown", 5) { has("talks$karimSeat") }
                assertFalse(has("talks0"), "my own badge is the button")
                shot("mic")
                tap("mic")
                until("off again", 5) { !mine.voice!!.on && chair.view.seats.none { it?.uid == me && it.mic } }
                runBlocking { chair.talk(false) }

                // پیام‌ها
                assertEquals("", runBlocking { chair.write(s.quick[5], 5) })
                until("the message is counted") { has("unread") && has("say$karimSeat") }
                assertTrue("message1" in heard)
                shot("said")
                tap("chat")
                assertFalse(has("unread"))
                tap("quick1")
                until("Karim hears me") { chair.said.any { it.quick == 1 && it.name == myName } }
                until("my own words are listed as mine") { mine.said.any { it.mine && it.quick == 1 } }
                shot("mine")
                runBlocking { chair.write(if (fa) "سلام مریم جان، خوش آمدی" else "Hi Maryam, good to see you here tonight") }
                until("two messages from Karim") { mine.said.count { !it.mine } == 2 }
                tap("chat")
                onNodeWithTag("message").performTextInput(if (fa) "تشکر" else "Thanks")
                pass()
                shot("talk")
                tap("send")
                until("my typed words arrive") { chair.said.any { it.text == (if (fa) "تشکر" else "Thanks") } }
                assertEquals("", mine.draft)

                // کارت کریم، بی‌صدا کردنش
                tap("seat$karimSeat")
                until("his statistics") { has("befriend") && has("card") && state.game!!.aim == karimSeat }
                repeat(6) { pass() }
                shot("card")
                onRoot().performTouchInput { swipeUp(bottom * .95f, bottom * .3f) }
                pass(400)
                shot("card2")
                tap("mute")
                assertTrue(state.mutes.has(his, karim))
                val before = mine.said.size
                runBlocking { chair.write("x"); chair.throwFace("🎉", -1) }
                repeat(25) { pass() }
                assertTrue(mine.said.size == before && mine.flying.none { it.from == karimSeat }, "a muted player is not heard")
                tap("mute")
                tap("befriend")
                until("the request is sent") { state.live!!.asked.contains(his) }
                tap("closeCard")
                runBlocking { chair.throwFace("🌹", -1) }
                until("his face flies to both") { mine.flying.count { it.from == karimSeat } == 2 }

                // خواست سیما از لیدر
                assertEquals("", runBlocking { sheChair.wish("mic") })
                until("the leader is asked") { has("question") }
                assertTrue("request1" in heard)
                shot("ask")
                tap("yes")
                until("she may talk") { mine.view.watchers.single().mayTalk && !has("question") }
                until("she is told") { sheChair.view.myself?.mayTalk == true }
                tap("eye")
                shot("room")
                tap("seatHim$number")
                until("she sits next round") { mine.view.watchers.single().seat == botSeat }
                assertFalse(mine.view.freeSeat)
                shot("room2")
                tap("unseat$number")
                until("not any more") { mine.view.watchers.single().seat == -1 }
                tap("mixRoom")
                until("everyone talks together") { mine.view.mix }
                tap("report$number")
                assertTrue(has("reportSheet"))
                shot("report")
                tap("closeReport")

                // لیدری به کریم داده می‌شود
                tap("seat$karimSeat")
                tap("lead")
                until("Karim is asked") { chair.view.offer?.to == 0 }
                assertEquals("", runBlocking { chair.takeLead(true) })
                until("Karim leads") { mine.view.lead == karimSeat }
                until("everyone is told", 5) { mine.board.toast == mine.board.words.leads(karim) }

                // گوشی کریم قطع می‌شود: حلقه زمان، و با دو بار زدن کامپیوتر به جایش
                sitting.cancel()
                until("he is offline", 70) { !mine.view.seats[karimSeat]!!.present }
                until("told that he is offline", 5) { mine.board.toast == mine.board.words.awayTap(karimSeat) }
                until("the ring of time", 5) { has("ring") }
                shot("offline")
                tap("seat$karimSeat")
                assertFalse(has("card"), "no card for someone who is offline")
                assertEquals(mine.board.words.subAsk(karimSeat), mine.board.toast)
                tap("seat$karimSeat")
                until("a computer plays for him") { mine.view.seats[karimSeat]!!.bot > 0 }
                until("someone leaving is heard", 5) { "leave1" in heard }
                shot("left")

                // از چشم تماشاچی؛ میز من بی‌صفحه ادامه می‌دهد
                standing.cancel()
                shown.value = hers
                until("her menu") { hers.live != null && has("play") }
                hers.watchFriend(me)
                val chief = Online(mine.seat, local, other, MemoryStore(), System::currentTimeMillis)
                other.launch { chief.run() }
                until("her table") { has("scores") && has("eye") }
                assertFalse(has("face"), "a watcher throws no faces")
                val she = hers.game as Online
                assertEquals("", runBlocking { chief.letTalk(chief.view.watchers.single().number, false) })
                until("her earlier permission is taken back") { she.view.myself?.mayTalk == false && she.board.toast == she.board.words.talkOff }
                tap("mic")
                assertEquals(she.board.words.micAsk, she.board.toast)
                assertTrue(!she.voice!!.on && chief.view.watchers.single().wish == "", "the first tap only explains")
                shot("locked")
                tap("mic")
                until("the leader sees her wish to talk") { chief.view.watchers.single().wish == "mic" }
                chief.view.watchers.single().number.let { n ->
                    assertEquals("", runBlocking { chief.answer(n, true) })
                    until("she is told she may talk") { she.board.toast == she.board.words.mayTalk }
                    tap("mic")
                    until("the leader sees her talking") { she.voice!!.on && chief.view.watchers.single().talking }
                    assertEquals("", runBlocking { chief.letTalk(n, false) })
                    until("her voice is closed") { !she.voice!!.on && she.board.toast == she.board.words.talkOff }
                }
                tap("chat")
                tap("quick0")
                until("the leader reads the watcher") { chief.said.any { it.from > 2 && it.name == sima && it.quick == 0 } }
                tap("eye")
                assertTrue(has("wishSeat") && has("wishMic") && has("stopWatching") && !has("openRoom"))
                shot("watcher")
                tap("wishSeat")
                until("the leader sees her wish") { chief.view.watchers.single().wish == "seat" }
                val now = chief.view.watchers.single().number
                assertEquals("", runBlocking { chief.answer(now, true) })
                until("she is told she sits") { (she.view.myself?.seat ?: -1) >= 0 && she.board.toast == she.board.words.sitSoon }
                assertEquals("", runBlocking { chief.sendOut(now) })
                until("she is sent out") { hers.game == null }
            }
        } finally {
            other.cancel()
        }
    }
}

class EnglishRoomTest : Room() { @Test fun `panels of the table`() = panels(false) }
class PersianRoomTest : Room() { @Test fun `panels of the table`() = panels(true) }
