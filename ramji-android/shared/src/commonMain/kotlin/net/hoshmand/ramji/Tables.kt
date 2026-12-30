package net.hoshmand.ramji

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import net.hoshmand.ramji.res.Res
import net.hoshmand.ramji.res.coin
import net.hoshmand.ramji.res.lead
import org.jetbrains.compose.resources.painterResource

/* ساختن میز، میدان‌های سکه، میز انتظار و جستجو: #bet، #arena، #lobby و #find در سایت. */

private val Box2 = Color(0xFF0A2F3A)
private val Pale = Color(0xFFCFE3E2)
private val Dim = Color(0xFFA9C9C9)

/** عنوان صفحه‌های درونی (.sub>h1). */
@Composable
private fun ColumnScope.Title(text: String) = Box(Modifier.fillMaxWidth().padding(top = 18.dp, start = 66.dp, end = 66.dp), contentAlignment = Alignment.TopCenter) {
    Txt(text, size = 24f, weight = W900, line = 1.35f, align = TextAlign.Center)
}

/** سکه من (.cn2). */
@Composable
private fun Purse(coins: Int, s: Strings) = LeftToRight {
    Row(
        Modifier.height(44.dp).background(Ink.night, RoundedCornerShape(22.dp)).border(1.dp, Color(0x4DECD8B4), RoundedCornerShape(22.dp)).padding(start = 8.dp, end = 14.dp).testTag("purse"),
        horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(painterResource(Res.drawable.coin), null, Modifier.size(28.dp))
        Txt(s.money(coins), weight = W900, color = GoldText)
    }
}

/** عدد و سکه کنارش (PCS). */
@Composable
private fun Coins(n: Int, s: Strings, size: Float, side: Int) = Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
    Txt(s.money(n), size = size, weight = W900, color = GoldText, maxLines = 1)
    Image(painterResource(Res.drawable.coin), null, Modifier.size(side.dp))
}

@Composable
private fun Segments(content: @Composable RowScope.() -> Unit) =
    Row(Modifier.fillMaxWidth().background(Color(0xFF061F27), RoundedCornerShape(26.dp)).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), content = content)

@Composable
private fun RowScope.Segment(text: String, on: Boolean, tag: String, small: String? = null, enabled: Boolean = true, go: () -> Unit) {
    val ink = if (on) Ink.night else Ink.soft
    Column(
        Modifier.weight(1f).heightIn(min = if (small != null) 56.dp else 44.dp).tap(enabled, go).alpha(if (enabled) 1f else .45f).background(if (on) Ink.champ else Color.Transparent, RoundedCornerShape(22.dp)).padding(horizontal = 6.dp).testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Txt(text, size = 15f, weight = W800, line = 1.35f, color = ink)
        if (small != null) Txt(small, size = 12f, weight = W600, line = 1.35f, color = ink, maxLines = 1)
    }
}

/** ۵۰ یا ۱۰۰ امتیاز. */
@Composable
private fun Lengths(goal: Int, s: Strings, pick: (Int) -> Unit) = Segments {
    for (g in listOf(50, 100)) Segment(s.toPoints(g), goal == g, "goal$g", s.lengthNote(g)) { pick(g) }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) = Column(Modifier.fillMaxWidth().background(Box2, RoundedCornerShape(26.dp)).padding(16.dp)) {
    Txt(title, Modifier.padding(bottom = 10.dp), size = 17f, weight = W900)
    content()
}

/** میز با دوستان: طول بازی و شرط (betUi). */
@Composable
fun BetPage(state: AppState, s: Strings) = Box(Modifier.fillMaxSize()) {
    val coins = state.live?.coins?.takeIf { state.token != null }
    val staked = state.staked && coins != null
    Page(14) {
        Title(s.withFriends)
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (coins != null) Purse(coins, s)
            Section(s.length) { Lengths(state.tableGoal, s, state::tableTo) }
            Section(s.coinsTitle) {
                Segments { for (on in listOf(false, true)) Segment(s.stakeKind(on), staked == on, "stake$on", enabled = !on || coins != null) { state.staked = on } }
                if (!staked) Txt(if (coins != null) s.freePrize(state.tableGoal) else s.stakeLogin, Modifier.padding(top = 12.dp, bottom = 10.dp), size = 14f, line = 1.75f, color = Pale)
                else {
                    Txt(s.stakeAsk, Modifier.padding(top = 12.dp, bottom = 10.dp), size = 14f, line = 1.75f, color = Pale)
                    StakeField(state, coins!!, s)
                    PayRow(s.firstGets, state.stake * 2, s)
                    PayRow(s.secondBack, state.stake, s)
                }
            }
        }
        BigButton(s.makeTable, Modifier.padding(horizontal = 16.dp).testTag("make"), Ink.champ, Ink.night, !state.busy && (!staked || state.stake in STAKES && state.stake <= coins!!)) { state.createTable() }
    }
    BackButton(s.fa) { state.openMenu() }
}

@Composable
private fun PayRow(text: String, n: Int, s: Strings) = Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
    Txt(text, Modifier.weight(1f), weight = W700)
    Coins(n, s, 18f, 22)
}

/** رقم‌های لاتین، فارسی و عربی؛ دیگر نشانه‌ها دور انداخته می‌شود. */
internal fun digits(text: String): String = text.mapNotNull { c ->
    when (c) { in '0'..'9' -> c; in '۰'..'۹' -> '0' + (c - '۰'); in '٠'..'٩' -> '0' + (c - '٠'); else -> null }
}.joinToString("")

/** گام دکمه‌های کمتر و بیشتر. */
internal fun stepped(n: Int, up: Boolean): Int {
    val step = if (n >= 20_000) 5000 else if (n >= 2000) 500 else 50
    return (if (up) (n / step + 1) * step else ((n + step - 1) / step - 1) * step).coerceIn(STAKES)
}

@Composable
private fun StakeField(state: AppState, coins: Int, s: Strings) = LeftToRight {
    val focus = LocalFocusManager.current
    fun shown(n: Int) = (if (n > 0) s.money(n) else "").let { TextFieldValue(it, TextRange(it.length)) }
    var text by remember(s) { mutableStateOf(shown(state.stake)) }
    val check = {
        val n = state.stake
        if (n !in STAKES) state.say(s.stakeRange(STAKES.first, STAKES.last)) else if (n > coins) state.say(s.needCoins(n - coins))
    }
    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        @Composable
        fun Step(sign: String, up: Boolean) = Box(
            Modifier.size(52.dp).tap { state.stake = stepped(state.stake, up); text = shown(state.stake); check() }.background(Color(0xFF0E4A5A), CircleShape).testTag(if (up) "more" else "less"),
            contentAlignment = Alignment.Center,
        ) { Txt(sign, size = 26f, weight = W900) }
        Step("−", false)
        Row(
            Modifier.weight(1f).height(60.dp).background(Ink.night, RoundedCornerShape(20.dp)).border(2.dp, Ink.champ, RoundedCornerShape(20.dp)).padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(painterResource(Res.drawable.coin), null, Modifier.size(28.dp))
            BasicTextField(
                text,
                {
                    // نشانگر همیشه پس از آخرین رقم
                    state.stake = digits(it.text).take(9).toIntOrNull() ?: 0
                    text = shown(state.stake)
                },
                Modifier.weight(1f).testTag("stake"), singleLine = true,
                textStyle = TextStyle(color = GoldText, fontSize = 26.sp, fontWeight = W900, fontFamily = vazir(), textAlign = TextAlign.Center, textDirection = TextDirection.Ltr),
                cursorBrush = SolidColor(Ink.mint),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focus.clearFocus(); check() }),
            )
        }
        Step("+", true)
    }
}

/** فهرست میدان‌های سکه (arena). */
@Composable
fun ArenaPage(state: AppState, s: Strings) = Box(Modifier.fillMaxSize()) {
    val coins = state.live?.coins?.takeIf { state.token != null }
    Page(14) {
        Title(s.arenaTitle)
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (coins != null) Purse(coins, s) else {
                Txt(s.arenaLogin, Modifier.fillMaxWidth().background(Ink.deep, RoundedCornerShape(28.dp)).padding(horizontal = 20.dp, vertical = 28.dp), size = 14f, line = 1.8f, color = Color(0xFFD5E4E5))
                BigButton(s.signIn, Modifier.testTag("arenaSign"), Color.White, Ink.night, icon = { GoogleMark(26.dp) }, enabled = !state.signingIn) { state.signIn() }
            }
            Lengths(state.arenaGoal, s, state::arenaTo)
            for ((i, entry) in ARENAS.withIndex()) {
                val poor = coins != null && entry > coins
                Row(
                    Modifier.fillMaxWidth().height(IntrinsicSize.Min).heightIn(min = 136.dp).tap(!state.busy) { state.enterArena(i + 1) }.clip(RoundedCornerShape(26.dp)).background(Box2)
                        .then(if (poor) Modifier.border(1.dp, Color(0x26ECD8B4), RoundedCornerShape(26.dp)) else Modifier).testTag("arena${i + 1}"),
                ) {
                    Column(Modifier.weight(1f).fillMaxHeight().padding(start = 18.dp, top = 12.dp, bottom = 12.dp).alpha(if (poor) .72f else 1f), verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)) {
                        Txt(s.arenaName(i + 1), size = 21f, weight = W900, line = 1.35f)
                        Txt(s.arenaLook(i + 1), size = 13f, color = Dim)
                        Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            for ((what, n) in listOf(s.entry to entry, s.firstGets to entry * 2)) Column(Modifier.weight(1f)) {
                                Txt(what, size = 13f, color = Pale)
                                Coins(n, s, 16f, 19)
                            }
                        }
                    }
                    Box(Modifier.width(134.dp).fillMaxHeight().clipToBounds()) {
                        // matchParentSize: بلندی کارت از نوشته است، نه از عکس
                        remoteArt("/i/tablea${i + 1}.webp")?.let {
                            Image(it, null, Modifier.matchParentSize().wrapContentSize(Alignment.CenterEnd, unbounded = true).offset(x = 122.dp).requiredSize(250.dp))
                        }
                    }
                }
            }
            Txt(s.arenaNote, Modifier.fillMaxWidth().background(Ink.deep, RoundedCornerShape(28.dp)).padding(horizontal = 20.dp, vertical = 28.dp), size = 14f, line = 1.8f, color = Color(0xFFD5E4E5))
        }
    }
    BackButton(s.fa) { state.openMenu() }
}

/** زمان بازی و خطاها، تا میز باز شود. */
@Composable
private fun Before(state: AppState, game: Online, s: Strings) {
    LaunchedEffect(game) { while (true) { game.tick(); delay(250) } }
    val problem = game.problem
    LaunchedEffect(problem) { if (problem != null) { state.say(s.error(problem)); game.problem = null } }
    state.platform.keepAwake()
}

/** جای خالی که آرام می‌تپد (.plus و wait). */
@Composable
private fun Vacant() {
    val beat = rememberInfiniteTransition()
    val u by beat.animateFloat(0f, 0f, infiniteRepeatable(keyframes { durationMillis = 2200; 0f at 0; 1f at 1100; 0f at 2200 }))
    Box(
        Modifier.size(74.dp).graphicsLayer { scaleX = 1f - .06f * u; scaleY = scaleX; alpha = 1f - .35f * u }.background(Color(0x8004161C), RoundedCornerShape(18.dp)).drawBehind {
            val w = 2.dp.toPx()
            drawRoundRect(Color(0xA6ECD8B4), Offset(w / 2, w / 2), Size(size.width - w, size.height - w), CornerRadius(17.dp.toPx()), Stroke(w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3 * w, 2 * w))))
        },
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.plus, 28.dp, Ink.champ) }
}

/** میز شما: سه چوکی، لینک دعوت و دوستان آنلاین (lobby). */
@Composable
fun LobbyPage(state: AppState, game: Online, s: Strings) {
    Before(state, game, s)
    val view = game.view
    val here = view.seats.count { it != null }
    val near = game.near
    val address = "ramji.hoshmand.net/t/${game.seat.code}"
    Page {
        Hero(430f, 1f, state.profile?.takeIf { state.token != null }?.table ?: 1, -125f, 4f, 640f) {
            Txt(s.yourTable, Modifier.offset(y = 18.dp).fillMaxWidth(), size = 40f, weight = W900, line = 1.25f, align = TextAlign.Center, shadow = OnTable)
            LeftToRight { Box(Modifier.fillMaxSize()) { for (p in listOf(1, 0, 2)) Place(game, p, s) } }
            if (view.bet == 0) Txt(if (near != null && !near.host) s.nrWait else if (here < 3) s.seated(here) else s.tableFull, Modifier.offset(y = 206.dp).fillMaxWidth().testTag("count"), size = 19f, weight = W900, color = GoldText, align = TextAlign.Center, shadow = OnTable)
        }
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (near == null && here < 3) {
                Column(
                    Modifier.fillMaxWidth().heightIn(min = 88.dp).tap { if (state.platform.share("${s.tableText} https://$address")) state.say(s.tableCopied) }.clip(RoundedCornerShape(30.dp)).background(Ink.champ).sheen().padding(horizontal = 22.dp, vertical = 12.dp).testTag("share"),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Txt(s.shareTable, size = 21f, weight = W900, line = 1.35f, color = Ink.night)
                    Txt(s.shareWhy, size = 14f, color = Color(0xFF3B3626))
                }
                androidx.compose.foundation.text.selection.SelectionContainer {
                    Txt(address, Modifier.fillMaxWidth().testTag("link"), size = 14f, color = Color(0xFFC9DADC), align = TextAlign.Center, direction = TextDirection.Ltr)
                }
            }
            if (state.near?.free == true) BigButton(s.nrAdd, Modifier.testTag("nadd"), Ink.champ, Ink.night) { state.near.fix() }
            if (near == null) Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Txt(s.stakeRules(view.goal, view.bet), Modifier.testTag("rules"), weight = W800, align = TextAlign.Center)
                if (view.bet > 0) {
                    if (here < 3) Txt(s.seated(here), size = 14f, line = 1.7f, color = Dim)
                    if (view.paid) Txt(s.acceptedNote, size = 14f, line = 1.7f, color = Dim, align = TextAlign.Center)
                    else BigButton(s.accept(view.bet), Modifier.testTag("accept"), Ink.champ, Ink.night) { state.launch { if (game.acceptBet()) state.sounds.play("bet"); state.refresh() } }
                }
            }
            if (near == null && view.lead == 0) Switch(s.watching, s.watchingWhy, view.open, "open") { state.launch { if (game.openWatching(!view.open) == "net") state.say(s.error("net")) } }
            val friends = if (near == null && here < 3) state.live?.online.orEmpty().filter { x -> view.seats.none { it?.uid == x.id } } else emptyList()
            if (friends.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Txt(s.callFriends, size = 16f, weight = W800)
                for (x in friends) FriendRow(x, s.status(x.on)) {
                    val at = state.sent[x.id]
                    Tab(if (at != null) s.invited else s.inviteOne, Modifier.testTag("call-${x.id}"), enabled = at == null || state.platform.clock() - at >= 30_000) { state.launch { state.invite(x.id, game.seat.code) } }
                }
            }
            LineButton(s.quit, Modifier.testTag("away")) { game.leave() }
        }
    }
}

/** یک چوکی میز انتظار. جای ۰ خود من است، پایین میز. */
@Composable
private fun BoxScope.Place(game: Online, p: Int, s: Strings) {
    val view = game.view
    val person = view.seats[p]
    // در بازی بی‌انترنت تنها میزبان کامپیوتر می‌نشاند
    val changes = game.near?.host != false
    val spot = when (p) { 1 -> Modifier.align(Alignment.TopEnd).offset((-14).dp, 92.dp); 2 -> Modifier.offset(14.dp, 92.dp); else -> Modifier.offset(130.dp, 250.dp) }
    Box(spot.width(130.dp).testTag("place$p"), contentAlignment = Alignment.TopCenter) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (person == null) {
                Vacant()
                Txt(s.seatEmpty, size = 15f, weight = W800, shadow = OnTable, align = TextAlign.Center)
                if (view.bet == 0 && changes) SeatButton(s.putComputer, "bot$p") { game.addComputer(p) }
            } else {
                Portrait(person, 64f, Modifier.padding(top = 12.dp, bottom = 16.dp))
                Txt(if (p == 0) s.youAre(person.name) else nameOf(person, p, s), size = 15f, weight = W800, shadow = OnTable, align = TextAlign.Center)
                if (changes && (person.bot > 0 || p != 0 && !person.present)) SeatButton(s.remove, "unbot$p") { game.removeSeat(p) }
                else if (view.bet > 0) Txt(s.hasPaid(person.paid), Modifier.background(Color(0xB304161C), RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 4.dp), size = 14f, weight = W700, color = if (person.paid) Ink.mint else Pale)
            }
        }
        if (person != null && view.lead == p) Image(
            painterResource(Res.drawable.lead), null,
            Modifier.offset((-38).dp, (-30).dp).width(56.dp).graphicsLayer { rotationZ = -17f }.zIndex(2f), contentScale = ContentScale.FillWidth,
        )
    }
}

@Composable
private fun SeatButton(text: String, tag: String, go: () -> Unit) =
    Box(Modifier.heightIn(min = 40.dp).tap(onClick = go).background(Color(0xB304161C), RoundedCornerShape(20.dp)).padding(horizontal = 14.dp).testTag(tag), contentAlignment = Alignment.Center) {
        Txt(text, size = 14f, weight = W700, color = Ink.champ)
    }

/** دکمه بی‌زمینه سرخ (.b1.line). */
@Composable
fun LineButton(text: String, modifier: Modifier = Modifier, go: () -> Unit) =
    Box(modifier.fillMaxWidth().heightIn(min = 48.dp).tap(onClick = go), contentAlignment = Alignment.Center) { Txt(text, size = 18f, weight = W800, color = Color(0xFFFF9C8D), align = TextAlign.Center) }

/** کلید روشن و خاموش با شرح (.swr). */
@Composable
private fun Switch(title: String, text: String, on: Boolean, tag: String, go: () -> Unit) = Row(
    Modifier.fillMaxWidth().tap(onClick = go).background(Ink.deep, RoundedCornerShape(24.dp)).padding(horizontal = 18.dp, vertical = 12.dp).testTag(tag),
    horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically,
) {
    Column(Modifier.weight(1f)) {
        Txt(title, weight = W800)
        Txt(text, Modifier.alpha(.8f), size = 13f, line = 1.6f)
    }
    Toggle(on)
}

/** جستجوی بازیکن در میدان سکه (find)؛ ساعت از سرور است. */
@Composable
fun FindPage(state: AppState, game: Online, s: Strings) {
    Before(state, game, s)
    val view = game.view
    val n = view.arena
    val full = view.seats.all { it != null }
    var asked by remember(game) { mutableStateOf(false) }
    Page {
        Hero(396f, 1f, 1, -15f, -16f, 420f, art = remoteArt("/i/tablea$n.webp")) {
            Txt(s.arenaOf(n), Modifier.offset(y = 18.dp).fillMaxWidth(), size = 30f, weight = W900, line = 1.25f, align = TextAlign.Center, shadow = OnTable)
        }
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val left = ((view.till - game.now + 999) / 1000).coerceAtLeast(0).toInt()
            Txt(if (full) s.everyoneHere else s.looking(left), Modifier.fillMaxWidth().testTag("looking"), size = 23f, weight = W900, line = 1.4f, align = TextAlign.Center)
            Txt(s.arenaRules(view.goal, view.bet), Modifier.fillMaxWidth(), size = 15f, line = 1.7f, color = Pale, align = TextAlign.Center)
            Row(Modifier.padding(vertical = 6.dp).height(androidx.compose.foundation.layout.IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (p in 0..2) {
                    val person = view.seats[p]
                    Column(Modifier.weight(1f).fillMaxHeight().background(Box2, RoundedCornerShape(24.dp)).padding(start = 6.dp, end = 6.dp, top = 24.dp, bottom = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        if (person != null) Portrait(person, 60f) else Box(Modifier.size(60.dp).background(Ink.night, RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) { Txt("?", size = 28f, color = Color(0xFF6FA6A8)) }
                        Spacer(Modifier.height(22.dp))
                        Txt(if (person == null) s.seatEmpty else if (p == 0) s.you else nameOf(person, p, s), size = 15f, weight = W800, line = 1.35f, align = TextAlign.Center)
                        Txt(if (person == null) s.searching else s.here, Modifier.padding(top = 2.dp), size = 13f, color = Dim)
                    }
                }
            }
            Txt(if (ARENAS[n - 1] <= 1000) s.computersCome else s.onlyPeople, Modifier.fillMaxWidth(), size = 15f, line = 1.7f, color = Pale, align = TextAlign.Center)
        }
        // در لحظه آغاز دیگر لغو نمی‌شود
        val late = full && view.startAt > 0 && view.startAt - game.now < 700
        BigButton(s.cancelSearch, Modifier.padding(horizontal = 16.dp).alpha(if (late) 0f else 1f).testTag("cancel"), enabled = !late && !asked) { asked = true; state.cancelSearch(game) }
    }
}
