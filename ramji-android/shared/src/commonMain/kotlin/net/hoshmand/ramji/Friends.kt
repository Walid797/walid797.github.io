package net.hoshmand.ramji

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/* دوستان، صفحه هر دوست، گزارش و رهنما: #friends، #prof، #rep و #fhelp در سایت. */

private val Card = RoundedCornerShape(28.dp)

/** یک سطر با چهره، نام و دکمه (.fr). روی زمینه روشن: درخواست‌ها. */
@Composable
fun FriendRow(x: Friend, sub: String, light: Boolean = false, dot: Boolean = true, ltr: Boolean = false, buttons: @Composable () -> Unit) = Row(
    Modifier.fillMaxWidth().background(if (light) Ink.pearl else Ink.deep, Card).padding(horizontal = 16.dp, vertical = 12.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
) {
    if (dot) SmallFace(x, if (light) Ink.pearl else Ink.night) else Face(56f, x.look, pic = x.pic, radius = 15f, ring = false)
    Column(Modifier.weight(1f)) {
        Txt(x.name, size = 17f, weight = W900, line = 1.35f, color = if (light) Ink.night else Ink.pearl)
        Txt(sub, size = 14f, color = if (light) Color(0xFF46595F) else Ink.soft, direction = if (ltr) TextDirection.Ltr else null)
    }
    buttons()
}

@Composable
private fun Remark(text: String) = Txt(text, Modifier.fillMaxWidth().background(Ink.deep, Card).padding(horizontal = 20.dp, vertical = 28.dp), line = 1.8f, color = Color(0xFFD5E4E5), align = TextAlign.Center)

@Composable
fun FriendsPage(state: AppState, s: Strings) = Page(bottom = 108) {
    val live = state.live
    var linked by remember { mutableStateOf(false) }
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 18.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Txt(s.navFriends, size = 32f, weight = W900, line = 1.4f)
            Tab(s.friendLink, Modifier.testTag("friendLink"), gold = true, icon = Icons.link) {
                val link = state.friendLink ?: return@Tab
                linked = true
                if (state.platform.share("${s.linkText} https://$link")) state.say(s.linkCopied)
            }
        }
        Row(
            Modifier.fillMaxWidth().heightIn(min = 52.dp).tap { state.guide = true }.testTag("how"),
            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(34.dp).background(Ink.champ, CircleShape), contentAlignment = Alignment.Center) { Txt("?", size = 20f, weight = W900, color = Ink.night) }
            Txt(s.howFriend, Modifier.weight(1f))
            Icon(Icons.fwd, 20.dp, Ink.pearl, Modifier.alpha(.7f))
        }
        Search(state, s)
        if (linked) state.friendLink?.let {
            androidx.compose.foundation.text.selection.SelectionContainer { Txt(it, Modifier.fillMaxWidth().testTag("myLink"), size = 14f, color = Color(0xFFC9DADC), align = TextAlign.Center, direction = TextDirection.Ltr) }
        }
        if (live == null) return@Column
        if (live.requests.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (x in live.requests) FriendRow(x, s.wants, light = true) {
                for (yes in listOf(true, false)) {
                    var asked by remember(x.id) { mutableStateOf(false) }
                    Box(
                        Modifier.size(44.dp).tap(!asked) { asked = true; state.launch { state.act(if (yes) "yes" else "no", "id" to x.id); asked = false } }
                            .background(if (yes) Color(0xFF0F6B5A) else Color(0x1404161C), CircleShape).semantics { contentDescription = if (yes) s.acceptOne else s.decline }.testTag((if (yes) "yes-" else "no-") + x.id),
                        contentAlignment = Alignment.Center,
                    ) { Icon(if (yes) Icons.ok else Icons.x, 24.dp, if (yes) Color.White else Ink.night) }
                }
            }
        }
        val near = live.online
        val far = live.friends.filter { it.on == 0 }
        if (near.isNotEmpty()) {
            Txt(s.online, Modifier.padding(top = 8.dp), size = 16f, weight = W800)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                for (two in near.chunked(2)) Row(Modifier.height(androidx.compose.foundation.layout.IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (x in two) OnlineCard(state, x, s, Modifier.weight(1f))
                    if (two.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        if (far.isNotEmpty()) {
            Txt(s.offline, Modifier.padding(top = 8.dp), size = 16f, weight = W800, color = Ink.soft)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                for (five in far.chunked(5)) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (x in five) Column(Modifier.weight(1f).tap { state.openFriend(x.id) }.testTag("open-${x.id}"), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Face(52f, x.look, pic = x.pic, radius = 14f, ring = false, faded = true)
                        Txt(x.name, size = 14f, color = Ink.soft, align = TextAlign.Center)
                    }
                    repeat(5 - five.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        if (live.friends.isEmpty()) Remark(s.noFriends)
    }
}

@Composable
private fun OnlineCard(state: AppState, x: Friend, s: Strings, modifier: Modifier) = Column(
    modifier.background(Ink.deep, Card).padding(start = 12.dp, end = 12.dp, top = 14.dp, bottom = 12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
) {
    Row(Modifier.fillMaxWidth().weight(1f).tap { state.openFriend(x.id) }.padding(start = 12.dp, top = 10.dp, bottom = 8.dp).testTag("open-${x.id}"), horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
        Face(46f, x.look, pic = x.pic, frame = x.frame, level = s.num(x.level))
        Column {
            Txt(x.name, size = 16f, weight = W900, line = 1.35f)
            Txt(s.status(x.on), size = 14f, color = if (x.on == 2) Ink.champ else Ink.mint)
        }
    }
    if (x.watch) Tab(s.watch, Modifier.fillMaxWidth().testTag("watch-${x.id}"), gold = true) { state.watchFriend(x.id) }
    else Tab(s.inviteOne, Modifier.fillMaxWidth().testTag("ask-${x.id}")) { state.inviteFriend(x.id) }
}

/** جستجوی دوست با شناسه ۸ رقمی. */
@Composable
private fun Search(state: AppState, s: Strings) {
    val focus = LocalFocusManager.current
    var text by remember { mutableStateOf("") }
    var nobody by remember { mutableStateOf(false) }
    var found by remember { mutableStateOf<Found?>(null) }
    var done by remember { mutableStateOf<String?>(null) }
    val search = {
        val pid = digits(text)
        nobody = false
        found = null
        done = null
        if (pid.length != 8) state.say(s.badId) else {
            focus.clearFocus()
            state.launch { state.find(pid).let { (none, who) -> nobody = none; found = who } }
        }
    }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).background(Ink.deep, RoundedCornerShape(26.dp)).padding(start = 18.dp, end = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.find, 24.dp, Ink.soft)
        BasicTextField(
            text, { text = it.take(12).replace("\n", "") }, Modifier.weight(1f).testTag("pid"), singleLine = true,
            textStyle = TextStyle(color = Ink.pearl, fontSize = 16.sp, fontFamily = vazir(), textDirection = if (text.isEmpty()) LocalReading.current else TextDirection.Ltr, textAlign = TextAlign.Start),
            cursorBrush = SolidColor(Ink.mint),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { search() }),
            decorationBox = { inner -> Box(contentAlignment = Alignment.CenterStart) { if (text.isEmpty()) Txt(s.friendId, color = Color(0xFF757575)); inner() } },
        )
        Tab(s.search, Modifier.testTag("search"), onClick = search)
    }
    Txt(s.friendPrize, Modifier.padding(horizontal = 4.dp), size = 14f, line = 1.8f, color = Color(0xFFA9C9C9))
    if (nobody) Remark(s.nobody)
    found?.let { x ->
        val id = x.pid.take(4) + " " + x.pid.drop(4)
        FriendRow(Friend(x.pid, x.name, x.look, x.pic, 0, 1, 0, ""), if (x.relation == "self") s.ownId else id, dot = false, ltr = x.relation != "self") {
            val word = done
            when {
                word != null -> Tab(word, enabled = false) {}
                x.relation == "friend" -> Tab(s.isFriend, enabled = false) {}
                x.relation == "sent" -> Tab(s.requestSent, enabled = false) {}
                x.relation != "self" -> {
                    var asked by remember(x) { mutableStateOf(false) }
                    Tab(if (x.relation == "asked") s.acceptOne else s.addOne, Modifier.testTag("add"), gold = true, enabled = !asked) {
                        asked = true
                        state.launch {
                            val r = state.addFriend(x.pid)
                            if (r == "err") asked = false else done = if (r == "friends" || r == "already") s.isFriend else s.requestSent
                        }
                    }
                }
            }
        }
    }
}

/** صفحه یک دوست (prof). */
@Composable
fun FriendPage(state: AppState, s: Strings) {
    val x = state.live?.friends?.firstOrNull { it.id == state.friend } ?: return
    Box(Modifier.fillMaxSize()) {
        Page {
            Box(Modifier.weight(1f)) {
                Hero(240f, 1f, x.level, -235f, -350f, 860f) {}
                Box(Modifier.fillMaxWidth().height(240.dp).background(Brush.verticalGradient(listOf(Color(0x5504161C), Color(0xB004161C)))))
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.fillMaxWidth().padding(top = 40.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Face(110f, x.look, Modifier.testTag("bigFace"), pic = x.pic, frame = x.frame, level = s.num(x.level))
                        Spacer(Modifier.height(30.dp))
                        Txt(x.name, size = 30f, weight = W900, line = 1.3f, align = TextAlign.Center)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Txt(s.title(x.title), Modifier.background(Ink.deep, RoundedCornerShape(12.dp)).padding(horizontal = 14.dp, vertical = 2.dp), size = 14f, weight = W800, color = Ink.champ)
                            Txt(s.status(x.on), size = 14f, color = Ink.mint)
                        }
                    }
                    Row(Modifier.fillMaxWidth().background(Ink.deep, Card).padding(horizontal = 20.dp, vertical = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(104.dp, 78.dp), contentAlignment = Alignment.Center) { remoteArt("/i/hand${x.level}.webp")?.let { Image(it, null, Modifier.size(120.dp, 90.dp)) } }
                        Column(Modifier.weight(1f)) {
                            Txt(s.levelNo(x.level), size = 14f, color = Ink.soft)
                            Txt(s.levelName(x.level), size = 22f, weight = W900, line = 1.4f)
                            Txt(s.points(x.points), size = 14f, color = Ink.soft)
                        }
                    }
                    Row(Modifier.fillMaxWidth().background(Ink.deep, Card).padding(horizontal = 8.dp, vertical = 16.dp)) {
                        val rate = if (x.games > 0) (x.wins * 100f / x.games).roundToInt() else 0
                        for ((n, what) in listOf(s.num(x.games) to s.games, s.num(x.wins) to s.wins, s.percent(rate) to s.winRate, s.num(x.hammers) to s.hammers)) Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Txt(n, size = 22f, weight = W900, line = 1.3f)
                            Txt(what, size = 14f, color = Ink.soft, align = TextAlign.Center)
                        }
                    }
                }
            }
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (x.watch) BigButton(s.watch, Modifier.testTag("watchFriend"), Ink.champ, Ink.night) { state.watchFriend(x.id) }
                BigButton(s.inviteTable, Modifier.testTag("inviteFriend"), if (x.watch) Ink.panel else Ink.champ, if (x.watch) Ink.pearl else Ink.night) { state.inviteFriend(x.id) }
                var sure by remember(x.id) { mutableStateOf(false) }
                LaunchedEffect(sure) { if (sure) { delay(4000); sure = false } }
                LineButton(if (sure) s.unfriendSure else s.unfriend, Modifier.testTag("unfriend")) {
                    if (!sure) sure = true else {
                        sure = false
                        state.launch { if (state.act("unfriend", "id" to x.id).isEmpty()) state.openFriends() }
                    }
                }
                LineButton(s.reportOrBlock, Modifier.testTag("report")) { state.report = x }
            }
        }
        BackButton(s.fa) { state.openFriends() }
    }
}

/** گزارش یا مسدود کردن (#rep). */
@Composable
fun BoxScope.ReportSheet(state: AppState, x: Friend, s: Strings) {
    val gray = Color(0xFF4D6268)
    var asked by remember(x.id) { mutableStateOf(false) }
    var sent by remember(x.id) { mutableStateOf(false) }
    var sure by remember(x.id) { mutableStateOf(false) }
    Column(
        Modifier.align(Alignment.BottomCenter).zIndex(6f).fillMaxWidth().background(Ink.pearl, RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
            .clickable(remember { MutableInteractionSource() }, null) {}.padding(16.dp).testTag("reportSheet"),
    ) {
        @Composable
        fun Button(text: String, modifier: Modifier = Modifier, ink: Color = Ink.night, enabled: Boolean = true, go: () -> Unit) =
            Box(modifier.heightIn(min = 44.dp).tap(enabled, go).alpha(if (enabled) 1f else .55f).background(Color(0x1204161C), RoundedCornerShape(22.dp)).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                Txt(text, size = 15f, weight = if (ink == Ink.night) W600 else W800, color = ink, align = TextAlign.Center)
            }
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Txt(s.reportOf(x.name), Modifier.weight(1f), size = 24f, weight = W900, line = 1.3f, color = Ink.night)
            Button(s.close, Modifier.testTag("closeReport")) { state.report = null }
        }
        Txt(s.whatWrong, Modifier.padding(bottom = 10.dp), size = 14f, line = 1.7f, color = gray)
        if (sent) Txt(s.reported, Modifier.padding(bottom = 10.dp), size = 16f, weight = W800, line = 1.7f, color = Color(0xFF0B5F4A))
        else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (two in s.reasons.chunked(2)) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((why, text) in two) Button(text, Modifier.weight(1f).testTag("why-$why"), enabled = !asked) {
                    asked = true
                    state.launch { if (state.act("report", "id" to x.id, "why" to why) == "done") sent = true; asked = false }
                }
            }
        }
        Box(Modifier.padding(vertical = 14.dp).fillMaxWidth().height(1.dp).background(Color(0x1F04161C)))
        Button(if (sure) s.blockSure else s.block(x.name), Modifier.fillMaxWidth().padding(bottom = 8.dp).testTag("block"), Color(0xFFB3240E), !asked) {
            if (!sure) sure = true else {
                asked = true
                state.launch {
                    if (state.act("block", "id" to x.id).isEmpty()) {
                        state.openFriends()
                        state.say(s.blocked(x.name))
                    } else asked = false
                }
            }
        }
        Txt(s.blockWhy, Modifier.padding(bottom = 10.dp), size = 14f, line = 1.7f, color = gray)
    }
}

/* ---------- رهنمای دوست شدن ---------- */

private const val FINGER = "M9 11V4.5a1.75 1.75 0 0 1 3.5 0V10l5.1 1c1.3.3 2.1 1.5 1.9 2.8l-.8 5.4a3 3 0 0 1-3 2.6h-4.2a3 3 0 0 1-2.4-1.2L4.6 15.300a1.700 1.700 0 0 1 2.5-2.3L9 14.800z"

/** انگشتی که جای زدن را نشان می‌دهد (.tap). */
@Composable
private fun BoxScope.Finger() {
    val shape = remember { PathParser().parsePathString(FINGER).toPath() }
    val run = rememberInfiniteTransition()
    val u by run.animateFloat(0f, 1f, infiniteRepeatable(tween(700, easing = FastOutSlowInEasing), RepeatMode.Reverse))
    Canvas(Modifier.align(Alignment.BottomEnd).offset(6.dp, 20.dp).size(34.dp).zIndex(2f).graphicsLayer { translationX = (4 - 4 * u) * density; translationY = (6 - 6 * u) * density; scaleX = 1f - .1f * u; scaleY = scaleX }) {
        scale(size.width / 24f, Offset.Zero) { drawPath(shape, Color(0xFFF8F4ED)); drawPath(shape, Color(0xFF04161C), style = Stroke(1.4f)) }
    }
}

@Composable
private fun Tapped(content: @Composable BoxScope.() -> Unit) = Box { content(); Finger() }

@Composable
private fun Small(text: String) = Txt(text, size = 13f, color = Ink.soft)

@Composable
private fun Down() = Txt("↓", size = 24f, line = 1f, color = Ink.champ)

@Composable
private fun RoundFace(look: Int, lit: Boolean = false) = Box(Modifier.size(44.dp).then(if (lit) Modifier.background(Ink.champ, CircleShape).padding(0.dp) else Modifier), contentAlignment = Alignment.Center) { Face(if (lit) 38f else 44f, look, radius = 22f, ring = false) }

@Composable
private fun Sign(text: String, dark: Boolean = false, icon: String? = null) = Row(
    Modifier.heightIn(min = 44.dp).background(if (dark) Ink.night else Ink.champ, RoundedCornerShape(22.dp)).padding(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
) {
    val ink = if (dark) Ink.champ else Ink.night
    if (icon != null) Icon(icon, 20.dp, ink)
    Txt(text, size = 15f, weight = W800, color = ink)
}

@Composable
private fun Someone(s: Strings, tail: @Composable () -> Unit) = Row(
    Modifier.widthIn(max = 300.dp).fillMaxWidth().heightIn(min = 48.dp).background(Ink.night, RoundedCornerShape(24.dp)).padding(horizontal = 8.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
) {
    RoundFace(3)
    Txt(s.someone, Modifier.weight(1f), size = 15f, weight = W700)
    tail()
}

@Composable
private fun Id() = Txt("1234 5678", size = 17f, weight = W900, color = Ink.night, direction = TextDirection.Ltr)

@Composable
private fun Picture(step: Int, s: Strings) = when (step) {
    0 -> {
        Small(s.onYours)
        Tapped { Sign(s.friendLink, icon = Icons.link) }
        Down()
        Small(s.onTheirs)
        Tapped {
            Column(Modifier.background(Color(0xFF0F6B5A), RoundedCornerShape(20.dp, 20.dp, 20.dp, 4.dp)).padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Txt(s.linkText, size = 14f)
                Txt("ramji.hoshmand.net/f/…", size = 14f, color = GoldText, direction = TextDirection.Ltr, underline = true)
            }
        }
    }
    1 -> {
        Small(s.onTheirs)
        Row(Modifier.heightIn(min = 48.dp).background(Ink.pearl, RoundedCornerShape(24.dp)).padding(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Txt(s.myId, size = 13f, color = Ink.night)
            Id()
            Icon(Icons.copy, 20.dp, Ink.night)
        }
        Down()
        Small(s.onYours)
        Row(Modifier.widthIn(max = 300.dp).fillMaxWidth().heightIn(min = 48.dp).background(Ink.night, RoundedCornerShape(24.dp)).padding(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.find, 20.dp, Ink.pearl)
            Txt("1234 5678", Modifier.weight(1f), size = 17f, weight = W900, direction = TextDirection.Ltr, align = TextAlign.Center)
            Txt(s.search, Modifier.padding(horizontal = 18.dp), size = 15f, weight = W800)
        }
        Someone(s) { Tapped { Sign(s.addOne) } }
    }
    2 -> {
        Row(Modifier.background(Brush.radialGradient(listOf(Color(0xFF0F6B5A), Color(0xFF0A4438))), androidx.compose.foundation.shape.GenericShape { size, _ -> addOval(androidx.compose.ui.geometry.Rect(Offset.Zero, size)) }).padding(horizontal = 34.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(26.dp)) {
            RoundFace(1)
            Tapped { RoundFace(3, lit = true) }
            RoundFace(5)
        }
        Down()
        Column(Modifier.background(Ink.pearl, RoundedCornerShape(24.dp)).padding(start = 28.dp, end = 28.dp, top = 10.dp, bottom = 12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            RoundFace(3)
            Txt(s.someone, weight = W700, color = Ink.night)
            Tapped { Sign(s.addAs(s.someone), dark = true) }
        }
    }
    else -> {
        Small(s.topOfPage)
        Someone(s) {
            Tapped { Box(Modifier.size(44.dp).background(Color(0xFF0F6B5A), CircleShape), contentAlignment = Alignment.Center) { Icon(Icons.ok, 22.dp, Ink.pearl) } }
            Box(Modifier.size(44.dp).background(Color(0x2AECD8B4), CircleShape), contentAlignment = Alignment.Center) { Icon(Icons.x, 22.dp, Ink.pearl) }
        }
        Down()
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.ok, 26.dp, Ink.mint)
            Txt(s.done, weight = W700, color = Ink.mint)
        }
    }
}

/** متنی که کلمه‌های میان <b> در آن طلایی و درشت است. */
@Composable
private fun Marked(text: String) = BasicText(
    buildAnnotatedString {
        for ((i, part) in text.split("<b>", "</b>").withIndex()) if (i % 2 == 1) withStyle(SpanStyle(Ink.champ, fontWeight = W700)) { append(part) } else append(part)
    },
    style = TextStyle(color = Ink.pearl, fontSize = 16.sp, lineHeight = 27.2.sp, fontFamily = vazir(), textDirection = LocalReading.current),
)

/** چهار قدم دوست شدن، با تصویر (#fhelp). */
@Composable
fun Guide(s: Strings, close: () -> Unit) {
    var at by remember { mutableStateOf(0) }
    val step = s.steps[at]
    Column(
        Modifier.fillMaxSize().zIndex(7f).background(Ink.night).clickable(remember { MutableInteractionSource() }, null) {}.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp).testTag("guide"),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val wide = Modifier.widthIn(max = 420.dp).fillMaxWidth()
        Row(wide.height(56.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Txt(s.step(at + 1, s.steps.size), Modifier.padding(top = 23.dp), size = 14f, color = Ink.soft)
            Box(Modifier.size(44.dp).tap(onClick = close).background(Color(0x1FECD8B4), CircleShape).semantics { contentDescription = s.close }.testTag("closeGuide"), contentAlignment = Alignment.Center) { Icon(Icons.x, 22.dp, Ink.champ) }
        }
        androidx.compose.runtime.key(at) {
            Column(wide.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Txt(step[0], Modifier.fillMaxWidth(), size = 22f, weight = W900, align = TextAlign.Center)
                Column(Modifier.fillMaxWidth().background(Ink.deep, Card).padding(horizontal = 12.dp, vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) { Picture(at, s) }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for ((i, line) in step.drop(1).withIndex()) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Txt("${i + 1}.", Modifier.size(20.dp, 27.dp), line = 1.7f, align = TextAlign.End)
                        Marked(line)
                    }
                }
            }
        }
        Row(wide.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            for (next in listOf(false, true)) Box(
                Modifier.weight(1f).height(52.dp).alpha(if (!next && at == 0) .35f else 1f).tap(next || at > 0) { if (!next) at-- else if (at < s.steps.size - 1) at++ else close() }
                    .background(if (next) Ink.champ else Color(0x1FECD8B4), RoundedCornerShape(26.dp)).testTag(if (next) "guideNext" else "guideBack"),
                contentAlignment = Alignment.Center,
            ) { Txt(if (!next) s.previous else if (at < s.steps.size - 1) s.following else s.understood, size = 15f, weight = W800, color = if (next) Ink.night else Ink.champ) }
        }
    }
}
