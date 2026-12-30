package net.hoshmand.ramji

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import net.hoshmand.ramji.engine.Rules
import net.hoshmand.ramji.engine.SoloTable.Kind
import net.hoshmand.ramji.res.Res
import net.hoshmand.ramji.res.ava1
import net.hoshmand.ramji.res.ava10
import net.hoshmand.ramji.res.ava11
import net.hoshmand.ramji.res.ava12
import net.hoshmand.ramji.res.ava13
import net.hoshmand.ramji.res.ava14
import net.hoshmand.ramji.res.ava2
import net.hoshmand.ramji.res.ava3
import net.hoshmand.ramji.res.ava4
import net.hoshmand.ramji.res.ava5
import net.hoshmand.ramji.res.ava6
import net.hoshmand.ramji.res.ava7
import net.hoshmand.ramji.res.ava8
import net.hoshmand.ramji.res.ava9
import net.hoshmand.ramji.res.chair1
import net.hoshmand.ramji.res.chair2
import net.hoshmand.ramji.res.coin
import net.hoshmand.ramji.res.frame1
import net.hoshmand.ramji.res.frame2
import net.hoshmand.ramji.res.lead
import net.hoshmand.ramji.res.tall1
import org.jetbrains.compose.resources.painterResource
import androidx.compose.ui.graphics.shadow.Shadow as Glow

/* صفحه میز: همان لایه‌ها، جاها و رنگ‌های #stage در سایت (۴۱۲×۸۰۰). گرداننده آن Board است. */

private val Glass = Color(0xE604161C)
private val Hair = Color(0x47ECD8B4)
private val OnFelt = Shadow(Color(0xE6000000), Offset(0f, 2f), 9f)
private val HOME = listOf(120 to 631, 236 to 0, 4 to 0)

internal val AVATARS = listOf(
    Res.drawable.ava1, Res.drawable.ava2, Res.drawable.ava3, Res.drawable.ava4, Res.drawable.ava5, Res.drawable.ava6,
    Res.drawable.ava7, Res.drawable.ava8, Res.drawable.ava9, Res.drawable.ava10, Res.drawable.ava11, Res.drawable.ava12,
)

fun nameOf(person: Person?, seat: Int, s: Strings): String = when {
    person != null && person.bot > 0 -> s.computer(person.bot)
    seat == 0 -> s.you
    else -> person?.name.orEmpty()
}

@Composable
fun TableScreen(state: AppState, game: Play, s: Strings) {
    val board = game.board
    val w = board.words
    var sheet by remember(game) { mutableStateOf(false) }
    val online = game as? Online
    LaunchedEffect(game) { while (true) { game.tick(); board.tick(); delay(100) } }
    LaunchedEffect(board) { board.run() }
    // ساعت نقاشی تنها هنگام حرکت می‌رود؛ میز آرام، باتری نمی‌خورد
    LaunchedEffect(board) {
        while (true) {
            snapshotFlow { board.busyUntil }.first { it > game.time() }
            while (game.time() < board.busyUntil) withFrameNanos { board.frame = game.time() }
            board.frame = maxOf(game.time(), board.busyUntil)
        }
    }
    LaunchedEffect(board.toastId) { if (board.toast != null) { delay(4200); board.toastDone() } }
    online?.let { Comings(it, board) }
    // شکلک در پرواز، ساعت نقاشی را روشن نگه می‌دارد
    LaunchedEffect(game) { snapshotFlow { game.flying.maxOfOrNull { it.at } }.collect { if (it != null) board.awake(it + Fly.MS + 100) } }
    state.platform.keepAwake()
    state.platform.backHandler(true) {
        when {
            state.report != null -> state.report = null
            game.panel != Panel.NONE -> game.open(Panel.NONE)
            else -> sheet = !sheet
        }
    }
    fun toggle(panel: Panel) = game.open(if (game.panel == panel) Panel.NONE else panel)


    val view = game.view
    // در بازی آنلاین میز و پشت کارت لیدر، و با کامپیوتر طرح خودتان
    val back = if (online != null) view.back else state.profile?.back ?: 1
    val felt = if (online != null) view.table else state.profile?.table ?: 1
    CompositionLocalProvider(LocalCardBack provides remoteArt(if (back > 1) "/i/back$back.webp" else null)) {
        val art = rememberCardArt()
        Box(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().shaken(board)) {
                val touch: (Int) -> Unit = { seat -> touched(state, game, seat, s) }
                for (seat in 1..2) Chair(view, board, seat, touch)
                Box(Modifier.offset(16.dp, 132.dp).size(380.dp, 552.dp).dropShadow(RoundedCornerShape(150.dp), Glow(24.dp, Color(0xBB000000), offset = DpOffset(0.dp, 22.dp))))
                Image(remoteArt(if (view.arena > 0) "/i/talla${view.arena}.webp" else if (felt > 1) "/i/tall$felt.webp" else null) ?: painterResource(Res.drawable.tall1), null, Modifier.offset(3.dp, 114.dp).size(406.dp, 583.dp), contentScale = ContentScale.FillBounds)
                if (view.stage != Stage.LOBBY) Message(board)
                if (board.arranging) Trays(game, w)
                if (view.stage != Stage.LOBBY) Cards(board, art, above = false)
                Chair(view, board, 0, touch)
                if (board.arranging) Touch(board, game)
                for (seat in 0..2) Person(game, board, seat, touch)
                if (view.stage != Stage.LOBBY) {
                    Clock(game, board, s)
                    Pot(view, w, s)
                    Box(
                        Modifier.offset(164.dp, 18.dp).size(84.dp, 40.dp).tap { sheet = true }.dropShadow(RoundedCornerShape(20.dp), Glow(20.dp, Color(0x77000000), offset = DpOffset(0.dp, 8.dp)))
                            .background(Ink.pearl, RoundedCornerShape(20.dp)).testTag("scores"),
                        contentAlignment = Alignment.Center,
                    ) { Txt(w.scores, size = 14f, weight = W900, color = Ink.night) }
                    if (board.arranging) Tools(game, w)
                }
                val talk = online?.voice?.takeIf { !view.alone }
                if (talk != null) {
                    val locked = view.watching && view.myself?.mayTalk != true
                    RoundIcon(
                        listOf(Icons.mic), Modifier.offset(4.dp, 664.dp).testTag("mic").semantics { contentDescription = s.voice; selected = talk.on },
                        if (talk.on) Ink.night else if (locked) Color(0xFF9FB4B7) else Color(0xFF8AA3A7), if (talk.on) Ink.mint else Glass, locked,
                    ) { state.launch { if (talk.press()) wish(state, online, "mic", s) } }
                }
                RoundIcon(listOf(Icons.speaker, if (state.sounds.off) Icons.muted else Icons.waves), Modifier.offset(4.dp, if (talk != null) 612.dp else 664.dp).testTag("sound").semantics { contentDescription = s.sound }, if (state.sounds.off) Color(0xFF8AA3A7) else Ink.champ) {
                    state.sounds.toggle()
                    board.tell(if (state.sounds.off) w.soundOff else w.soundOn)
                    state.sounds.play("flip", 60)
                }
                if (!view.watching) RoundIcon(listOf(FACE), Modifier.offset(362.dp, 664.dp).testTag("face").semantics { contentDescription = s.emoji }) { toggle(Panel.FACES) }
                if (!view.alone) Box(Modifier.offset(362.dp, 612.dp)) {
                    RoundIcon(listOf(CHAT), Modifier.testTag("chat").semantics { contentDescription = s.chat }) { toggle(Panel.TALK) }
                    if (game.unread > 0) Box(
                        Modifier.align(Alignment.TopEnd).offset(4.dp, (-4).dp).pop(Unit, 400).heightIn(min = 22.dp).widthIn(min = 22.dp).background(Ink.coral, RoundedCornerShape(11.dp)).testTag("unread"),
                        contentAlignment = Alignment.Center,
                    ) { Txt(s.num(game.unread), size = 13f, weight = W900, line = 22f / 13, color = Color(0xFF2A0803)) }
                }
                if (view.stage != Stage.LOBBY && (view.boss || view.watching || view.watchers.isNotEmpty()) && !view.solo) Eye(view, s) { toggle(Panel.ROOM) }
                if (view.stage != Stage.LOBBY) {
                    Buttons(board, w, view.minusCost)
                    Cards(board, art, above = true)
                    Effects(board, w)
                }
                Bubbles(game, s)
                Flying(game)
            }
            board.toast?.let {
                Box(Modifier.fillMaxWidth().offset(y = 626.dp).zIndex(3f), contentAlignment = Alignment.TopCenter) {
                    Txt(
                        it, Modifier.pop(board.toastId).widthIn(max = 360.dp).dropShadow(RoundedCornerShape(20.dp), Glow(30.dp, Color(0x99000000), offset = DpOffset(0.dp, 12.dp)))
                            .background(Ink.pearl, RoundedCornerShape(20.dp)).padding(horizontal = 18.dp, vertical = 8.dp).testTag("toast"),
                        size = 15f, color = Ink.night, align = TextAlign.Center,
                    )
                }
            }
            if (sheet) Sheet(game, board, w, s, state.near, close = { sheet = false }) { if (online != null) online.leave() else state.leave() }
            if (online != null) Trouble(online, s)
        }
    }
}

/** قطع شدن، برگشت و رفتن دیگران، تماشاچی‌ها و لیدر نو؛ همان پیام‌های سایت (people و circle). */
@Composable
private fun Comings(game: Online, board: Board) {
    LaunchedEffect(game) {
        var old = game.view
        if (old.watching && (old.myself?.seat ?: -1) >= 0) launch { delay(1500); board.tell(board.words.sitSoon) }
        snapshotFlow { game.view }.collect { view ->
            val was = old
            old = view
            if (view.stage == Stage.LOBBY || was.stage == Stage.LOBBY) return@collect
            val w = board.words
            for (i in (if (view.watching) 0 else 1)..2) {
                val a = was.seats[i] ?: continue
                val b = view.seats[i] ?: continue
                if (a.bot == 0 && b.bot > 0) board.tell(
                    when {
                        view.boss && view.watchers.isNotEmpty() && b.name.isEmpty() -> w.freed(a.name)
                        b.name.isNotEmpty() -> w.subbed(a.name)
                        !a.present || was.kick > 0 -> w.outOfTime(a.name)
                        else -> w.left(a.name)
                    },
                )
                else if (a.bot > 0 && b.bot == 0) board.tell(w.cameBack(b.name))
                if (b.bot == 0 && !b.present && (a.present || a.bot > 0)) board.tell(if (view.bet > 0) w.awayBet(i) else w.awayTap(i))
            }
            val me = view.myself
            val mine = was.myself
            val came = view.watchers.find { x -> x.number != view.watcher && was.watchers.none { it.number == x.number && it.name == x.name } }
            val left = was.watchers.find { x -> x.number != view.watcher && x.number != was.watcher && view.watchers.none { it.number == x.number } && view.seats.none { it?.name == x.name } }
            when {
                was.lead != view.lead && view.lead >= 0 -> board.tell(if (view.boss) w.leadMe else w.leads(view.seats[view.lead]?.name.orEmpty()))
                me != null && mine != null && mine.mayTalk != me.mayTalk -> board.tell(if (me.mayTalk) w.mayTalk else w.talkOff)
                me != null && mine != null && mine.seat < 0 && me.seat >= 0 -> board.tell(w.sitSoon)
                came != null -> board.tell(w.comes(came.name))
                left != null -> board.tell(w.stopped(left.name))
            }
        }
    }
}

private fun Modifier.shaken(board: Board) = graphicsLayer {
    val u = (board.frame - board.quakeAt) / 500f
    if (board.quakeAt > 0 && u in 0f..1f) {
        val (x, y) = path(u, SHAKE)
        translationX = x * density
        translationY = y * density
    }
}
private val SHAKE = listOf(0f to 0f, -7f to 4f, 6f to -5f, -4f to 3f, 3f to -2f, 0f to 0f)
private fun path(u: Float, points: List<Pair<Float, Float>>): Pair<Float, Float> {
    val p = u.coerceIn(0f, 1f) * (points.size - 1)
    val i = p.toInt().coerceAtMost(points.size - 2)
    val f = p - i
    return points[i].first + (points[i + 1].first - points[i].first) * f to points[i].second + (points[i + 1].second - points[i].second) * f
}

@Composable
private fun chairOf(person: Person) =
    (if (person.bot > 0) person.bot else person.chair.coerceAtLeast(1)).let { n -> remoteArt(if (n > 2) "/i/chair$n.webp" else null) ?: painterResource(if (n == 2) Res.drawable.chair2 else Res.drawable.chair1) }

@Composable
private fun Chair(view: TableView, board: Board, seat: Int, touch: (Int) -> Unit) {
    val person = view.seats[seat] ?: return
    val (x, y) = HOME[seat]
    val art = chairOf(person)
    val glow = when (board.marks[seat].value) { Mark.OK -> Ink.mint; Mark.LEAD -> Color(0xFFFFDF95); Mark.NONE -> null }
    val place = Modifier.offset(x.dp, y.dp).size(172.dp)
    if (glow != null) for (r in listOf(12, 3)) Image(art, null, place.blur(r.dp, BlurredEdgeTreatment.Unbounded), colorFilter = ColorFilter.tint(glow))
    Image(art, null, place.clickable(remember { MutableInteractionSource() }, null) { touch(seat) })
}

/** چهره برگزیده، یا چهره خود کامپیوتر. */
internal fun portraitOf(bot: Int, look: Int) = when (bot) { 0 -> AVATARS[look.coerceIn(0, AVATARS.lastIndex)]; 2 -> Res.drawable.ava14; else -> Res.drawable.ava13 }

@Composable
internal fun frameOf(n: Int) = remoteArt(if (n > 2) "/i/frame$n.webp" else null) ?: painterResource(if (n == 2) Res.drawable.frame2 else Res.drawable.frame1)

/** عکس با قالبش؛ کامپیوتر چهره خودش را دارد. */
@Composable
fun Portrait(person: Person, size: Float, modifier: Modifier = Modifier, off: Boolean = false) {
    val shape = RoundedCornerShape(8.dp)
    val gray = if (off) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f); for (i in 0..14) if (i % 5 < 3) values[i] *= .7f }) else null
    Box(modifier.size(size.dp).dropShadow(shape, Glow(10.dp, Color(0xAA000000), offset = DpOffset(0.dp, 4.dp))).background(Ink.deep, shape)) {
        Image(painterResource(portraitOf(person.bot, person.look)), null, Modifier.fillMaxSize().clip(shape), colorFilter = gray)
        remoteArt(if (person.pic.isNotEmpty()) "/g/p/${person.pic}" else null)?.let { Image(it, null, Modifier.fillMaxSize().clip(shape), contentScale = ContentScale.Crop, colorFilter = gray) }
        Image(frameOf(if (person.bot > 0) person.bot else person.frame.coerceAtLeast(1)), null, Modifier.align(Alignment.Center).wrapContentSize(unbounded = true).requiredSize((size * 1.852f).dp), colorFilter = gray)
    }
}

@Composable
private fun BoxScope.Person(game: Play, board: Board, seat: Int, touch: (Int) -> Unit) {
    val view = game.view
    val person = view.seats[seat] ?: return
    val w = board.words
    val (x, y) = HOME[seat]
    val off = !person.present && person.bot == 0 && view.stage != Stage.LOBBY
    Portrait(
        person, 52f,
        Modifier.offset((x + 60).dp, (y + 44).dp).testTag("seat$seat").graphicsLayer { feel(board, seat) }.clickable(remember { MutableInteractionSource() }, null) { touch(seat) },
        off,
    )
    if (view.lead == seat && !view.solo) Image(painterResource(Res.drawable.lead), null, Modifier.offset((x + 19).dp, (y + 3).dp).width(50.dp).graphicsLayer { rotationZ = -17f }, contentScale = ContentScale.FillWidth)
    val lead = board.marks[seat].value == Mark.LEAD
    val shape = RoundedCornerShape(14.dp)
    // نام در میانه چوکی می‌نشیند، هر قدر هم که دراز باشد
    Box(Modifier.offset((x - 14).dp, (y + if (seat == 0) 114 else 117).dp).width(200.dp), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.dropShadow(shape, Glow(12.dp, Color(0x99000000), offset = DpOffset(0.dp, 5.dp))).background(if (lead) Ink.champ else Color(0xE604100F), shape)
                .border(1.dp, Color(0x80ECD8B4), shape).padding(start = 13.dp, end = 13.dp, top = 3.dp, bottom = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val name = nameAt(view, seat, w.fa)
            Txt(if (seat == 0 && !view.watching) w.you(person.name.ifEmpty { name }) else name, Modifier.testTag("name$seat"), size = 15f, weight = W900, line = 1.3f, color = if (lead) Ink.night else Ink.pearl, maxLines = 1)
            Txt(
                if (view.stage == Stage.LOBBY) "" else board.tags[seat].value, Modifier.testTag("tag$seat"), size = 12f, line = 1.733f, maxLines = 1,
                color = when (board.marks[seat].value) { Mark.LEAD -> Color(0xFF4B3F29); Mark.OK -> Ink.mint; Mark.NONE -> Ink.champ },
            )
        }
    }
    val gone = view.gone.getOrElse(seat) { 0L }
    val end = when {
        person.bot > 0 || view.stage == Stage.LOBBY -> 0L
        gone > 0 && (seat != 0 || view.watching) -> gone
        view.kick > 0 && !view.next[seat] && game.now >= view.kick - LAST -> view.kick
        else -> 0L
    }
    if (end > 0) Ring(end - game.now, if (end == gone) 120_000 else LAST, end != gone, w, Modifier.offset((x + 39).dp, (y + 23).dp))
    if (person.mic && person.bot == 0 && (seat != 0 || view.watching)) Box(
        Modifier.offset((x + 110).dp, (y + 82).dp).size(30.dp).background(Ink.night, CircleShape).padding(2.dp).background(Ink.mint, CircleShape).testTag("talks$seat"),
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.mic, 15.dp, Ink.night, line = 2.4f) }
    if (off) Box(Modifier.offset((x + 36).dp, (y + 14).dp).width(100.dp), contentAlignment = Alignment.TopCenter) {
        Txt(w.away, Modifier.background(Color(0xFFFFB3A7), RoundedCornerShape(10.dp)).padding(horizontal = 8.dp), size = 12f, weight = W600, line = 1.6f, color = Color(0xFF2A0803))
    }
}

/** حلقه زمان دور عکس: دو دقیقه برای برگشتن، یا دقیقه آخر پیش از بیرون شدن (.tm). */
@Composable
private fun Ring(left: Long, all: Long, last: Boolean, w: Words, modifier: Modifier) {
    val ms = left.coerceAtLeast(0)
    val sec = ((ms + 999) / 1000).toInt()
    Box(modifier.size(94.dp).drawBehind {
        val r = 42 * size.width / 92
        drawCircle(Color(0xFF02090C), r, style = Stroke(8 * size.width / 92))
        drawArc(
            if (sec <= 30 || last) Ink.coral else Color(0xFFFFD27A), -90f, 360f * minOf(1f, ms.toFloat() / all), false, Offset(center.x - r, center.y - r), Size(2 * r, 2 * r),
            style = Stroke(6 * size.width / 92, cap = androidx.compose.ui.graphics.StrokeCap.Round),
        )
    }.testTag("ring"), contentAlignment = Alignment.Center) {
        Txt("${w.n(sec / 60)}:${w.n(sec % 60 / 10)}${w.n(sec % 60 % 10)}", size = 20f, weight = W900, color = Color.White, shadow = Shadow(Color.Black, Offset(0f, 1f), 6f), direction = TextDirection.Ltr)
    }
}

/** زدن روی کسی: کارتش باز می‌شود؛ اگر قطع شده باشد، کامپیوتر به جایش می‌نشیند (دو بار زدن). */
private fun touched(state: AppState, game: Play, seat: Int, s: Strings) {
    val view = game.view
    val person = view.seats[seat] ?: return
    val board = game.board
    if (view.stage == Stage.LOBBY) return
    if (seat == 0 || view.watching || person.present || person.bot > 0 || game !is Online) {
        game.aim = seat
        return game.open(Panel.CARD)
    }
    if (view.bet > 0) return board.tell(board.words.awayBet(seat))
    if (board.sure(seat)) state.launch { if (game.substitute(seat) == "net") board.tell(s.error("net")) } else board.tell(board.words.subAsk(seat))
}

/** joy، sad و act از CSS. */
private fun androidx.compose.ui.graphics.GraphicsLayerScope.feel(board: Board, seat: Int) {
    val f = board.feels[seat].value ?: return
    val t = (board.frame - f.at).toFloat()
    if (t < 0) return
    when (f.mood) {
        Mood.JOY -> if (t < 1650) {
            val u = t % 550 / 550
            val (y, r) = when {
                u < .4f -> -11f * (u / .4f) to -5f * (u / .4f)
                u < .7f -> ((u - .4f) / .3f).let { -11f * (1 - it) to -5f + 9 * it }
                else -> 0f to 4f * (1 - (u - .7f) / .3f)
            }
            translationY = y * density
            rotationZ = r
            val k = if (u < .4f) 1 + .08f * u / .4f else 1 + .08f * (1 - (u - .4f) / .6f)
            scaleX = k; scaleY = k
        }
        Mood.SAD -> if (t < 840) sin(t % 420 / 420 * 2 * PI.toFloat()).let { translationX = -4 * it * density; rotationZ = -3 * it }
        Mood.ACT -> if (t < 500) { val k = 1 + .12f * sin(t / 500 * PI.toFloat()); scaleX = k; scaleY = k }
    }
}

@Composable
private fun Message(board: Board) {
    val tip = board.tip
    if (tip != null) Box(Modifier.offset(24.dp, 447.dp).width(364.dp), contentAlignment = Alignment.TopCenter) {
        Txt(tip, Modifier.testTag("tip"), size = 14f, color = Color.White, align = TextAlign.Center, shadow = OnFelt)
    } else Column(Modifier.offset(60.dp, 432.dp).width(292.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (board.title.isNotEmpty()) Txt(board.title, Modifier.testTag("title"), size = 24f, weight = W900, line = 1.35f, color = Ink.champ, align = TextAlign.Center, shadow = OnFelt)
        if (board.text.isNotEmpty()) Txt(board.text, size = 15f, color = Color(0xFFE2EEEE), align = TextAlign.Center, shadow = OnFelt)
    }
}

@Composable
private fun Trays(game: Play, w: Words) {
    val board = game.board
    val shape = RoundedCornerShape(16.dp)
    for (i in 0..4) {
        val cards = game.trays[i]
        val bad = game.isBad(cards)
        val now = game.current == i && cards.size < 3
        val full = cards.size == 3 && !bad
        val (x, y) = board.tray(i)
        val glow = if (bad) null else if (now) Glow(20.dp, Color(0x668FE6D2), 3.dp) else if (full) Glow(16.dp, Color(0x80FFD98A), 2.dp) else null
        var m = Modifier.offset((x - 49).dp, (y - 42).dp).size(98.dp, 84.dp)
        if (glow != null) m = m.drawBehind {
            // درخشش بیرون خانه؛ زیر خودش را تیره نمی‌کند
            val c = glow.color
            for (n in 1..7) {
                val d = (n * 2.2f).dp.toPx()
                drawRoundRect(c.copy(alpha = c.alpha * .17f), Offset(-d / 2, -d / 2), Size(size.width + d, size.height + d), CornerRadius(16.dp.toPx() + d / 2), style = Stroke(d))
            }
        }
        m = m.clip(shape)
        m = when {
            bad -> m.background(Color(0x40FF6A55)).border(2.5.dp, Ink.coral, shape)
            now -> m.background(Color(0x1F8FE6D2)).background(Inset).border(2.5.dp, Ink.mint, shape)
            full -> m.background(Color(0x1FFFD98A)).background(Inset).border(2.dp, Ink.gold, shape)
            else -> m.background(Brush.verticalGradient(listOf(Color(0x4D000000), Color(0x1F000000)))).background(Inset).border(1.5.dp, Color(0x8CECD8B4), shape)
        }
        Box(m.testTag("tray$i"), contentAlignment = Alignment.Center) {
            if (cards.isEmpty()) Txt(w.hand(i), size = 13f, weight = W800, color = if (now) Color(0xFFBFF5EA) else Ink.champ)
        }
    }
}
private val Inset = Brush.verticalGradient(0f to Color(0x80000000), .22f to Color(0x00000000))

/** انگشت روی کارت‌ها: زدن، یا کشیدن پس از ۸ پیکسل. */
@Composable
private fun Touch(board: Board, game: Play) {
    Box(Modifier.offset(y = 260.dp).size(STAGE_W.dp, 400.dp).testTag("hand").pointerInput(board) {
        awaitEachGesture {
            val down = awaitFirstDown()
            fun x(o: Offset) = o.x / density
            fun y(o: Offset) = o.y / density + 260
            val card = board.pick(x(down.position), y(down.position))
            var last = down.position
            var moving = false
            while (true) {
                val e = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                if (e == null) { if (moving) board.cancelDrag(); break }
                if (!e.pressed) {
                    e.consume()
                    if (card == null) {
                        val q = (0..4).firstOrNull { i -> board.tray(i).let { (a, b) -> kotlin.math.abs(a - x(last)) < 49 && kotlin.math.abs(b - y(last)) < 42 } }
                        if (q != null) game.choose(q)
                    } else if (moving && card != null) board.drop(card, x(last), y(last))
                    else if (card != null) board.tap(card)
                    break
                }
                if (e.positionChange() != Offset.Zero) {
                    last = e.position
                    if (card != null) {
                        if (!moving && hypot(last.x - down.position.x, last.y - down.position.y) > 8 * density) moving = true
                        if (moving) { board.drag(card, x(last), y(last)); e.consume() }
                    }
                }
            }
        }
    })
}

@Composable
private fun Tools(game: Play, w: Words) {
    val shape = RoundedCornerShape(14.dp)
    @Composable
    fun tool(text: String, x: Int, tag: String, go: () -> Unit) = Box(
        Modifier.offset(x.dp, 377.dp).size(50.dp).tap(onClick = go).background(Color(0xCC04161C), shape).border(1.dp, Hair, shape).padding(2.dp).testTag(tag),
        contentAlignment = Alignment.Center,
    ) { Txt(text, size = 11f, weight = W600, line = 1.35f, align = TextAlign.Center) }
    tool(if (game.bySuit) w.byRank else w.bySuit, 46, "sort") { game.sounds?.play("sort"); game.toggleOrder() }
    tool(w.clear, 316, "clear") { game.sounds?.play("clear"); game.clear() }
}

@Composable
private fun RoundIcon(paths: List<String>, modifier: Modifier, ink: Color = Ink.champ, fill: Color = Glass, locked: Boolean = false, go: () -> Unit) =
    Box(
        modifier.size(46.dp).tap(onClick = go).dropShadow(CircleShape, Glow(18.dp, Color(0x66000000), offset = DpOffset(0.dp, 8.dp))).background(fill, CircleShape).border(1.dp, Hair, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        for (path in paths) Icon(path, 24.dp, ink)
        if (locked) Box(Modifier.size(30.dp, 2.5.dp).graphicsLayer { rotationZ = -45f }.background(ink, RoundedCornerShape(2.dp)))
    }

/** دکمه چشم: تماشاچی‌ها و اجازه‌ها (#eye). */
@Composable
private fun Eye(view: TableView, s: Strings, go: () -> Unit) = Box(Modifier.offset(106.dp, 102.dp).width(200.dp), contentAlignment = Alignment.TopCenter) {
    val n = view.watchers.size
    val shape = RoundedCornerShape(17.dp)
    CompositionLocalProvider(LocalLayoutDirection provides if (s.fa) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        Row(
            Modifier.height(34.dp).widthIn(min = 46.dp).tap(onClick = go).dropShadow(shape, Glow(14.dp, Color(0x99000000), offset = DpOffset(0.dp, 6.dp))).background(Glass, shape).border(1.dp, Color(0x80ECD8B4), shape)
                .padding(horizontal = 10.dp).testTag("eye").semantics { contentDescription = s.room },
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically,
        ) {
            Box { Icon(Icons.eye, 21.dp, Ink.champ); if (!view.open && n == 0) Icon(Icons.shut, 21.dp, Ink.champ) }
            if (n > 0) Txt(s.num(n), size = 15f, weight = W800, line = 1.2f, color = Ink.champ)
        }
    }
}

private const val FACE = "M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0M8 14.5c2 2.7 6 2.7 8 0M9 9.5v.1M15 9.5v.1"
private const val CHAT = "M4 5h16v11h-9l-4 4v-4h-3z"

/** ساعت با خط باقی‌مانده؛ نیم دقیقه آخر سرخ. */
@Composable
private fun Clock(game: Play, board: Board, s: Strings) {
    val alarm = board.alarm ?: return
    val text by remember(alarm, s) { derivedStateOf { clockText(alarm.end - game.now, alarm.all, s) } }
    val left by remember(alarm) { derivedStateOf { ((alarm.end - game.now).coerceIn(0, alarm.all).toFloat() / alarm.all * 100).toInt() / 100f } }
    val hot by remember(alarm) { derivedStateOf { alarm.end - game.now <= 30_000 } }
    val shape = RoundedCornerShape(18.dp)
    val ink = if (hot) Color(0xFF2A0803) else Ink.champ
    Box(
        Modifier.offset(166.dp, 70.dp).size(80.dp, 29.dp).clip(shape).background(if (hot) Ink.coral else Glass).border(1.dp, Hair, shape)
            .drawBehind { drawRect(ink, Offset(0f, size.height - 3.dp.toPx()), Size(size.width * left, 3.dp.toPx())) }.testTag("clock"),
        contentAlignment = Alignment.Center,
    ) { Txt(text, size = 19f, weight = W900, line = 1.4f, color = if (hot) Color(0xFF2A0803) else Ink.pearl, direction = TextDirection.Ltr) }
}

@Composable
private fun Pot(view: TableView, w: Words, s: Strings) {
    if (view.bet == 0 && view.goal != 50) return
    Box(Modifier.offset(106.dp, 101.dp).width(200.dp), contentAlignment = Alignment.TopCenter) {
        Row(Modifier.height(32.dp).background(Glass, RoundedCornerShape(16.dp)).padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (view.bet > 0) {
                Image(painterResource(Res.drawable.coin), null, Modifier.size(20.dp))
                Txt(s.money(view.bet * 3), size = 15f, weight = W900, color = Color(0xFFFFE9BF))
            }
            if (view.goal == 50) Txt(w.to50, size = 13f, weight = W700, color = Color(0xFFCFE3E2))
        }
    }
}

@Composable
private fun Buttons(board: Board, w: Words, cost: Int) {
    val shape = RoundedCornerShape(31.dp)
    if (board.go.isNotEmpty()) {
        val on = board.goOn
        Box(
            Modifier.offset(276.dp, 724.dp).size(126.dp, 62.dp).tap(on) { board.press() }.dropShadow(shape, Glow(26.dp, Color(0x77000000), offset = DpOffset(0.dp, 10.dp)))
                .background(if (on) Ink.champ else Color(0xC704161C), shape).then(if (on) Modifier else Modifier.border(1.dp, Hair, shape)).padding(horizontal = 10.dp, vertical = 4.dp).testTag("go"),
            contentAlignment = Alignment.Center,
        ) { Txt(board.go, size = if (on) 15f else 13.5f, weight = W900, line = 1.25f, color = if (on) Ink.night else Color(0xFFBFD0D2), align = TextAlign.Center) }
    }
    val state = board.minus
    if (state != MinusButton.HIDDEN) {
        val sure = state == MinusButton.SURE
        val shut = state == MinusButton.SHUT
        Box(
            Modifier.offset(10.dp, 724.dp).size(126.dp, 62.dp).tap(!shut) { board.pressMinus() }.background(if (sure) Ink.coral else Color(0xE004161C), shape)
                .border(1.5.dp, if (shut) Color(0x2EFFFFFF) else Ink.coral, shape).padding(horizontal = 6.dp).testTag("minus"),
            contentAlignment = Alignment.Center,
        ) {
            Txt(
                if (sure) w.sure else if (shut) w.minusOff else w.minus(cost), size = 16f, weight = if (sure) W900 else W600, line = 1.25f, align = TextAlign.Center,
                color = if (sure) Color(0xFF2A0803) else if (shut) Color(0xFFA5B9BC) else Color(0xFFFFB3A7),
            )
        }
    }
}

/* ---------- جرقه، نام بزرگ، چکش و امتیاز ---------- */
@Composable
private fun Effects(board: Board, w: Words) {
    Canvas(Modifier.fillMaxSize()) {
        val t = board.frame
        val u = size.width / STAGE_W
        val flash = (t - board.flashAt) / 900f
        if (board.flashAt > 0 && flash in 0f..1f) drawRect(
            Brush.radialGradient(.3f to Color(0x00FF6A55), 1f to Color(0xB3FF6A55), center = center, radius = size.maxDimension * .6f),
            Offset(-size.width, -size.height), Size(size.width * 3, size.height * 3), alpha = .9f * (1 - flash),
        )
        val ring = (t - board.ringAt) / 800f
        if (board.ringAt > 0 && ring in 0f..1f) {
            val k = .2f + 4f * (1 - (1 - ring) * (1 - ring))
            drawCircle(Ink.champ.copy(alpha = 1 - ring), 60 * k * u, Offset(206 * u, 350 * u), style = Stroke(5 * k * u))
        }
        for (s in board.sparks) {
            val v = (t - s.at).toFloat() / s.ms
            if (v !in 0f..1f) continue
            val p = 1 - (1 - v) * (1 - v) * (1 - v)
            val a = (p / .55f).coerceAtMost(1f)
            val b = ((p - .55f) / .45f).coerceIn(0f, 1f)
            val k = if (b > 0) 1 - .6f * b else .3f + .7f * a
            val turn = s.turn * (90 * a + 110 * b)
            withTransform({
                translate((s.x + (s.u - s.x) * a) * u, (s.y + (s.v - s.y) * a + s.drop * b * b) * u)
                rotate(turn, Offset.Zero)
                scale(k * u, k * u, Offset.Zero)
            }) {
                if (s.bar) drawRoundRect(s.color.copy(alpha = 1 - b), Offset.Zero, Size(7f, 15f), CornerRadius(2f)) else drawCircle(s.color.copy(alpha = 1 - b), 4.5f, Offset(4.5f, 4.5f))
            }
        }
        val ham = (t - board.hammerAt) / 1250f
        if (board.hammerAt > 0 && ham in 0f..1f) hammer(ham, u)
    }
    board.points?.let { p ->
        val x0 = SPOT[p.seat].first
        val y0 = SPOT[p.seat].second - if (p.seat != 0) -46 else 66
        val (hx, hy) = HEAD[p.seat]
        Box(Modifier.offset(x0.dp - 90.dp, y0.dp - 40.dp).size(180.dp, 80.dp).graphicsLayer {
            val t = board.frame
            val a = 1 - (1 - (t - p.at) / 460f).coerceIn(0f, 1f).let { it * it }
            val b = ((t - p.gone) / 450f).coerceIn(0f, 1f).let { it * it }
            var k = if (a < .6f) .2f + 1.05f * a / .6f else 1.25f - .25f * (a - .6f) / .4f
            if (b > 0) {
                val mx = (hx - x0) / 2 + 24
                val my = (hy - y0) / 2
                if (b < .6f) (b / .6f).let { translationX = mx * it * density; translationY = my * it * density; k = 1 + .1f * it }
                else ((b - .6f) / .4f).let {
                    translationX = (mx + (hx - x0 - mx) * it) * density
                    translationY = (my + (hy + 20 - y0 - my) * it) * density
                    k = 1.1f - .75f * it
                    alpha = 1 - it
                }
            }
            if (t < p.at || b >= 1) alpha = 0f
            scaleX = k; scaleY = k
        }, contentAlignment = Alignment.Center) {
            Txt(p.text, Modifier.background(Ink.coral, RoundedCornerShape(20.dp)).padding(horizontal = 18.dp, vertical = 4.dp), size = 19f, weight = W900, color = Color(0xFF2A0803))
        }
    }
    board.slam?.let { Slammed(board, it) }
    board.tally?.let { Counted(board, it, w) }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.hammer(p: Float, u: Float) {
    // کلیدهای همان حرکت: زمان، x، y، زاویه، پیدایی
    val keys = listOf(listOf(0f, 90f, 30f, 30f, 0f), listOf(.32f, 0f, 0f, 22f, 1f), listOf(.5f, 0f, 0f, -76f, 1f), listOf(.64f, 0f, 0f, -58f, 1f), listOf(.76f, 0f, 0f, -74f, 1f), listOf(1f, 120f, 30f, -40f, 0f))
    val i = keys.indexOfLast { it[0] <= p }.coerceIn(0, keys.size - 2)
    val f = ((p - keys[i][0]) / (keys[i + 1][0] - keys[i][0])).let { if (i == 1) it * it * it else it }
    val v = List(5) { keys[i][it] + (keys[i + 1][it] - keys[i][it]) * f }
    fun part(x: Float, y: Float, w: Float, h: Float, r: Float, c: Long) = drawRoundRect(Color(c), Offset(x, y), Size(w, h), CornerRadius(r), alpha = v[4])
    withTransform({
        scale(u, u, Offset.Zero)
        translate(325 + v[1], 148 + v[2])
        rotate(v[3], Offset(60f, 200f))
    }) {
        part(52f, 44f, 16f, 152f, 8f, 0xFFC98D64); part(60f, 44f, 8f, 152f, 4f, 0x26000000)
        part(50f, 150f, 20f, 46f, 9f, 0xFFFF6A55); part(12f, 10f, 96f, 52f, 10f, 0xFFECD8B4); part(12f, 38f, 96f, 24f, 10f, 0x21000000)
        part(4f, 5f, 20f, 62f, 7f, 0xFFF8F4ED); part(96f, 5f, 20f, 62f, 7f, 0xFFC9AB7A)
    }
}

@Composable
private fun Slammed(board: Board, b: Slam) {
    val pen = rememberTextMeasurer()
    val font = vazir()
    // نوشته دراز کوچک می‌شود تا از ۳۵۰ نگذرد
    val size = remember(b, font) { val wide = pen.measure(b.text, TextStyle(fontSize = 110.sp, fontWeight = W900, fontFamily = font)).size.width.toFloat(); wide }
    val density = androidx.compose.ui.platform.LocalDensity.current.density
    val px = min(110f, 110 * 350 / (size / density).coerceAtLeast(1f))
    Box(Modifier.offset(y = b.top.dp).fillMaxWidth().graphicsLayer {
        val u = (board.frame - b.at).toFloat() / b.ms
        val (k, a) = when {
            u < 0 || u >= 1 -> 1f to 0f
            u < .09f -> (u / .09f).let { it * it * it }.let { 3.4f - 2.4f * it to it }
            u < .92f -> 1 + .05f * (u - .09f) / .83f to 1f
            else -> ((u - .92f) / .08f).let { 1.05f - .15f * it to 1 - it }
        }
        scaleX = k; scaleY = k; alpha = a
        clip = false
    }, contentAlignment = Alignment.Center) {
        Txt(b.text, Modifier.wrapContentSize(unbounded = true).testTag("slam"), size = px, weight = W900, color = Ink.champ, maxLines = 1, shadow = Shadow(Color(0xBB000000), Offset(0f, 12 * density), 40 * density))
    }
}

@Composable
private fun Counted(board: Board, c: Tally, w: Words) {
    val n by remember(c) { derivedStateOf { c.value(board.frame) } }
    val home = Board.COIN[c.seat]
    Box(Modifier.size(128.dp).graphicsLayer {
        val t = board.frame
        var x = CX; var y = c.y; var k = 1f
        val a = (t - c.at) / 320f
        if (a < 0) k = 0f else if (a < 1) k = if (a < .7f) 1.15f * a / .7f else 1.15f - .15f * (a - .7f) / .3f
        val b = (t - c.full) / 380f
        if (b in 0f..1f) k = if (b < .35f) 1 + .32f * b / .35f else 1.32f - .32f * (b - .35f) / .65f
        val g = ((t - c.leave) / 520f).coerceIn(0f, 1f).let { it * it }
        if (g > 0) {
            val mx = (CX + home.first) / 2 + if (c.seat != 0) 26 else 40
            val my = (c.y + home.second) / 2
            if (g < .6f) (g / .6f).let { x += (mx - x) * it; y += (my - y) * it; k = 1 - .2f * it }
            else ((g - .6f) / .4f).let { x = mx + (home.first - mx) * it; y = my + (home.second + 20 - my) * it; k = .8f - .58f * it; alpha = 1 - it }
        }
        translationX = (x - 64) * density
        translationY = (y - 64) * density
        scaleX = k; scaleY = k
        transformOrigin = TransformOrigin.Center
    }.drawBehind { drawCircle(Color(0x40FF6A55), 70.dp.toPx()) }.background(Ink.coral, CircleShape), contentAlignment = Alignment.Center) {
        Txt(w.n(n), size = 66f, weight = W900, line = 1.1f, color = Ink.night)
    }
}

/* ---------- جدول امتیازها ---------- */
@Composable
private fun Sheet(game: Play, board: Board, w: Words, s: Strings, near: Near?, close: () -> Unit, leave: () -> Unit) {
    val view = game.view
    val live = board.current
    // تا پایان نمایش، دور تازه با امتیاز پیش از وقتش دیده نمی‌شود
    val log = if (live != null) view.log.take(board.round - 1) + live else view.log
    var open by remember { mutableIntStateOf(log.size - 1) }
    var sure by remember { mutableStateOf(false) }
    LaunchedEffect(sure) { if (sure) { delay(4000); sure = false } }
    val shape = RoundedCornerShape(32.dp)
    val scroll = rememberScrollState()
    LaunchedEffect(Unit) { scroll.scrollTo(Int.MAX_VALUE) }
    CompositionLocalProvider(LocalLayoutDirection provides if (w.fa) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        Box(
            Modifier.fillMaxSize().zIndex(5f).drawBehind { drawRect(Color(0xD104161C), Offset(-size.width, -size.height), Size(size.width * 3, size.height * 3)) }
                .clickable(remember { MutableInteractionSource() }, null, onClick = close),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                Modifier.width(388.dp).heightIn(max = 770.dp).dropShadow(shape, Glow(70.dp, Color(0xAA000000), offset = DpOffset(0.dp, 30.dp))).background(Ink.pearl, shape)
                    .clickable(remember { MutableInteractionSource() }, null) {}.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 16.dp).testTag("sheet"),
            ) {
                Txt(w.sheet, size = 24f, weight = W900, line = 1.3f, color = Ink.night)
                Txt(w.sheetHint, Modifier.padding(bottom = 10.dp), size = 14f, color = Color(0xFF4D6268))
                Line(listOf("") + (0..2).map { nameAt(view, it, w.fa) }, Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) { t, _ -> Txt(t, size = 15f, weight = W600, color = Ink.night, align = TextAlign.Center) }
                Column(Modifier.weight(1f, fill = false).heightIn(min = 90.dp).verticalScroll(scroll)) {
                    if (log.isEmpty()) Txt(w.noRounds, Modifier.fillMaxWidth(), color = Ink.night, align = TextAlign.Center)
                    log.forEachIndexed { i, g ->
                        val note = if (g === live) w.live else when (g.kind) { Kind.FOUR -> w.four; Kind.HAMMER -> w.hammer; Kind.MINUS -> w.minusNote; Kind.SHOW -> "" }
                        Line(
                            listOf(w.round(i + 1)) + g.points.map(w::signed),
                            Modifier.drawBehind { drawRect(Color(0x1F04161C), size = Size(size.width, 1.dp.toPx())) }.heightIn(min = 48.dp).clickable(remember { MutableInteractionSource() }, null) { open = if (open == i) -1 else i }
                                .padding(horizontal = 10.dp, vertical = 9.dp).testTag("round$i"),
                        ) { t, n ->
                            if (n == 0) Column(Modifier.fillMaxWidth()) {
                                Txt(t, size = 15f, weight = W600, color = Ink.night)
                                if (note.isNotEmpty()) Txt(note, size = 13f, line = 1.3f, color = Color(0xFF1B6B7D))
                            } else g.points[n - 1].let { p ->
                                Txt(t, size = 18f, weight = if (p == 0) FontDefault else W600, color = if (p < 0) Color(0xFFC72A12) else if (p == 0) Color(0xFF7B8D91) else Ink.night, align = TextAlign.Center)
                            }
                        }
                        if (open == i) Column(Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, top = 2.dp, bottom = 10.dp)) {
                            if (g.won.isEmpty()) Txt(if (g === live) w.noneYet else w.noHands, Modifier.padding(vertical = 3.dp), size = 14f, color = Ink.night)
                            g.won.forEachIndexed { n, (who, cards) ->
                                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Txt(w.hand(n), Modifier.width(76.dp), size = 14f, color = Ink.night)
                                    Txt(nameAt(view, who, w.fa), Modifier.weight(1f), size = 14f, weight = W700, color = Ink.night)
                                    if (cards.isEmpty()) Txt(w.noHand, size = 14f, color = Ink.night)
                                    else CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                            for (c in cards) Row(Modifier.background(Color.White, RoundedCornerShape(5.dp)).border(1.dp, Color(0x2604161C), RoundedCornerShape(5.dp)).padding(horizontal = 4.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                                val ink = if (Rules.suit(c) % 2 == 1) Color(0xFFDF2B47) else Color(0xFF0B2028)
                                                Txt(rank(c), size = 14f, weight = W700, line = 1.15f, color = ink)
                                                SuitMark(Rules.suit(c), 10f, ink)
                                            }
                                        }
                                    }
                                    Txt(w.points(n + 1), Modifier.width(62.dp), size = 14f, color = Color(0xFF1B6B7D), align = TextAlign.End)
                                }
                            }
                        }
                    }
                }
                Line(
                    listOf(w.sum(view.goal)) + (0..2).map { w.signed(board.total[it] + (live?.points?.get(it) ?: 0)) },
                    Modifier.padding(top = 10.dp).background(Ink.night, RoundedCornerShape(20.dp)).padding(horizontal = 10.dp, vertical = 9.dp),
                ) { t, n -> Txt(t, Modifier.testTag("sum$n"), size = if (n == 0) 14f else 21f, weight = W900, color = Ink.champ, align = TextAlign.Center) }
                if (near?.free == true) Box(
                    Modifier.padding(top = 12.dp).fillMaxWidth().height(50.dp).tap { close(); near.fix() }.background(Ink.night, RoundedCornerShape(25.dp)).testTag("nadd2"),
                    contentAlignment = Alignment.Center,
                ) { Txt(s.nrAdd, weight = W600, color = Ink.champ) }
                Row(Modifier.padding(top = if (near?.free == true) 10.dp else 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val round = RoundedCornerShape(25.dp)
                    Box(Modifier.weight(1f).height(50.dp).tap(onClick = close).background(Color(0x1404161C), round).testTag("close"), contentAlignment = Alignment.Center) { Txt(w.close, weight = W600, color = Ink.night) }
                    Box(
                        Modifier.height(50.dp).tap {
                            if (sure || view.solo) leave() else {
                                sure = true
                                if (view.bet > 0 && !view.watching && view.result?.over != true && view.stage != Stage.LOBBY) board.tell(w.quitBet)
                                if ((game as? Online)?.near?.host == true) board.tell(s.nrQuit)
                            }
                        }.border(1.dp, Color(0x66B3240E), round).padding(horizontal = 20.dp).testTag("quit"),
                        contentAlignment = Alignment.Center,
                    ) { Txt(if (sure) w.sure else w.quit, weight = W600, color = Color(0xFFB3240E)) }
                }
            }
        }
    }
}
private val FontDefault = androidx.compose.ui.text.font.FontWeight.Normal

/** یک سطر جدول: ۸۶ پیکسل و سه ستون برابر. */
@Composable
private fun Line(cells: List<String>, modifier: Modifier, cell: @Composable (String, Int) -> Unit) =
    Row(Modifier.fillMaxWidth().then(modifier), verticalAlignment = Alignment.CenterVertically) {
        cells.forEachIndexed { i, t -> Box(if (i == 0) Modifier.width(86.dp) else Modifier.weight(1f), contentAlignment = if (i == 0) Alignment.CenterStart else Alignment.Center) { cell(t, i) } }
    }
