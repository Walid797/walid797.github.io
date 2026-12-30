package net.hoshmand.ramji

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.coroutines.cancellation.CancellationException
import net.hoshmand.ramji.res.Res
import net.hoshmand.ramji.res.chair1
import net.hoshmand.ramji.res.chair2
import net.hoshmand.ramji.res.lead
import net.hoshmand.ramji.res.table1
import org.jetbrains.compose.resources.painterResource
import androidx.compose.ui.graphics.shadow.Shadow as Glow

/* پنجره‌های پایین میز (.pan در سایت): شکلک، پیام، کارت بازیکن و تماشاچی‌ها. */

val FACES = listOf("😂", "👏", "😍", "😎", "🔥", "👍", "😢", "😡", "🤔", "😴", "🎉", "🌹")

private val Dimmed = Color(0xFF4D6268)
internal val Wash = Color(0x1204161C)
private val Alarming = Color(0xFFB3240E)

/** خطای یک کار سر میز به زبان سایت. */
private fun failure(e: String, s: Strings) = s.error(if (e == "slow") "slow" else "net")

/** pop در سایت: از کمی پایین‌تر و کوچک‌تر می‌پرد. */
fun Modifier.pop(key: Any? = Unit, ms: Int = 350): Modifier = composed {
    val u = remember(key) { Animatable(0f) }
    LaunchedEffect(key) { u.animateTo(1f, tween(ms, easing = CubicBezierEasing(.2f, 1.35f, .4f, 1f))) }
    graphicsLayer {
        alpha = u.value.coerceIn(0f, 1f)
        translationY = 12 * (1 - u.value) * density
        scaleX = .88f + .12f * u.value
        scaleY = scaleX
    }
}

/** یک پنجره از پایین؛ [tall] بلندترین اندازه نسبت به صفحه. */
@Composable
internal fun BoxScope.Pan(tag: String, tall: Float = .94f, content: @Composable ColumnScope.() -> Unit) = BoxWithConstraints(Modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.BottomCenter) {
    val up = remember { Animatable(0f) }
    LaunchedEffect(Unit) { up.animateTo(1f, tween(380, easing = CubicBezierEasing(.2f, .9f, .3f, 1f))) }
    val shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    Column(
        Modifier.graphicsLayer { translationY = 60 * (1 - up.value) * density; alpha = up.value }.widthIn(max = 460.dp).fillMaxWidth().heightIn(max = maxHeight * tall)
            .dropShadow(shape, Glow(60.dp, Color(0xAA000000), offset = DpOffset(0.dp, (-20).dp))).background(Ink.pearl, shape)
            .clickable(remember { MutableInteractionSource() }, null) {}.testTag(tag).verticalScroll(rememberScrollState()).padding(16.dp),
        content = content,
    )
}

/** دکمه پنجره (.pan button). */
@Composable
internal fun PanButton(
    text: String, modifier: Modifier = Modifier, on: Boolean = false, ink: Color = Ink.night, enabled: Boolean = true, size: Float = 15f, side: Int = 16, go: () -> Unit,
) = Box(
    modifier.heightIn(min = 44.dp).tap(enabled, go).alpha(if (enabled) 1f else .55f).background(if (on) Ink.night else Wash, RoundedCornerShape(22.dp)).padding(horizontal = side.dp),
    contentAlignment = Alignment.Center,
) { Txt(text, size = size, weight = W600, line = 1.3f, color = if (on) Ink.champ else ink, align = TextAlign.Center) }

@Composable
internal fun PanTitle(text: String, s: Strings, tag: String, close: () -> Unit) =
    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Txt(text, Modifier.weight(1f), size = 24f, weight = W900, line = 1.3f, color = Ink.night)
        PanButton(s.close, Modifier.testTag(tag), go = close)
    }

/** پنجره باز میز، گزارش و پرسش از لیدر. */
@Composable
fun BoxScope.Panels(state: AppState, game: Play, s: Strings) {
    val online = game as? Online
    when (game.panel) {
        Panel.NONE -> {}
        Panel.FACES -> FacesPanel(state, game, s)
        Panel.TALK -> if (online != null) TalkPanel(state, online, s)
        Panel.ROOM -> if (online != null) RoomPanel(state, online, s)
        Panel.CARD -> CardPanel(state, game, s)
    }
    state.report?.let { ReportSheet(state, it, s) }
    if (online != null) Question(state, online, s)
}

private fun send(state: AppState, game: Play, face: String, to: Int, s: Strings) {
    game.open(Panel.NONE)
    state.launch { game.throwFace(face, to).let { if (it.isNotEmpty()) state.tell(failure(it, s)) } }
}

/* ---------- شکلک ---------- */
@Composable
private fun BoxScope.FacesPanel(state: AppState, game: Play, s: Strings) = Pan("faces") {
    PanTitle(s.emojiTo, s, "closeFaces") { game.open(Panel.NONE) }
    Row(Modifier.padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (i in 0..2) PanButton(if (i == 0) s.everyone else nameAt(game.view, i, s.fa), Modifier.weight(1f).testTag("to$i"), on = game.aim == i) { game.aim = i }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (row in FACES.chunked(6)) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (face in row) FaceButton(face, 30f, Modifier.weight(1f).height(54.dp)) { send(state, game, face, if (game.aim == 0) -1 else game.aim, s) }
        }
    }
}

@Composable
private fun FaceButton(face: String, size: Float, modifier: Modifier, radius: Int = 18, go: () -> Unit) =
    Box(modifier.tap(onClick = go).background(Wash, RoundedCornerShape(radius.dp)).testTag("face$face"), contentAlignment = Alignment.Center) { Txt(face, size = size, line = 1.2f, color = Ink.night) }

/* ---------- پیام ---------- */
@Composable
private fun BoxScope.TalkPanel(state: AppState, game: Online, s: Strings) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val tall = minOf(210.dp, maxHeight * .28f)
    fun write(text: String, quick: Int) {
        val words = text.trim()
        if (words.isEmpty()) return
        game.open(Panel.NONE)
        state.launch {
            val e = game.write(words, quick)
            if (e.isEmpty()) return@launch
            state.tell(failure(e, s))
            // نوشته گم نمی‌شود
            if (quick < 0) { game.draft = text; game.open(Panel.TALK) }
        }
    }
    val submit = { game.draft.let { game.draft = ""; write(it, -1) } }
    Pan("talk") {
        PanTitle(s.messages, s, "closeTalk") { game.open(Panel.NONE) }
        val place = rememberScrollState()
        LaunchedEffect(game.said.size, place.maxValue) { place.scrollTo(place.maxValue) }
        Column(Modifier.fillMaxWidth().height(tall).verticalScroll(place).padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (line in game.said) Box(Modifier.fillMaxWidth(), contentAlignment = if (line.mine) AbsoluteAlignment.CenterRight else AbsoluteAlignment.CenterLeft) {
                BoxWithConstraints(contentAlignment = if (line.mine) AbsoluteAlignment.CenterRight else AbsoluteAlignment.CenterLeft) { Line(line, s, Modifier.widthIn(max = maxWidth * .82f)) }
            }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 4.dp, bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            s.quick.forEachIndexed { i, text -> PanButton(text, Modifier.testTag("quick$i")) { write(text, i) } }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BasicTextField(
                game.draft, { game.draft = it.replace("\n", "").take(120) },
                Modifier.weight(1f).height(50.dp).background(Color.White, RoundedCornerShape(25.dp)).border(1.dp, Color(0x4004161C), RoundedCornerShape(25.dp)).padding(horizontal = 18.dp).testTag("message"),
                singleLine = true,
                textStyle = TextStyle(color = Ink.night, fontSize = 16.sp, fontFamily = vazir(), textDirection = LocalReading.current),
                cursorBrush = SolidColor(Color(0xFF125062)),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send), keyboardActions = KeyboardActions(onSend = { submit() }),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (game.draft.isEmpty()) Txt(s.typeMessage, color = Color(0xFF757575), maxLines = 1)
                        inner()
                    }
                },
            )
            PanButton(s.sendIt, Modifier.height(50.dp).testTag("send"), on = true) { submit() }
        }
    }
}

/** یک پیام: نام گوینده کوچک و پررنگ، بعد نوشته با جهت خودش. */
@Composable
private fun Line(line: Said, s: Strings, modifier: Modifier) {
    val name = if (line.mine) s.you else line.name.ifEmpty { if (line.from > 2) s.watch else "" }
    val ink = if (line.mine) Ink.champ else if (line.from > 2) Color(0xFF0F6B5A) else Color(0xFF1B6B7D)
    BasicText(
        buildAnnotatedString {
            withStyle(SpanStyle(ink, 13.sp, W700)) { append("\u2068$name\u2069") }
            withStyle(SpanStyle(fontSize = 13.sp, letterSpacing = 2.6.sp)) { append(" ") }
            append("\u2068${s.quick.getOrNull(line.quick) ?: line.text}\u2069")
        },
        modifier.pop(line.id).background(if (line.mine) Color(0xFF125062) else Wash, RoundedCornerShape(18.dp)).padding(horizontal = 14.dp, vertical = 6.dp).testTag("said${line.id}"),
        TextStyle(
            color = if (line.mine) Color.White else Ink.night, fontSize = 16.sp, fontFamily = vazir(), lineHeight = 23.2.sp, textDirection = LocalReading.current,
            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
        ),
    )
}

/* ---------- کارت بازیکن ---------- */
private sealed interface Got {
    data object Waiting : Got
    data object Failed : Got
    /** مهمان و کامپیوتر آمار ندارند. */
    data object Nothing : Got
    data class Known(val facts: Facts) : Got
}

@Composable
private fun BoxScope.CardPanel(state: AppState, game: Play, s: Strings) {
    val view = game.view
    val seat = game.aim
    val person = view.seats[seat] ?: return game.open(Panel.NONE)
    val online = game as? Online
    val me = seat == 0 && !view.watching
    val name = if (me) person.name.ifEmpty { s.you } else nameAt(view, seat, s.fa)
    val live = state.live
    var got by remember(seat, person.uid, person.bot) { mutableStateOf(if (person.bot > 0 || online != null && online.near == null && person.uid.isEmpty()) Got.Nothing else Got.Waiting) }
    LaunchedEffect(seat, person.uid, person.bot) {
        if (got == Got.Waiting) got = if (online == null) {
            // با کامپیوتر: آمار حساب خودم، بی انترنت هم
            val p = state.profile
            if (p == null || live == null || state.token == null) Got.Nothing
            else Got.Known(Facts(p.level, live.title, live.points, live.games, live.wins, live.hammers, p.chair.coerceAtLeast(1), p.table))
        } else try {
            online.facts(seat)?.let { Got.Known(it) } ?: Got.Nothing
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Got.Failed
        }
    }
    val facts = (got as? Got.Known)?.facts
    val others = seat != 0 && !view.watching
    val level = (facts?.level ?: person.level).coerceAtMost(6)
    Pan("card") {
        BoxWithConstraints {
            // در گوشی باریک جای نام بیشتر می‌شود تا نام از میان نشکند
            val thin = maxWidth < 350.dp
            Column {
                Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(if (thin) 16.dp else 22.dp), verticalAlignment = Alignment.CenterVertically) {
                    Face(70f, person.look, pic = if (person.bot > 0) "" else person.pic, frame = if (person.bot > 0) 0 else person.frame, radius = 16f, bot = person.bot)
                    Column(Modifier.weight(1f)) {
                        Txt(name, Modifier.testTag("cardName"), size = 22f, weight = W900, line = 1.35f, color = Ink.night)
                        if (level > 0) {
                            Txt(s.title(facts?.title ?: person.title.coerceAtLeast(1)), size = 14f, weight = W700, line = 1.6f, color = Ink.night)
                            Txt(s.levelNo(level) + (if (s.fa) "، " else ", ") + s.levelName(level), size = 14f, line = 1.6f, color = Dimmed)
                        } else Txt(if (person.bot > 0) s.computerCard else s.guestCard, size = 14f, line = 1.6f, color = Dimmed)
                    }
                    if (level > 0) Box(Modifier.padding(end = 44.dp).size(if (thin) 65.dp else 84.dp, if (thin) 48.dp else 62.dp)) { remoteArt("/i/hand$level.webp")?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds) } }
                }
                when (got) {
                    Got.Waiting -> Txt(s.loading, Modifier.padding(top = 8.dp, bottom = if (others) 0.dp else 8.dp), size = 14f, color = Dimmed)
                    Got.Failed -> Txt(s.cardFailed, Modifier.padding(top = 8.dp, bottom = if (others) 0.dp else 8.dp), size = 14f, color = Dimmed)
                    else -> {}
                }
                if (facts != null) Numbers(facts, s)
            }
            Box(
                Modifier.align(Alignment.TopEnd).offset(2.dp, (-2).dp).size(44.dp).tap { game.open(Panel.NONE) }.background(Wash, RoundedCornerShape(22.dp)).testTag("closeCard"),
                contentAlignment = Alignment.Center,
            ) { Icon(CROSS, 24.dp, Ink.night) }
        }
        if (others) {
            Txt(s.emojiFor(name), Modifier.padding(top = if (facts != null && facts.chairs.isEmpty()) 0.dp else 10.dp, bottom = 4.dp), size = 14f, weight = W700, color = Ink.night)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (face in FACES) FaceButton(face, 28f, Modifier.size(54.dp, 50.dp), 22) { send(state, game, face, seat, s) }
            }
        }
        if (online != null && !me && person.bot == 0) Dealings(state, online, seat, person, name, s)
    }
}
private const val CROSS = "M7.5 7.5l9 9M16.5 7.5l-9 9"

@Composable
private fun Numbers(f: Facts, s: Strings) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        val rate = if (f.games > 0) (f.wins * 200 / f.games + 1) / 2 else 0
        for ((value, what) in listOf(s.num(f.games) to s.games, s.num(f.wins) to s.wins, s.num(maxOf(0, f.games - f.wins)) to s.losses, s.percent(rate) to s.winRate, s.num(f.hammers) to s.hammers))
            Column(Modifier.weight(1f).background(Color(0x0D04161C), RoundedCornerShape(16.dp)).padding(horizontal = 2.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Txt(value, size = 19f, weight = W900, line = 1.4f, color = Ink.night)
                Txt(what, size = 12f, line = 2f, color = Dimmed, align = TextAlign.Center)
            }
    }
    Txt(s.points(f.points), Modifier.padding(top = 8.dp, bottom = 10.dp), size = 14f, weight = W800, color = Ink.night)
    @Composable
    fun Shown(path: String, spare: androidx.compose.ui.graphics.painter.Painter?, text: String, modifier: Modifier) =
        Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.fillMaxWidth().height(118.dp)) { (remoteArt(path) ?: spare)?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) } }
            Txt(text, Modifier.padding(top = 6.dp), size = 14f, weight = W700, color = Ink.night, align = TextAlign.Center)
        }
    Row(Modifier.padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Shown("/i/table${f.table}.webp", if (f.table == 1) painterResource(Res.drawable.table1) else null, s.activeTable, Modifier.weight(1f))
        Shown("/i/chair${f.chair}.webp", if (f.chair == 1) painterResource(Res.drawable.chair1) else if (f.chair == 2) painterResource(Res.drawable.chair2) else null, s.activeChair, Modifier.weight(1f))
    }
    if (f.chairs.isNotEmpty()) {
        Txt(s.openChairs, Modifier.padding(bottom = 4.dp), size = 14f, weight = W700, color = Ink.night)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 4.dp, bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (n in f.chairs) Box(Modifier.size(66.dp)) { remoteArt("/i/chair$n.webp")?.let { Image(it, null, Modifier.fillMaxSize()) } }
        }
    }
}

/** دوستی، بی‌صدا کردن، دادن لیدری و گزارش. */
@Composable
private fun Dealings(state: AppState, game: Online, seat: Int, person: Person, name: String, s: Strings) {
    val live = state.live?.takeIf { state.token != null }
    val mutes = state.mutes
    if (live != null && person.uid.isNotEmpty() && person.uid != live.id) {
        val friend = live.friends.any { it.id == person.uid }
        val asked = person.uid in live.asked
        var busy by remember(person.uid) { mutableStateOf(false) }
        val open = !friend && !asked && !busy
        Box(
            Modifier.padding(bottom = 10.dp).fillMaxWidth().heightIn(min = 46.dp).tap(open) { busy = true; state.launch { state.befriend(game, seat); busy = false } }.alpha(if (open) 1f else .65f)
                .border(1.dp, Ink.champ, RoundedCornerShape(23.dp)).padding(horizontal = 16.dp).testTag("befriend"),
            contentAlignment = Alignment.Center,
        ) { Txt(if (friend) s.friendIs(name) else if (asked) s.friendAsked else if (live.requests.any { it.id == person.uid }) s.friendAccept(name) else s.addAs(name), weight = W600, color = Ink.night, align = TextAlign.Center) }
    }
    val buttons = buildList<Triple<String, String, () -> Unit>> {
        add(Triple(if (mutes.has(person.uid, person.name)) s.unmute(name) else s.mute(name), "mute") { mutes.toggle(person.uid, person.name) })
        if (game.view.boss && person.present) add(Triple(s.makeLeader(name), "lead") {
            game.open(Panel.NONE)
            state.launch { state.tell(if (game.offerLead(seat).isEmpty()) s.leaderAsked(name) else s.error("net")) }
        })
        if (live != null && person.uid.isNotEmpty() && person.uid != live.id) add(Triple(s.reportOrBlock, "reportHere") {
            state.report = Friend(person.uid, person.name, person.look, person.pic, person.frame, person.level, 2, game.seat.code)
        })
    }
    Column(Modifier.padding(bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (two in buttons.chunked(2)) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { for ((text, tag, go) in two) PanButton(text, Modifier.weight(1f).testTag(tag), go = go) }
    }
}

/* ---------- لیدر و تماشاچی‌ها ---------- */
/** خواست تماشاچی از لیدر. */
internal suspend fun wish(state: AppState, game: Online, what: String, s: Strings) =
    state.tell(when (game.wish(what)) { "wait" -> s.askLater; "full" -> s.noSeatNow; "net" -> s.error("net"); else -> s.sentToLeader })

@Composable
private fun BoxScope.RoomPanel(state: AppState, game: Online, s: Strings) {
    val view = game.view
    val boss = view.boss
    /** کار لیدر؛ تا پاسخ نیاید دکمه خاموش است. */
    var busy by remember { mutableStateOf<String?>(null) }
    fun act(tag: String, ask: suspend () -> String) {
        busy = tag
        state.launch {
            ask().let { if (it.isNotEmpty()) state.tell(if (it == "net") s.error("net") else s.noSeat) }
            busy = null
        }
    }
    fun wish(what: String) {
        game.open(Panel.NONE)
        state.launch { wish(state, game, what, s) }
    }
    Pan("room", .76f) {
        PanTitle(s.room, s, "closeRoom") { game.open(Panel.NONE) }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            view.seats.getOrNull(view.lead)?.let { leader ->
                Row(Modifier.padding(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Image(painterResource(Res.drawable.lead), null, Modifier.width(42.dp), contentScale = ContentScale.FillWidth)
                    BasicText(
                        buildAnnotatedString { append("${s.leader}: "); withStyle(SpanStyle(fontWeight = W700)) { append("\u2068${leader.name}\u2069") } },
                        style = TextStyle(Ink.night, 16.sp, fontFamily = vazir(), lineHeight = 24.sp, textDirection = LocalReading.current),
                    )
                }
            }
            if (boss) {
                PanSwitch(s.watching, s.watchingWhy, view.open, "openRoom") { state.launch { if (game.openWatching(!view.open) == "net") state.tell(s.error("net")) } }
                PanSwitch(s.mix, s.mixWhy, view.mix, "mixRoom") { state.launch { if (game.mixTalk(!view.mix) == "net") state.tell(s.error("net")) } }
            }
            Txt(s.crowd(view.watchers.size), Modifier.padding(start = 4.dp, end = 4.dp, top = 6.dp), weight = W800, color = Ink.night)
            for (x in view.watchers) {
                val mine = x.number == view.watcher
                Column(Modifier.fillMaxWidth().background(Color(0x0D04161C), RoundedCornerShape(24.dp)).padding(12.dp).testTag("watcher${x.number}")) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Face(46f, x.look, pic = x.pic, radius = 12f, ring = false)
                        Column(Modifier.weight(1f)) {
                            Txt(if (mine) s.youAre(x.name) else x.name, weight = W800, color = Ink.night)
                            if (x.seat >= 0) Txt(s.nextRound, size = 13f, weight = W700, color = Color(0xFF0F6B5A))
                        }
                        if (x.talking) Box(Modifier.size(28.dp).background(Color(0xFF0F7F6A), CircleShape), contentAlignment = Alignment.Center) { Icon(Icons.mic, 16.dp, Color.White) }
                    }
                    if (!mine) Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val buttons = buildList<@Composable (Modifier) -> Unit> {
                            fun button(text: String, tag: String, ink: Color = Ink.night, enabled: Boolean = true, go: () -> Unit) =
                                add { PanButton(text, it.testTag("$tag${x.number}"), ink = ink, enabled = enabled && busy != "$tag${x.number}", size = 14f, side = 10, go = go) }
                            if (boss) {
                                if (x.seat >= 0) button(s.cancelSeat, "unseat") { act("unseat${x.number}") { game.seatWatcher(x.number, false) } }
                                else button(if (view.freeSeat) s.giveSeat else s.noSeat, "seatHim", enabled = view.freeSeat) { act("seatHim${x.number}") { game.seatWatcher(x.number, true) } }
                                button(s.voice(!x.mayTalk), "voice") { act("voice${x.number}") { game.letTalk(x.number, !x.mayTalk) } }
                            }
                            val live = state.live?.takeIf { state.token != null }
                            if (live != null && x.uid.isNotEmpty() && x.uid != live.id) button(s.reportOrBlock, "report") { state.report = Friend(x.uid, x.name, x.look, x.pic, 0, 0, 2, game.seat.code) }
                            button(if (state.mutes.has(x.uid, x.name)) s.unmute(x.name) else s.mute(x.name), "mute") { state.mutes.toggle(x.uid, x.name) }
                            if (boss) button(s.sendOut, "out", Alarming) { act("out${x.number}") { game.sendOut(x.number) } }
                        }
                        for (two in buttons.chunked(2)) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { for (b in two) b(Modifier.weight(1f)) }
                    }
                }
            }
            view.myself?.let { me ->
                Column(Modifier.padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (me.seat < 0) PanButton(if (view.freeSeat) s.letMePlay else s.noSeatNow, Modifier.fillMaxWidth().testTag("wishSeat"), on = true, enabled = view.freeSeat) { wish("seat") }
                    if (!me.mayTalk) PanButton(s.letMeTalk, Modifier.fillMaxWidth().testTag("wishMic")) { wish("mic") }
                    PanButton(s.stopWatching, Modifier.fillMaxWidth().testTag("stopWatching"), ink = Alarming) { game.leave() }
                }
            }
        }
    }
}

@Composable
private fun PanSwitch(title: String, text: String, on: Boolean, tag: String, go: () -> Unit) = Row(
    Modifier.fillMaxWidth().tap(onClick = go).background(Wash, RoundedCornerShape(24.dp)).padding(horizontal = 18.dp, vertical = 12.dp).testTag(tag),
    horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically,
) {
    Column(Modifier.weight(1f)) {
        Txt(title, weight = W800, color = Ink.night)
        Txt(text, Modifier.alpha(.8f), size = 13f, line = 1.6f, color = Ink.night)
    }
    Toggle(on)
}

/** کارت بالای صفحه: خواست تماشاچی از لیدر، یا پیشنهاد لیدری (#reqc). */
@Composable
private fun BoxScope.Question(state: AppState, game: Online, s: Strings) {
    val done = remember(game) { mutableStateListOf<String>() }
    class Asked(val key: String, val look: Int, val pic: String, val text: String, val answer: suspend (Boolean) -> String)
    val asked by remember(game, s) {
        derivedStateOf {
            val view = game.view
            fun fresh(at: Long) = game.now - at < 30_000
            val offer = view.offer
            val leader = view.seats.getOrNull(view.lead)
            when {
                view.stage == Stage.LOBBY && offer == null -> null
                offer != null && offer.to == 0 && !view.watching && leader != null && fresh(offer.at) -> Asked("g${offer.id}", leader.look, leader.pic, s.offersLead(leader.name)) { game.takeLead(it) }
                view.boss -> view.watchers.find { it.wish.isNotEmpty() && fresh(it.wishAt) && "${it.number}.${it.wishId}" !in done }
                    ?.let { x -> Asked("${x.number}.${x.wishId}", x.look, x.pic, s.wants(x.name, x.wish == "mic")) { game.answer(x.number, it) } }
                else -> null
            }?.takeIf { it.key !in done }
        }
    }
    val q = asked ?: return
    LaunchedEffect(q.key) { state.sounds.play("request") }
    val shape = RoundedCornerShape(28.dp)
    Column(
        Modifier.align(Alignment.TopCenter).padding(horizontal = 12.dp, vertical = 10.dp).widthIn(max = 420.dp).fillMaxWidth().pop(q.key).dropShadow(shape, Glow(50.dp, Color(0xCC000000), offset = DpOffset(0.dp, 18.dp)))
            .background(Ink.pearl, shape).clickable(remember { MutableInteractionSource() }, null) {}.padding(14.dp).testTag("question"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Face(48f, q.look, pic = q.pic, radius = 13f, ring = false)
            Txt(q.text, Modifier.weight(1f), weight = W700, line = 1.6f, color = Ink.night)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            for (yes in listOf(true, false)) Box(
                Modifier.weight(1f).heightIn(min = 46.dp).tap {
                    done += q.key
                    state.launch {
                        val e = q.answer(yes)
                        if (e.isNotEmpty()) state.tell(if (e == "full") s.noSeat else s.error("net"))
                    }
                }.background(if (yes) Ink.night else Color(0x1404161C), RoundedCornerShape(23.dp)).testTag(if (yes) "yes" else "no"),
                contentAlignment = Alignment.Center,
            ) { Txt(if (yes) s.yes else s.no, weight = W800, color = if (yes) Ink.champ else Ink.night) }
        }
    }
}
