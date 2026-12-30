package net.hoshmand.ramji

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/* وصل شدن بی‌انترنت: #pair و نوار #net در سایت. روی همه صفحه‌ها می‌آید. */

private val Teal = Color(0xFF0D4453)
private val Soft = Color(0xFFD5E4E5)

@Composable
internal fun BoxScope.NearLayer(state: AppState, near: Near, s: Strings) {
    val page = near.page
    if (page == null) {
        if (near.playing && near.off.isNotEmpty()) Lost(near, s)
        return
    }
    state.platform.backHandler(true, near::stop)
    if (near.playing) state.platform.keepAwake()
    BoxWithConstraints(Modifier.fillMaxSize().background(Ink.night).pointerInput(Unit) { detectTapGestures {} }.testTag("pair"), contentAlignment = Alignment.TopCenter) {
        val tall = maxHeight
        // وقتی جا هست در میانه می‌ایستد (margin:auto)
        key(page) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).heightIn(min = tall).padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
            ) { Column(Modifier.widthIn(max = 440.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) { Inside(state, near, page, s) } }
        }
        Box(Modifier.align(Alignment.TopEnd).padding(end = 16.dp, top = 14.dp).size(44.dp).tap(onClick = near::stop).background(Teal, CircleShape).testTag("pairx"), contentAlignment = Alignment.Center) {
            Icon(Icons.x, 20.dp, Color.White)
        }
    }
}

@Composable
private fun Heading(text: String) = Box(Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(end = 56.dp)) { Txt(text, Modifier.testTag("pairTitle"), size = 23f, weight = W900, line = 1.45f) }

@Composable
private fun Words(text: String, size: Float = 16f, bad: Boolean = false, tag: String = "pairText") = Txt(text, Modifier.fillMaxWidth().testTag(tag), size = size, line = 1.8f, color = if (bad) Color(0xFFFFB3A7) else Soft)

@Composable
private fun Go(text: String, tag: String, gold: Boolean, go: () -> Unit) = Box(
    Modifier.fillMaxWidth().heightIn(min = 58.dp).tap(onClick = go).background(if (gold) Ink.champ else Teal, RoundedCornerShape(29.dp)).padding(horizontal = 6.dp, vertical = 1.dp).testTag(tag), contentAlignment = Alignment.Center,
) { Txt(text, size = 18f, weight = W800, color = if (gold) Ink.night else Ink.pearl, align = TextAlign.Center) }

@Composable
private fun ColumnScope.Inside(state: AppState, near: Near, page: NearPage, s: Strings) = when (page) {
    NearPage.Home -> {
        val friends = remember { near.unfinished() }
        Heading(s.nearby)
        Column(Modifier.fillMaxWidth().background(Color(0xFF0A3340), RoundedCornerShape(26.dp)).padding(start = 12.dp, end = 18.dp, top = 16.dp, bottom = 10.dp)) {
            s.nrSteps.forEachIndexed { i, step ->
                Row(Modifier.padding(bottom = 6.dp)) {
                    Txt("${s.num(i + 1)}.", Modifier.widthIn(min = 26.dp).padding(end = 6.dp), line = 1.8f, align = TextAlign.End)
                    Txt(step, Modifier.weight(1f), line = 1.8f)
                }
            }
        }
        if (friends != null) Go(if (friends.isEmpty()) s.nrGo0 else s.nrGo(friends.joinToString(s.and)), "nrGo", true) { near.host(more = true) }
        Go(s.nrHost, "nrHost", friends == null) { near.host(more = false) }
        Go(s.nrGuest, "nrGuest", false) { near.join() }
        Words(s.nrNo, 14f)
    }
    is NearPage.Code -> {
        Heading(page.title(s))
        Box(Modifier.align(Alignment.CenterHorizontally).widthIn(max = 370.dp).fillMaxWidth().background(Color.White, RoundedCornerShape(26.dp)).padding(12.dp).testTag("qr")) {
            Canvas(Modifier.fillMaxWidth().aspectRatio(1f)) {
                val n = page.squares.size + 8
                // خانه‌ها روی پیکسل درست می‌نشیند تا میان آن‌ها خط روشن نیفتد
                fun at(k: Int) = (size.width * k / n).roundToInt().toFloat()
                page.squares.forEachIndexed { i, row -> row.forEachIndexed { j, dark ->
                    if (dark) drawRect(Color.Black, Offset(at(j + 4), at(i + 4)), Size(at(j + 5) - at(j + 4), at(i + 5) - at(i + 4)))
                } }
            }
        }
        Words(page.text(s))
        page.scan?.let { Go(s.nrScan, "nrScan", true, it) }
        Unit
    }
    is NearPage.Scan -> {
        Heading(page.title(s))
        Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(26.dp)).background(Color(0xFF02090C)).testTag("camera")) {
            state.platform.near?.Camera(near.lens, Modifier.fillMaxSize(), near.eye)
        }
        if (near.lenses.size > 1) Lenses(near, s)
        Words(if (page.wrong) s.nrWrong else s.nrAim, bad = page.wrong)
    }
    is NearPage.Say -> {
        Heading(page.title(s))
        page.text?.let { Words(it(s)) }
        if (page.again) Go(s.nrAgain, "nrAgain", true, near::again)
        Unit
    }
}

/** گوشی‌های چند دوربینه: هر دوربین یک دکمه (.lens). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Lenses(near: Near, s: Strings) = FlowRow(
    Modifier.fillMaxWidth().alpha(if (near.changing) .5f else 1f), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp),
) {
    for ((i, l) in near.lenses.withIndex()) {
        val same = near.lenses.filter { it.kind == l.kind }
        val name = when (l.kind) { LensKind.BACK -> s.nrBack; LensKind.ULTRA -> s.nrUltra; LensKind.TELE -> s.nrTele; LensKind.FRONT -> s.nrFront }
        val on = l.id == near.lens
        Box(
            Modifier.heightIn(min = 46.dp).widthIn(min = 76.dp).tap { near.pick(l) }.background(if (on) Ink.champ else Teal, RoundedCornerShape(23.dp)).padding(horizontal = 16.dp).testTag("lens$i").semantics { selected = on },
            contentAlignment = Alignment.Center,
        ) { Txt(name + if (same.size > 1) " " + s.num(same.indexOf(l) + 1) else "", size = 15f, weight = W800, color = if (on) Ink.night else Ink.pearl) }
    }
}

/** چه کسی قطع است، و دکمه وصل دوباره (#net). */
@Composable
private fun BoxScope.Lost(near: Near, s: Strings) {
    val names = near.off.joinToString(s.and)
    Row(
        Modifier.align(Alignment.TopCenter).offset(y = 6.dp).background(Ink.coral, RoundedCornerShape(16.dp)).padding(horizontal = 16.dp, vertical = 4.dp).testTag("net"),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Txt(if (near.hosting) s.nrOff(names) else s.nrOffH(names), Modifier.weight(1f, fill = false), size = 14f, weight = W600, color = Color(0xFF2A0803))
        Box(Modifier.heightIn(min = 36.dp).tap(onClick = near::fix).background(Color(0xFF2A0803), RoundedCornerShape(14.dp)).padding(horizontal = 14.dp).testTag("netpc"), contentAlignment = Alignment.Center) {
            Txt(s.nrRe, size = 14f, weight = W600, color = Color.White)
        }
    }
}
