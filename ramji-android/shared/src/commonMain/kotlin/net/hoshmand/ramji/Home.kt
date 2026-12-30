package net.hoshmand.ramji

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import net.hoshmand.ramji.res.Res
import net.hoshmand.ramji.res.ava13
import net.hoshmand.ramji.res.ava14
import net.hoshmand.ramji.res.coin
import net.hoshmand.ramji.res.tablea8
import org.jetbrains.compose.resources.painterResource

internal val GoldText = Color(0xFFFFE9BF)

/** صفحه‌های بیرون از میز: ورود، منو و دیگر صفحه‌ها، و انتظار پیش از آغاز؛ چیده مثل index.html سایت. */
@Composable
fun HomeScreen(state: AppState, s: Strings, table: Online? = null) {
    val page = if (table != null) "table" else state.page
    // برگشت گوشی: صفحه دوست به دوستان و دیگر صفحه‌ها به منو. از میز انتظار تنها با دکمه‌اش بیرون می‌شوند
    state.platform.backHandler(state.entered && (table != null || page != "menu" || state.guide || state.report != null || state.choosing != null)) {
        when {
            state.report != null -> state.report = null
            state.choosing != null -> state.choosing = null
            state.guide -> state.guide = false
            table != null -> {}
            else -> state.go(if (page == "prof") "friends" else "menu")
        }
    }
    Box(Modifier.fillMaxSize().background(Ink.night), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.widthIn(max = 460.dp).fillMaxSize().imePadding()) {
            when {
                table != null -> if (table.view.arena > 0) FindPage(state, table, s) else LobbyPage(state, table, s)
                !state.entered -> Login(state, s)
                page == "friends" -> FriendsPage(state, s)
                page == "prof" -> FriendPage(state, s)
                page == "bet" -> BetPage(state, s)
                page == "arena" -> ArenaPage(state, s)
                else -> Menu(state, s)
            }
            if (state.entered && (page == "menu" || page == "friends")) Nav(state, s, page, Modifier.align(Alignment.BottomCenter))
            state.report?.let { ReportSheet(state, it, s) }
            if (state.guide) Guide(s) { state.guide = false }
            state.choosing?.let { Choice(state, it, s) }
            state.note?.let { Notice(it) }
        }
    }
}

/** بازی نیمه‌کاره با کامپیوتر: ادامه یا بازی جدید (#ask در سایت). */
@Composable
private fun Choice(state: AppState, total: List<Int>, s: Strings) = Box(
    Modifier.fillMaxSize().zIndex(9f).background(Color(0xCC02090C)).pointerInput(Unit) { detectTapGestures {} }.padding(20.dp).testTag("choice"), contentAlignment = Alignment.Center,
) {
    @Composable
    fun Line(text: String, tag: String, fill: Color, ink: Color, go: () -> Unit) =
        Box(Modifier.fillMaxWidth().heightIn(min = 52.dp).tap(onClick = go).background(fill, RoundedCornerShape(26.dp)).testTag(tag), contentAlignment = Alignment.Center) { Txt(text, size = 16f, weight = W700, color = ink) }
    Column(Modifier.widthIn(max = 380.dp).fillMaxWidth().background(Ink.pearl, RoundedCornerShape(30.dp)).padding(start = 22.dp, end = 22.dp, top = 26.dp, bottom = 14.dp)) {
        Txt(s.play, size = 22f, weight = W700, line = 1.4f, color = Ink.night)
        Txt(s.unfinishedPc(total), Modifier.padding(top = 6.dp, bottom = 18.dp), size = 15f, line = 1.75f, color = Color(0xFF4D6268))
        Line(s.pcOld, "resume", Ink.night, Color.White) { state.resume() }
        Spacer(Modifier.height(10.dp))
        Line(s.pcNew, "newGame", Color(0x1404161C), Ink.night) { state.newGame() }
        Spacer(Modifier.height(10.dp))
        Line(s.pcNo, "choiceBack", Color.Transparent, Color(0xFF4D6268)) { state.choosing = null }
    }
}

/** پیام بالای صفحه (#note). */
@Composable
fun BoxScope.Notice(text: String) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        Modifier.align(Alignment.TopCenter).padding(start = 16.dp, end = 16.dp, top = 14.dp).widthIn(max = 396.dp).fillMaxWidth().zIndex(8f)
            .dropShadow(shape, Shadow(30.dp, Color(0xCC000000), offset = DpOffset(0.dp, 12.dp))).background(Color(0xFF061F27), shape)
            .border(1.dp, Ink.champ, shape).padding(horizontal = 18.dp, vertical = 12.dp).testTag("note"),
    ) { Txt(text) }
}

/** نوار پایین: بازی، دوستان (با حساب) و من. */
@Composable
fun Nav(state: AppState, s: Strings, here: String, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(33.dp)
    Row(
        modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp).widthIn(max = 428.dp).fillMaxWidth().height(66.dp)
            .dropShadow(shape, Shadow(34.dp, Color(0xAA000000), offset = DpOffset(0.dp, 16.dp)))
            .background(Color(0xFF061F27), shape).border(1.dp, Color(0x33ECD8B4), shape).padding(5.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        NavTab(Icons.cards, s.navPlay, here == "menu", 0, s, "navPlay") { state.openMenu() }
        if (state.token != null) NavTab(Icons.two, s.navFriends, here == "friends", state.live?.requests?.size ?: 0, s, "navFriends") { state.openFriends() }
        NavTab(Icons.me, s.me, here == "acct", 0, s, "me") { state.openMe() }
    }
}

@Composable
private fun RowScope.NavTab(icon: String, text: String, on: Boolean, badge: Int, s: Strings, tag: String, go: () -> Unit) {
    val ink = if (on) Ink.night else Ink.soft
    Box(Modifier.weight(1f).fillMaxHeight().tap(onClick = go).clip(RoundedCornerShape(28.dp)).background(if (on) Ink.champ else Color.Transparent).testTag(tag), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Icon(icon, 24.dp, ink)
            Txt(text, size = 13f, weight = if (on) W800 else W600, color = ink)
        }
        if (badge > 0) Box(Modifier.align(Alignment.TopCenter).offset(x = 16.dp, y = 4.dp).size(20.dp).background(Ink.coral, CircleShape), contentAlignment = Alignment.Center) {
            Txt(s.num(badge), size = 13f, weight = W700, color = Color(0xFF2A0803), line = 1.2f)
        }
    }
}

/** دکمه بزرگ (.b1). */
@Composable
fun BigButton(text: String, modifier: Modifier = Modifier, fill: Color = Ink.panel, ink: Color = Ink.pearl, enabled: Boolean = true, icon: @Composable () -> Unit = {}, onClick: () -> Unit) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 58.dp).tap(enabled, onClick).clip(RoundedCornerShape(29.dp)).background(if (enabled) fill else Ink.deep).then(if (fill == Ink.champ) Modifier.sheen() else Modifier),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically,
    ) {
        icon()
        Txt(text, size = 18f, weight = W800, color = if (enabled) ink else Ink.soft)
    }
}

/** فارسی | English (.seg.lang2). */
@Composable
private fun Languages(state: AppState) {
    Row(Modifier.background(Color(0xFF061F27), RoundedCornerShape(26.dp)).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (l in listOf("fa", "en")) {
            val on = (l == "fa") == state.fa
            Box(Modifier.height(44.dp).tap { state.language(l == "fa") }.background(if (on) Ink.champ else Color.Transparent, RoundedCornerShape(22.dp)).padding(horizontal = 14.dp).testTag("lang-$l"), contentAlignment = Alignment.Center) {
                Txt(if (l == "fa") "فارسی" else "English", size = 15f, weight = W800, color = if (on) Ink.night else Ink.soft)
            }
        }
    }
}

/** صفحه ورود (#login). */
@Composable
private fun Login(state: AppState, s: Strings) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val tall = maxHeight
    val k = ((tall.value - 310) / 492).coerceIn(.56f, 1f)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Column(Modifier.fillMaxWidth().heightIn(min = tall), horizontalAlignment = Alignment.CenterHorizontally) {
            Hero(492f, k, 1, -125f, 4f, 640f) {
                Hand(150f)
                Txt(s.name, Modifier.offset(y = 306.dp).fillMaxWidth(), size = 58f, weight = W900, line = 1.25f, align = TextAlign.Center, shadow = OnTable)
            }
            Spacer(Modifier.height(22.dp))
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                val lead = when {
                    state.signingIn -> s.connecting
                    state.signFailed -> s.signFailed
                    state.invited -> s.invitedBy
                    else -> null
                }
                if (lead != null) Txt(lead, Modifier.fillMaxWidth(), color = Ink.champ, align = TextAlign.Center)
                BigButton(s.signIn, Modifier.testTag("signIn"), Color.White, Ink.night, icon = { GoogleMark(26.dp) }, enabled = !state.signingIn) { state.signIn() }
                BigButton(s.asGuest, Modifier.testTag("guest"), icon = { Icon(Icons.me, 26.dp, Ink.pearl) }) { state.enterAsGuest() }
                Txt(s.whyGoogle, Modifier.fillMaxWidth(), size = 14f, color = Ink.soft, align = TextAlign.Center)
            }
            Spacer(Modifier.weight(1f).heightIn(min = 14.dp))
            Languages(state)
            Txt(s.privacy, Modifier.tap { state.platform.browse("https://ramji.hoshmand.net/privacy") }.padding(horizontal = 4.dp, vertical = 12.dp), size = 14f, color = Ink.soft, underline = true)
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** منوی بازی (#menu). بلندی میز از جایی که دیگر چیزها می‌گیرند حساب می‌شود (fitTop در app.js). */
@Composable
private fun Menu(state: AppState, s: Strings) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val tall = maxHeight
    val online = state.live?.online?.isNotEmpty() == true
    // اگر جا کم باشد، سطرها کوتاه می‌شود تا میز دیده شود
    var short by remember(tall, online, state.fresh, state.live?.gift, state.live?.invites?.size) { mutableStateOf(false) }
    val tight = online || short
    val gap = if (tight) 10 else 12
    Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        SubcomposeLayout(Modifier.fillMaxWidth()) { limits ->
            val free = Constraints(minWidth = limits.maxWidth, maxWidth = limits.maxWidth)
            val rest = subcompose("rest") { MenuRest(state, s, tight) }.map { it.measure(free) }
            val height = rest.sumOf { it.height }
            val room = tall.value - 108 - height.toDp().value - gap
            if (!tight && room < 492 * .56f) short = true
            val hero = subcompose("hero") { MenuHero(state, s, (room / 492).coerceIn(.4f, 1f)) }.map { it.measure(free) }
            val top = hero.maxOf { it.height } + gap.dp.roundToPx()
            layout(limits.maxWidth, maxOf(top + height + 108.dp.roundToPx(), tall.roundToPx())) {
                hero.forEach { it.place(0, 0) }
                rest.forEach { it.place(0, top) }
            }
        }
    }
}

@Composable
private fun MenuHero(state: AppState, s: Strings, k: Float) {
    val live = state.live
    val profile = state.profile?.takeIf { state.token != null }
    Hero(492f, k, profile?.table ?: 1, -125f, 4f, 640f) {
        Txt(s.name, Modifier.offset(y = 18.dp).fillMaxWidth(), size = 40f, weight = W900, line = 1.25f, align = TextAlign.Center, shadow = OnTable)
        // سکه همیشه در گوشه پایان سطر
        if (live != null) Row(
            Modifier.align(Alignment.TopEnd).padding(horizontal = 14.dp).offset(y = 18.dp).height(44.dp).tap { state.openMe("gifts") }
                .background(Color(0xB304161C), RoundedCornerShape(22.dp)).border(1.dp, Color(0x4DECD8B4), RoundedCornerShape(22.dp)).testTag("coins"),
            verticalAlignment = Alignment.CenterVertically,
        ) { LeftToRight {
            Row(Modifier.padding(start = 6.dp, end = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Image(painterResource(Res.drawable.coin), null, Modifier.size(34.dp))
                Txt(s.money(live.coins), weight = W900, color = GoldText)
            }
        } }
        // چوکی اول دست راست است، در هر دو زبان
        LeftToRight { Box(Modifier.fillMaxSize()) { for (i in 0..1) {
            val friend = live?.online?.firstOrNull { it.id == state.picks.getOrNull(i) }
            Column(Modifier.align(if (i == 0) Alignment.TopEnd else Alignment.TopStart).padding(horizontal = 24.dp).offset(y = 92.dp).width(112.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (friend == null) {
                    Box(Modifier.size(74.dp).tap { state.fillSeat() }.background(Color(0x8004161C), RoundedCornerShape(18.dp)).drawBehind {
                        val w = 2.dp.toPx()
                        drawRoundRect(Color(0xA6ECD8B4), Offset(w / 2, w / 2), Size(size.width - w, size.height - w), CornerRadius(17.dp.toPx()), Stroke(w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3 * w, 2 * w))))
                    }.testTag("seat$i"), contentAlignment = Alignment.Center) { Icon(Icons.plus, 28.dp, Ink.champ) }
                    Spacer(Modifier.height(8.dp))
                } else {
                    Face(58f, friend.look, Modifier.padding(top = 10.dp).tap { state.pick(friend.id) }, friend.pic, friend.frame)
                    Spacer(Modifier.height(18.dp))
                }
                Txt(friend?.name ?: s.seatEmpty, size = 14f, weight = W700, shadow = OnTable, align = TextAlign.Center)
            }
        } } }
        Hand(186f)
        Column(Modifier.align(Alignment.TopCenter).offset(y = 350.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Face(70f, state.face, pic = profile?.pic.orEmpty(), frame = profile?.frame ?: 0, level = profile?.let { s.num(it.level) })
            Txt(state.player, Modifier.testTag("who"), size = 17f, weight = W900, shadow = OnTable)
        }
    }
}

@Composable
fun LeftToRight(content: @Composable () -> Unit) = androidx.compose.runtime.CompositionLocalProvider(
    androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr, content = content,
)

@Composable
private fun MenuRest(state: AppState, s: Strings, tight: Boolean) {
    val live = state.live
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(if (tight) 10.dp else 12.dp)) {
        if (live != null) for (x in live.invites) InviteRow(state, s, x)
        val online = live?.online.orEmpty()
        if (online.isNotEmpty()) Column {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                Txt(s.whoOnline, size = 16f, weight = W800)
                Txt(s.tapToSeat, size = 14f, color = Ink.soft)
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 12.dp, bottom = 2.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (x in online) Column(
                    Modifier.width(76.dp).tap { state.pick(x.id) }.alpha(if (x.id in state.picks) .45f else 1f).testTag("friend-${x.id}"),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SmallFace(x)
                    Txt(x.name, size = 14f, weight = W600, align = TextAlign.Center)
                }
            }
        }
        val bar = RoundedCornerShape(26.dp)
        val row = Modifier.fillMaxWidth()
        if (state.fresh) Row(
            row.heightIn(min = 52.dp).tap { state.openMe("learn") }.background(Ink.deep, bar).padding(horizontal = 16.dp).testTag("learn"),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.book, 22.dp, Ink.champ)
            Txt(s.learnStart, Modifier.weight(1f), size = 15f, weight = W800)
            Icon(Icons.fwd, 22.dp, Ink.champ, flip = s.fa)
        } else if (live != null && live.missions.isNotEmpty() && !live.gift) Row(
            row.heightIn(min = 52.dp).tap { state.openMe("quest") }.background(Ink.deep, bar).padding(horizontal = 16.dp).testTag("missions"),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.flag, 22.dp, Ink.champ)
            Txt(s.missions(live.missions.count { it }, live.missions.size), Modifier.weight(1f), size = 15f, weight = W800)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                for (done in live.missions) Box(Modifier.size(12.dp).background(if (done) Ink.champ else Ink.night, CircleShape).border(1.5.dp, if (done) Color.Transparent else Color(0x66ECD8B4), CircleShape))
            }
            Icon(Icons.fwd, 22.dp, Ink.champ, flip = s.fa)
        }
        if (live?.gift == true) Row(
            row.heightIn(min = if (tight) 52.dp else 60.dp).tap(!state.busy) { state.takeGift() }.background(Ink.deep, bar).padding(horizontal = 14.dp).testTag("gift"),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Image(painterResource(Res.drawable.coin), null, Modifier.size(32.dp))
            Txt(s.giftToday(100), Modifier.weight(1f), size = 15f, weight = W800)
            Capsule(s.take, if (tight) 40 else 44)
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // میدان‌های سکه
            Box(row.heightIn(min = if (tight) 58.dp else 84.dp).tap { state.openArena() }.clip(RoundedCornerShape(30.dp)).background(Brush.horizontalGradient(listOf(Color(0xFFFFE3A8), Color(0xFFE9B95C)))).testTag("arena")) {
                Box(Modifier.matchParentSize()) { Image(painterResource(Res.drawable.tablea8), null, Modifier.align(Alignment.CenterEnd).wrapContentSize(Alignment.CenterEnd, unbounded = true).offset(x = 30.dp).requiredSize(150.dp)) }
                TwoLines(s.arenas, if (tight) null else s.arenasWhy, Color(0xFF14272C), Color(0xFF14272C), Modifier.align(Alignment.CenterStart).padding(start = 22.dp, end = 126.dp))
            }
            Box(row.heightIn(min = if (tight) 58.dp else 78.dp).tap(!state.busy) { state.openCreate() }.background(Ink.panel, RoundedCornerShape(30.dp)).testTag("friends"), contentAlignment = Alignment.CenterStart) {
                TwoLines(if (state.picks.isEmpty()) s.friends else s.openInvite, if (tight) null else s.friendsWhy, Ink.pearl, Ink.pearl, Modifier.padding(horizontal = 22.dp))
            }
            Flex(row, 10.dp) {
                val solo = if (state.token == null) s.play else if (state.hasSaved) s.soloGo else s.soloShort
                SmallCard(solo, Modifier.testTag("play"), {
                    Row {
                        for ((i, art) in listOf(Res.drawable.ava13, Res.drawable.ava14).withIndex()) Image(
                            painterResource(art), null,
                            Modifier.offset(x = (i * -8).dp).size(30.dp).drawBehind {
                                val d = 2.dp.toPx()
                                drawRoundRect(Ink.night, Offset(-d, -d), Size(size.width + 2 * d, size.height + 2 * d), CornerRadius(11.dp.toPx()))
                            }.clip(RoundedCornerShape(9.dp)),
                        )
                    }
                }, tuck = 8) { state.playComputer() }
                SmallCard(s.nearby, Modifier.testTag("near"), { Icon(Icons.two, 30.dp, Ink.pearl) }) { state.openNear() }
            }
        }
    }
}

@Composable
private fun TwoLines(title: String, sub: String?, ink: Color, soft: Color, modifier: Modifier) = Column(modifier) {
    Txt(title, size = 21f, weight = W900, line = 1.35f, color = ink)
    if (sub != null) Txt(sub, size = 14f, color = soft)
}

@Composable
private fun SmallCard(text: String, modifier: Modifier, icon: @Composable () -> Unit, tuck: Int = 0, go: () -> Unit) = Row(
    Modifier.heightIn(min = 66.dp).then(modifier).tap(onClick = go).background(Ink.panel, RoundedCornerShape(30.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
    horizontalArrangement = Arrangement.spacedBy((10 - tuck).dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically,
) {
    icon()
    Txt(text, Modifier.weight(1f, fill = false), size = 15f, weight = W800, line = 1.35f)
}

@Composable
fun Capsule(text: String, height: Int = 44, modifier: Modifier = Modifier) =
    Box(modifier.height(height.dp).background(Ink.champ, RoundedCornerShape(22.dp)).padding(horizontal = 18.dp), contentAlignment = Alignment.Center) { Txt(text, size = 15f, weight = W800, color = Ink.night) }

@Composable
fun SmallFace(x: Friend, around: Color = Ink.night) = Box {
    Face(56f, x.look, pic = x.pic, radius = 15f, ring = false)
    Dot(x.on > 0, Modifier.align(Alignment.BottomEnd).offset(3.dp, 3.dp), around)
}

@Composable
private fun InviteRow(state: AppState, s: Strings, x: Friend) = Row(
    Modifier.fillMaxWidth().background(Ink.pearl, RoundedCornerShape(28.dp)).padding(horizontal = 16.dp, vertical = 12.dp).testTag("invite-${x.id}"),
    horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
) {
    SmallFace(x, Ink.pearl)
    Column(Modifier.weight(1f)) {
        Txt(x.name, size = 17f, weight = W900, line = 1.35f, color = Ink.night)
        Txt(s.invitesYou, size = 14f, color = Color(0xFF46595F))
    }
    Box(Modifier.height(44.dp).tap(!state.busy) { state.acceptInvite(x) }.background(Ink.night, RoundedCornerShape(22.dp)).padding(horizontal = 18.dp), contentAlignment = Alignment.Center) { Txt(s.sitDown, size = 15f, weight = W800, color = Ink.champ) }
}
