package net.hoshmand.ramji

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import net.hoshmand.ramji.engine.Rules
import net.hoshmand.ramji.res.Res
import net.hoshmand.ramji.res.coin
import org.jetbrains.compose.resources.painterResource

/** گفتگوی اپ با صفحه وب؛ هر سکو پر می‌کند. */
class WebBack {
    /** دکمه برگشت گوشی: صفحه خودش یک قدم عقب رفت؟ */
    var ask: (((Boolean) -> Unit) -> Unit)? = null
    /** یک عبارت جاوااسکریپت؛ پاسخ، درست بودن آن است. */
    var run: ((String, (Boolean) -> Unit) -> Unit)? = null
}

/** آنچه هر سکو برای نشان دادن صفحه سایت داخل اپ می‌سازد. */
class WebPage(
    val url: String,
    /** متن کوکی نشست، برای همان دامنه. */
    val cookie: String,
    val back: WebBack,
    /** پشت صفحه نیتیو آماده و ذخیره می‌شود ولی دیده نمی‌شود. */
    val hidden: Boolean,
    /** فرمان صفحه: acct، signin، signout، play یا drive. */
    val command: (String) -> Unit,
    val failed: () -> Unit,
)

/**
 * «من» نیتیو است؛ چیزهایی که رویش زده می‌شود صفحه‌های سایت است.
 * همین که «من» باز شد، صفحه وب پشت آن آماده می‌شود و سایت خودش را در گوشی نگه می‌دارد (sw.js):
 * پس از آن بی انترنت هم آخرین حال ذخیره‌شده باز می‌شود و با وصل شدن تازه می‌گردد.
 */
@Composable
fun MePage(state: AppState, s: Strings, page: String) {
    val back = remember { WebBack() }
    val token = state.token
    val home = page == "acct"
    // صفحه وب نتوانست باز شود (نخستین بار و بی انترنت)
    var broken by remember { mutableStateOf(false) }
    var failed by remember(page) { mutableStateOf(false) }
    var shown by remember(page) { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    state.platform.backHandler(true) {
        val ask = back.ask
        if (home) state.openMenu() else if (ask == null || !shown) state.closePage() else ask { moved -> if (!moved) state.closePage() }
    }
    LaunchedEffect(Unit) { state.refreshLinks() }
    LaunchedEffect(page, attempt) {
        if (home) return@LaunchedEffect
        if (broken) { broken = false; attempt++; return@LaunchedEffect }
        val script = "!!(window.ramjiOpen&&window.ramjiOpen('$page','${if (s.fa) "fa" else "en"}',${state.sounds.off}))"
        repeat(60) {
            back.run?.invoke(script) { if (it) shown = true }
            delay(250)
            if (shown) return@LaunchedEffect
            if (broken) { failed = true; return@LaunchedEffect }
        }
        failed = true
    }
    Box(Modifier.fillMaxSize().background(Ink.night)) {
        key(attempt, token) {
            state.platform.web(
                WebPage(
                    url = remember { state.meAddress() },
                    // مهمان نشست ندارد؛ کوکی کهنه پاک می‌شود
                    cookie = "${state.platform.cookie}=${token.orEmpty()}; Path=/; Secure; HttpOnly; SameSite=Lax" + if (token == null) "; Max-Age=0" else "",
                    back = back,
                    hidden = home || !shown,
                    command = state::command,
                    failed = { broken = true },
                ),
                Modifier.fillMaxSize(),
            )
        }
        if (home) MeScreen(state, s)
        else if (!shown) Box(Modifier.fillMaxSize().background(Ink.night)) {
            if (failed) Column(
                Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
            ) {
                Txt(s.error("net"), size = 17f, align = TextAlign.Center)
                BigButton(s.retry, Modifier.testTag("retry"), fill = Ink.champ, ink = Ink.night) { failed = false; broken = false; attempt++ }
            }
            BackButton(s.fa) { state.closePage() }
        }
        state.note?.let { Notice(it) }
    }
}

private val Hairline = Color(0x1FECD8B4)
private val Round = RoundedCornerShape(28.dp)

/** صفحه «من» (#acct در index.html)، برای حساب و برای مهمان. */
@Composable
private fun MeScreen(state: AppState, s: Strings) = Box(Modifier.fillMaxSize().background(Ink.night), contentAlignment = Alignment.TopCenter) {
    val user = state.live?.takeIf { state.token != null }
    val profile = state.profile?.takeIf { state.token != null }
    val signed = state.token != null
    var naming by remember { mutableStateOf(false) }
    Box(Modifier.widthIn(max = 460.dp).fillMaxSize().imePadding()) {
        Page(bottom = 108) {
            Box {
                Hero(240f, 1f, profile?.table ?: 1, -235f, -350f, 860f) {}
                Box(Modifier.fillMaxWidth().height(240.dp).background(Brush.verticalGradient(listOf(Color(0x5504161C), Color(0xB004161C)))))
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.fillMaxWidth().padding(top = 34.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Face(94f, state.face, Modifier.testTag("myFace"), pic = profile?.pic.orEmpty(), frame = if (signed) (profile?.frame ?: 1).coerceAtLeast(1) else 0)
                        Row(
                            Modifier.padding(top = 22.dp).heightIn(min = 44.dp).tap { naming = !naming }.testTag("rename"),
                            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Txt(state.player, Modifier.weight(1f, fill = false), size = 27f, weight = W900, line = 1.3f, align = TextAlign.Center, shadow = Shadow(Color(0xCC000000), Offset(0f, 2f), 8f))
                            if (user != null) Txt(s.title(user.title), Modifier.background(Color(0xB304161C), RoundedCornerShape(12.dp)).padding(horizontal = 14.dp, vertical = 2.dp), size = 14f, weight = W800, line = 24 / 14f, color = Ink.champ)
                            Icon(Icons.pen, 20.dp, Ink.champ)
                        }
                    }
                    if (naming) NameForm(state, s) { naming = false }
                    if (!signed) BigButton(s.signIn, Modifier.testTag("signIn"), Color.White, Ink.night, enabled = !state.signingIn, icon = { GoogleMark(26.dp) }) { state.signIn() }
                    if (user != null) Account(state, user, s)
                    Pictures(state, user, s)
                    Settings(state, user, s)
                    Links(state, user, s)
                    if (user != null && "google" !in user.nets) BigButton(s.connectGoogle, Modifier.testTag("connect"), Color.White, Ink.night, icon = { GoogleMark(26.dp) }) { state.signIn() }
                    Foot(state, s, signed)
                }
            }
        }
        Nav(state, s, "acct", Modifier.align(Alignment.BottomCenter))
    }
}

/** تغییر نام (#aform). */
@Composable
private fun NameForm(state: AppState, s: Strings, done: () -> Unit) {
    var text by remember { mutableStateOf(state.player) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    val save = { state.rename(text, done) }
    Row(
        Modifier.fillMaxWidth().background(Ink.deep, Round).padding(start = 18.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicTextField(
            text, { text = it.replace("\n", "").take(14) },
            Modifier.weight(1f).heightIn(min = 48.dp).focusRequester(focus).testTag("newName"), singleLine = true,
            textStyle = TextStyle(color = Ink.pearl, fontSize = 16.sp, fontFamily = vazir(), textDirection = LocalReading.current, textAlign = TextAlign.Start),
            cursorBrush = SolidColor(Ink.mint), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { save() }),
            decorationBox = { inner -> Box(contentAlignment = Alignment.CenterStart) { if (text.isEmpty()) Txt(s.yourName, color = Color(0xFF757575)); inner() } },
        )
        Tab(s.save, Modifier.testTag("saveName"), gold = true, onClick = save)
    }
}

/** شناسه، لیول و سکه: تنها با حساب. */
@Composable
private fun ColumnScope.Account(state: AppState, user: Live, s: Strings) {
    val clip = @Suppress("DEPRECATION") androidx.compose.ui.platform.LocalClipboardManager.current
    if (user.pid.isNotEmpty()) Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).tap { clip.setText(androidx.compose.ui.text.AnnotatedString(user.pid)); state.say(s.idCopied) }
            .background(Color.White, RoundedCornerShape(29.dp)).padding(horizontal = 20.dp).testTag("myId"),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
    ) {
        Txt(s.myId, size = 14f, color = Color(0xFF46595F))
        Txt(user.pid.take(4) + " " + user.pid.drop(4), size = 21f, weight = W900, color = Ink.night, direction = TextDirection.Ltr)
        Icon(Icons.copy, 22.dp, Ink.night)
    }
    val level = Rules.level(user.points)
    Row(
        Modifier.fillMaxWidth().tap { state.openMe("level") }.background(Ink.panel, Round).padding(horizontal = 18.dp, vertical = 12.dp).testTag("level"),
        horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(72.dp, 58.dp), contentAlignment = Alignment.Center) { remoteArt("/i/hand$level.webp")?.let { Image(it, null, Modifier.requiredSize(88.dp, 66.dp)) } }
        Column(Modifier.weight(1f).padding(bottom = 7.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Txt("${s.levelNo(level)}${if (s.fa) "، " else ", "}${s.levelName(level)}", Modifier.alignByBaseline(), size = 17f, weight = W900, line = 21 / 17f)
                Txt(s.points(user.points), Modifier.alignByBaseline(), size = 14f, color = Ink.champ, line = 1.5f)
            }
            Box(Modifier.fillMaxWidth().height(10.dp).background(Ink.night, CircleShape)) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(progress(user.points).coerceAtLeast(.02f)).widthIn(min = 10.dp).background(Ink.champ, CircleShape))
            }
        }
    }
    Flex(Modifier.fillMaxWidth().background(Ink.deep, Round)) {
        Half("coins", go = { state.openMe("gifts") }) {
            Box(Modifier.size(30.dp, 34.dp), contentAlignment = Alignment.Center) { Image(painterResource(Res.drawable.coin), null, Modifier.requiredSize(34.dp)) }
            Txt(s.coins(user.coins), Modifier.weight(1f), weight = W700)
        }
        Half("quest", second = true, go = { state.openMe("quest") }) {
            Icon(Icons.flag, 24.dp, Ink.champ)
            Txt(s.missionsTab, Modifier.weight(1f), weight = W700)
        }
    }
}

/** نیمی از کادر دوتایی (.duo). */
@Composable
private fun Half(tag: String, second: Boolean = false, go: () -> Unit, content: @Composable RowScope.() -> Unit) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Row(
        Modifier.heightIn(min = 56.dp).tap(onClick = go).then(
            if (second) Modifier.drawBehind { val x = if (rtl) size.width - .5.dp.toPx() else .5.dp.toPx(); drawLine(Hairline, Offset(x, 0f), Offset(x, size.height), 1.dp.toPx()) } else Modifier,
        ).padding(horizontal = 18.dp).testTag(tag),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically, content = content,
    )
}

/** تغییر چهره و جایزه‌ها؛ چهره‌ها زیر آن باز می‌شود. */
@Composable
private fun Pictures(state: AppState, user: Live?, s: Strings) {
    var open by remember { mutableStateOf(false) }
    val turn by animateFloatAsState(if (open) 180f else 0f)
    val pic = state.profile?.takeIf { state.token != null }?.pic.orEmpty()
    Column(Modifier.fillMaxWidth().background(Ink.deep, Round)) {
        Flex(Modifier.fillMaxWidth()) {
            Half("faces", go = { open = !open }) {
                Face(34f, state.face, pic = pic, radius = 9f, ring = false)
                Txt(s.changeFace, Modifier.weight(1f), weight = W700)
                Icon(Icons.down, 24.dp, Ink.champ, Modifier.rotate(turn))
            }
            if (user != null) Half("gifts", second = true, go = { state.openMe("gifts") }) {
                Icon(Icons.gift, 24.dp, Ink.champ)
                Txt(s.rewards, Modifier.weight(1f), weight = W700)
            }
        }
        if (open) Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                for (r in 0..1) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (n in r * 6 until r * 6 + 6) {
                        val on = pic.isEmpty() && n == state.face
                        Image(
                            painterResource(portraitOf(0, n)), null,
                            Modifier.weight(1f).aspectRatio(1f).tap { state.choose(n) { open = false } }.drawBehind {
                                if (on) for ((spread, color) in listOf(6f to Ink.champ, 3f to Ink.night)) {
                                    val d = spread.dp.toPx()
                                    drawRoundRect(color, Offset(-d, -d), Size(size.width + 2 * d, size.height + 2 * d), CornerRadius((12 + spread).dp.toPx()))
                                }
                            }.clip(RoundedCornerShape(12.dp)).testTag("look$n"),
                        )
                    }
                }
            }
            val photo = state.platform.photo
            val revert = user != null && user.linked && (user.ownPhoto || pic.isEmpty())
            if (user != null && (photo != null || revert)) Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (photo != null) Tab(s.changePhoto, Modifier.testTag("photo")) { state.newPhoto() }
                if (revert) Tab(s.accountPhoto, Modifier.testTag("accountPhoto")) { state.launch { state.act("unphoto") } }
            }
        }
    }
}

/** زبان، صدا، نشان دادن چوکی‌ها و وصل بودن گوگل. */
@Composable
private fun Settings(state: AppState, user: Live?, s: Strings) = Column(Modifier.fillMaxWidth().background(Ink.deep, Round).padding(horizontal = 18.dp, vertical = 4.dp)) {
    val google = user != null && "google" in user.nets
    Setting({ Icon(Icons.globe, 22.dp, Ink.champ) }, s.language, false) {
        Choice(listOf("en", "fa"), if (state.fa) 1 else 0, { if (it == "fa") "فارسی" else "English" }, { "lang-$it" }) { state.language(it == "fa") }
    }
    Setting({ Icon(Icons.sound, 22.dp, Ink.champ) }, s.sound, false) {
        Switch2(!state.sounds.off, "sound") { state.sounds.toggle(); state.say(if (state.sounds.off) s.soundOff else s.soundOn); state.sounds.play("flip", 60) }
    }
    Setting({ Icon(Icons.cards, 22.dp, Ink.champ) }, s.cardSize, user == null) {
        Choice(listOf(false, true), if (state.bigCards) 1 else 0, { if (it) s.cardLarge else s.cardSmall }, { if (it) "cards-large" else "cards-small" }, state::cardSize)
    }
    if (user != null) Setting({ Icon(Icons.chair, 22.dp, Ink.champ) }, s.showChairs, !google) { Switch2(user.showChairs, "chairs") { state.showChairs(!user.showChairs) } }
    if (google) Setting({ GoogleMark(22.dp) }, s.googleAccount, true) { Txt(s.connected, size = 14f, weight = W700, color = Ink.mint) }
}

/** دو دکمه کنار هم که یکی روشن است (.seg). */
@Composable
private fun <T> Choice(all: List<T>, now: Int, text: (T) -> String, tag: (T) -> String, pick: (T) -> Unit) = LeftToRight {
    Row(Modifier.background(Ink.night, RoundedCornerShape(26.dp)).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        all.forEachIndexed { i, x ->
            Box(Modifier.height(36.dp).tap { pick(x) }.background(if (i == now) Ink.champ else Color.Transparent, RoundedCornerShape(22.dp)).padding(horizontal = 14.dp).testTag(tag(x)), contentAlignment = Alignment.Center) {
                Txt(text(x), size = 15f, weight = W800, color = if (i == now) Ink.night else Ink.soft)
            }
        }
    }
}

@Composable
private fun Setting(icon: @Composable () -> Unit, text: String, last: Boolean, end: @Composable () -> Unit) = Row(
    Modifier.fillMaxWidth().under(last).heightIn(min = 54.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
) {
    icon()
    Txt(text, Modifier.weight(1f), weight = W600)
    end()
}

/** خط باریک زیر هر سطر، جز آخری. */
private fun Modifier.under(last: Boolean) = if (last) this else drawBehind { drawLine(Hairline, Offset(0f, size.height - .5.dp.toPx()), Offset(size.width, size.height - .5.dp.toPx()), 1.dp.toPx()) }

/** کلید (.sw). */
@Composable
private fun Switch2(on: Boolean, tag: String, go: () -> Unit) = Box(Modifier.size(58.dp, 44.dp).tap(onClick = go).testTag(tag), contentAlignment = Alignment.Center) {
    Box(Modifier.size(58.dp, 30.dp).background(if (on) Color(0xFF0F7F6A) else Color(0xFF3A5359), RoundedCornerShape(15.dp)).padding(3.dp)) {
        Box(Modifier.align(if (on) Alignment.CenterEnd else Alignment.CenterStart).size(24.dp).background(Color.White, CircleShape))
    }
}

/** فهرست صفحه‌ها (.lnks). نوشته‌ها و سطرها از سرور است (me.json)، پس با افزودن صفحه‌ای نو اپ تازه لازم نیست. */
@Composable
private fun Links(state: AppState, user: Live?, s: Strings) {
    val links = state.links.filter {
        when (it.who) {
            "" -> true
            "user" -> user != null
            "owner" -> user?.owner == true
            "drive" -> user?.drive != null
            else -> false
        }
    }
    Column(Modifier.fillMaxWidth().background(Ink.deep, Round).padding(horizontal = 18.dp, vertical = 4.dp)) {
        links.forEachIndexed { i, x ->
            Row(
                Modifier.fillMaxWidth().under(i == links.lastIndex).heightIn(min = 54.dp).tap { state.openMe(x.page) }.testTag("open-${x.page}"),
                horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(x.icon, 22.dp, Ink.champ)
                Txt(if (s.fa) x.fa else x.en, Modifier.weight(1f), weight = W600)
                val badge = when (x.badge) {
                    "blocked" -> user?.blocked?.size?.takeIf { it > 0 }?.let(s::num)
                    "reports" -> user?.reports?.takeIf { it > 0 }?.let(s::num)
                    "drive" -> user?.drive
                    else -> null
                }
                if (!badge.isNullOrEmpty()) Txt(badge, weight = W900, color = Ink.champ)
                Icon(Icons.fwd, 22.dp, Ink.champ, flip = s.fa)
            }
        }
    }
}

/** خروج، نسخه، حریم خصوصی و حذف حساب (.ft2). */
@Composable
private fun Foot(state: AppState, s: Strings, signed: Boolean) {
    var sure by remember { mutableStateOf(false) }
    LaunchedEffect(sure) { if (sure) { delay(5000); sure = false } }
    @Composable
    fun line(content: @Composable RowScope.() -> Unit) = Row(
        // margin-top: -6px
        Modifier.fillMaxWidth().layout { m, c -> val p = m.measure(c.copy(maxHeight = androidx.compose.ui.unit.Constraints.Infinity)); val up = 6.dp.roundToPx(); layout(p.width, p.height - up) { p.place(0, -up) } }.padding(horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, content = content,
    )
    line {
        Box(Modifier.heightIn(min = 44.dp).tap { state.leaveAccount(false) }.testTag("signOut"), contentAlignment = Alignment.Center) { Txt(if (signed) s.signOut else s.leaveGuest, size = 15f, weight = W700, color = Color(0xFFFF9C8D)) }
        if (state.platform.version.isNotEmpty()) Txt(s.version(state.platform.version), size = 14f, color = Ink.soft)
    }
    line {
        Txt(s.privacy, Modifier.tap { state.platform.browse("https://ramji.hoshmand.net/privacy") }.padding(horizontal = 4.dp, vertical = 12.dp), size = 14f, color = Ink.soft, underline = true)
        if (signed) Box(Modifier.heightIn(min = 44.dp).tap { if (sure) { sure = false; state.leaveAccount(true) } else sure = true }.testTag("delete"), contentAlignment = Alignment.Center) { Txt(if (sure) s.deleteSure else s.deleteMe, size = 14f, color = Ink.soft) }
        else Spacer(Modifier)
    }
}
