package net.hoshmand.ramji

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import net.hoshmand.ramji.engine.Rules
import net.hoshmand.ramji.engine.SoloTable
import net.hoshmand.ramji.res.Res
import net.hoshmand.ramji.res.ava1
import net.hoshmand.ramji.res.ava13
import net.hoshmand.ramji.res.ava14
import net.hoshmand.ramji.res.chair1
import net.hoshmand.ramji.res.chair2
import net.hoshmand.ramji.res.chair3
import net.hoshmand.ramji.res.tall1
import org.jetbrains.compose.resources.painterResource

/* مدت‌ها؛ با زمان‌بندی engine.js هماهنگ است (۲۹۰۰ میلی‌ثانیه برای هر دست) */
private const val OPEN_AFTER = 600L
private const val PER_HAND = 2900L
private const val WINNER_AFTER = 1300L
private const val DEAL_STEP = 55

/* جای پنج دست، جای صندلی‌ها و جای دست‌های باز شده، همان اندازه‌های سایت */
private val TRAYS = listOf(102 to 306, 206 to 306, 310 to 306, 154 to 402, 258 to 402)
private val CHAIR = listOf(120 to 631, 236 to 0, 4 to 0)
private val SHOWN = listOf(206 to 548, 307 to 248, 105 to 248)

private data class Spot(val x: Float, val y: Float, val width: Float, val turn: Float, val z: Float)

/** آنچه پس از چیدن دیده می‌شود: کدام دست باز است (۰ تا ۴)، یا خلاصه دور. */
private fun revealStep(table: SoloTable, now: Long): Int {
    val kind = table.result?.kind ?: return 5
    if (kind != SoloTable.Kind.SHOW && kind != SoloTable.Kind.HAMMER) return 5
    val since = now - table.showAt - OPEN_AFTER
    return if (since < 0) 0 else (since / PER_HAND).toInt().coerceAtMost(5)
}

@Composable
fun TableScreen(state: AppState, game: Game, s: Strings) {
    var sheet by remember(game) { mutableStateOf(false) }
    var skipped by remember(game) { mutableStateOf(0) }
    LaunchedEffect(game) {
        while (true) {
            game.tick()
            delay(100)
        }
    }
    state.platform.keepAwake()
    state.platform.backHandler(true) { if (sheet) sheet = false else state.leave() }

    val table = game.table
    game.version // میز حالت Compose نیست؛ هر بخشی که آن را می‌خواند باید version را هم بخواند
    val deal = table.deal
    val names = listOf(s.you, s.computer(1), s.computer(2))
    val rest = table.phase == SoloTable.Phase.REST
    val revealed by remember(game) { derivedStateOf { game.version; revealStep(game.table, game.now) } }
    val step = if (!rest) -1 else if (skipped == table.round) 5 else revealed

    Box(Modifier.fillMaxSize()) {
        Image(painterResource(Res.drawable.tall1), null, Modifier.offset(3.dp, 114.dp).size(406.dp, 583.dp), contentScale = ContentScale.FillBounds)
        for (seat in 0..2) Seat(seat, game, s, names[seat])

        if (deal != null) {
            for (seat in 1..2) Opponent(seat, game)
            if (table.phase == SoloTable.Phase.BUILD && table.laid(0) == null) Trays(game, s)
            MyCards(game, step, s.fa)
            if (step in 0..4) Reveal(game, s, names, step)
        }

        // بالا: امتیازها و ساعت
        Pill(s.scores, Modifier.offset(164.dp, 18.dp).size(84.dp, 40.dp).testTag("scores"), fill = Ink.pearl, ink = Ink.night, size = 13) { sheet = true }
        if (table.phase == SoloTable.Phase.BUILD) Clock(game, s)
        HomeButton(Modifier.offset(6.dp, 662.dp).size(46.dp).testTag("home")) { state.leave() }

        if (table.phase == SoloTable.Phase.BUILD && table.laid(0) == null) BuildButtons(game, s)
        if (step in 0..4) Pill(s.skip, Modifier.offset(276.dp, 724.dp).size(126.dp, 62.dp).testTag("skip").zIndex(30f)) { skipped = table.round }
        if (rest && step >= 5) Summary(game, s, names)
        if (sheet) ScoreSheet(game, s, names) { sheet = false }
    }
}

/** آیکن خانه، کشیده‌شده تا در همه گوشی‌ها یکسان باشد. */
@Composable
private fun HomeButton(modifier: Modifier, onClick: () -> Unit) {
    Box(modifier.clip(RoundedCornerShape(23.dp)).background(Color(0xCC04161C)).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(22.dp)) {
            val w = size.width
            val h = size.height
            val path = Path().apply {
                moveTo(w * .08f, h * .46f); lineTo(w * .5f, h * .08f); lineTo(w * .92f, h * .46f)
                moveTo(w * .2f, h * .38f); lineTo(w * .2f, h * .92f); lineTo(w * .8f, h * .92f); lineTo(w * .8f, h * .38f)
            }
            drawPath(path, Ink.champ, style = Stroke(width = w * .09f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
private fun Clock(game: Game, s: Strings) {
    val left by remember(game) { derivedStateOf { game.version; ((game.table.buildEnd - game.now).coerceIn(0, SoloTable.BUILD) + 999) / 1000 } }
    val text = "${s.num((left / 60).toInt())}:${s.num((left % 60 / 10).toInt())}${s.num((left % 10).toInt())}"
    Box(Modifier.offset(166.dp, 70.dp).size(80.dp, 30.dp).clip(RoundedCornerShape(15.dp)).background(Color(0xE604161C)), contentAlignment = Alignment.Center) {
        Label(text, size = 17, color = if (left <= 30) Ink.coral else Ink.pearl, weight = FontWeight.Black)
    }
}

@Composable
private fun Seat(seat: Int, game: Game, s: Strings, name: String) {
    game.version
    val table = game.table
    val (x, y) = CHAIR[seat]
    val chair = listOf(Res.drawable.chair3, Res.drawable.chair1, Res.drawable.chair2)[seat]
    val avatar = listOf(Res.drawable.ava1, Res.drawable.ava13, Res.drawable.ava14)[seat]
    Image(painterResource(chair), null, Modifier.offset(x.dp, y.dp).size(172.dp))
    Image(painterResource(avatar), null, Modifier.offset((x + 60).dp, (y + 44).dp).size(52.dp).clip(RoundedCornerShape(12.dp)))
    val status = when (table.phase) {
        SoloTable.Phase.BUILD -> if (table.laid(seat) != null) s.readyNow else s.arranging
        else -> s.num(table.total[seat])
    }
    Column(
        Modifier.offset((x + 36).dp, (y + 112).dp).width(100.dp).zIndex(5f).clip(RoundedCornerShape(16.dp)).background(Color(0xE604161C)).padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Label(name, size = 12, weight = FontWeight.ExtraBold)
        Label(status, size = 11, color = if (table.phase == SoloTable.Phase.BUILD && table.laid(seat) != null) Ink.mint else Ink.champ)
    }
}

/** کارت‌های کامپیوتر، پشت به شما: باز در دست، یا چیده در دسته‌های سه‌تایی. */
@Composable
private fun Opponent(seat: Int, game: Game) {
    game.version
    val table = game.table
    if (table.phase != SoloTable.Phase.BUILD) return
    val centre = if (seat == 1) 307 else 105
    val laid = table.laid(seat)
    if (laid == null) {
        val n = table.deal!!.all[seat].size
        for (i in 0 until n) {
            val off = i - (n - 1) / 2f
            CardBack(34f, Modifier.offset((centre - 17 + off * 5.6f).dp, (196 + off * off * .06f).dp).graphicsLayer { rotationZ = off * 2.2f })
        }
    } else laid.hands.indices.forEach { h ->
        val x = centre - 15 + (h - (laid.hands.size - 1) / 2f) * 33
        for (i in 0..2) CardBack(28f, Modifier.offset((x + i * 1.5f).dp, (198 - i * 1.5f).dp))
    }
}

private fun trayX(i: Int, fa: Boolean): Int = if (fa) 412 - TRAYS[i].first else TRAYS[i].first

@Composable
private fun Trays(game: Game, s: Strings) {
    game.version
    for (i in 0..4) {
        val cards = game.trays[i]
        val bad = game.isBad(cards)
        val edge = when {
            bad -> Ink.coral
            cards.size == 3 -> Ink.gold
            game.current == i -> Ink.mint
            else -> Color(0x8CECD8B4)
        }
        Box(
            Modifier.offset((trayX(i, s.fa) - 49).dp, (TRAYS[i].second - 42).dp).size(98.dp, 84.dp).clip(RoundedCornerShape(16.dp))
                .background(if (bad) Color(0x40FF6A55) else Color(0x40000000)).border(if (game.current == i || cards.size == 3) 2.5.dp else 1.5.dp, edge, RoundedCornerShape(16.dp))
                .testTag("tray$i").clickable { game.choose(i) },
            contentAlignment = Alignment.Center,
        ) { if (cards.isEmpty()) Label(s.hand(i), size = 13, color = if (game.current == i) Ink.mint else Ink.champ, weight = FontWeight.ExtraBold) }
    }
    val spare = game.hand().size
    val hint = when {
        game.trays.any(game::isBad) -> s.badHint
        game.trays.all { it.size == 3 } && spare > 0 -> s.extraHint(spare)
        else -> s.tapHint
    }
    Box(Modifier.offset(24.dp, 446.dp).width(364.dp), contentAlignment = Alignment.Center) {
        Label(hint, Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xCC04161C)).padding(horizontal = 12.dp), size = 13, color = if (game.trays.any(game::isBad)) Ink.coral else Ink.champ)
    }
}

/** کارت‌های شما: در دست، در خانه‌های دست‌ها، یا آماده و منتظر. هر کارت از جای قبلی به جای نو می‌رود. */
@Composable
private fun MyCards(game: Game, step: Int, fa: Boolean) {
    game.version
    val table = game.table
    val deal = table.deal ?: return
    if (table.phase == SoloTable.Phase.REST && step >= 0) return
    val laid = table.laid(0)
    val trays = laid?.hands ?: game.trays
    val hand = game.hand()
    val spots = HashMap<Int, Spot>()
    trays.forEachIndexed { t, cards ->
        cards.forEachIndexed { i, card ->
            val x = trayX(t, fa) + (i - (cards.size - 1) / 2f) * 23
            spots[card] = Spot(x, TRAYS[t].second.toFloat(), 40f, (i - 1) * 4f, 10f + t * 3 + i)
        }
    }
    val twoRows = hand.size > 9
    val first = if (twoRows) (hand.size + 1) / 2 else hand.size
    hand.forEachIndexed { index, card ->
        val top = index < first && twoRows
        val row = if (index < first) hand.subList(0, first) else hand.subList(first, hand.size)
        val off = row.indexOf(card) - (row.size - 1) / 2f
        val y = (if (top) 510f else 594f) + off * off * .35f
        // پس از آماده شدن، کارت‌های اضافه کنار می‌روند
        spots[card] = if (laid != null) Spot(206 + off * 14, 500f, 40f, off * 5, 20f + index)
        else Spot(206 + off * 39.5f, y, 66f, off * 1.3f, 40f + index)
    }
    var dealt by remember(table.round) { mutableStateOf(false) }
    val dealing by remember(table.round) { derivedStateOf { game.now - table.roundAt < 1500 } }
    LaunchedEffect(table.round) { dealt = true }
    deal.all[0].forEachIndexed { order, card ->
        val spot = spots[card] ?: return@forEachIndexed
        key(table.round, card) {
            val to = if (dealt) spot else Spot(206f, 360f, 40f, 0f, spot.z)
            val spec = tween<Float>(260, delayMillis = if (dealing) order * DEAL_STEP else 0)
            val x by animateFloatAsState(to.x, spec)
            val y by animateFloatAsState(to.y, spec)
            val w by animateFloatAsState(to.width, spec)
            val turn by animateFloatAsState(to.turn, spec)
            CardFace(
                card, spot.width,
                Modifier.zIndex(spot.z).offset((x - spot.width / 2).dp, (y - spot.width * 40 / 58).dp)
                    .graphicsLayer {
                        rotationZ = turn
                        scaleX = w / spot.width
                        scaleY = w / spot.width
                        transformOrigin = TransformOrigin.Center
                    }
                    .testTag("card$card")
                    .clickable(remember { MutableInteractionSource() }, indication = null) {
                        if (trays.any { card in it }) game.untap(card) else game.tapCard(card)
                    },
            )
        }
    }
}

@Composable
private fun BuildButtons(game: Game, s: Strings) {
    game.version
    val table = game.table
    val good = game.goodHands().size
    val inTrays = game.trays.sumOf { it.size }
    if (inTrays > 0) Pill(s.again, Modifier.offset(314.dp, 664.dp).size(92.dp, 46.dp).testTag("clear").zIndex(60f), fill = Color(0xCC04161C), size = 11) { game.clear() }
    else Pill(if (game.bySuit) s.byRank else s.bySuit, Modifier.offset(314.dp, 664.dp).size(92.dp, 46.dp).zIndex(60f), fill = Color(0xCC04161C), size = 11) { game.toggleOrder() }
    if (table.lock < 0) {
        Pill(s.minus(Rules.minusPoints(table.negatives(0))), Modifier.offset(10.dp, 724.dp).size(126.dp, 62.dp).testTag("minus"), fill = Color(0x33FF6A55), ink = Color(0xFFFFB3A8), size = 15) { game.minus() }
    }
    val text = if (good >= 3) s.ready(good) else s.need((9 - inTrays).coerceAtLeast(1))
    Pill(text, Modifier.offset(276.dp, 724.dp).size(126.dp, 62.dp).testTag("ready"), fill = Ink.champ, ink = Ink.night, size = 14, enabled = game.canReady) { game.ready() }
}

@Composable
private fun Reveal(game: Game, s: Strings, names: List<String>, step: Int) {
    game.version
    val table = game.table
    val res = table.result ?: return
    val judged by remember(game, table.round, step) { derivedStateOf { game.now - table.showAt - OPEN_AFTER - step * PER_HAND >= WINNER_AFTER } }
    val winner = res.winners[step]
    for (seat in 0..2) {
        val hand = table.laid(seat)?.hands?.getOrNull(step) ?: continue
        val (cx, cy) = SHOWN[seat]
        key(table.round, step, seat) {
            var seen by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) { seen = true }
            val grow by animateFloatAsState(if (!seen) .3f else if (judged && seat == winner) 1.08f else 1f, tween(300))
            Box(Modifier.offset((cx - 62).dp, (cy - 48).dp).size(124.dp, 96.dp).zIndex(if (seat == winner) 25f else 20f).graphicsLayer { scaleX = grow; scaleY = grow }) {
                hand.forEachIndexed { i, card ->
                    CardFace(card, 62f, Modifier.offset((i * 31).dp, (if (i == 1) 0 else 4).dp).graphicsLayer { rotationZ = (i - 1) * 6f }, glow = judged && seat == winner, dim = judged && seat != winner)
                }
            }
        }
    }
    Column(Modifier.offset(76.dp, 352.dp).width(260.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xD904161C)).padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Label(s.hand(step), size = 24, color = Ink.champ, weight = FontWeight.Black)
        if (judged) Label(s.takes(names[winner], step + 1, winner == 0), size = 15)
    }
}

@Composable
private fun Summary(game: Game, s: Strings, names: List<String>) {
    game.version
    val table = game.table
    val res = table.result ?: return
    val headline = when (res.kind) {
        SoloTable.Kind.HAMMER -> s.hammer
        SoloTable.Kind.FOUR -> s.four
        SoloTable.Kind.MINUS -> s.minusBy(names[res.seat], -res.points[res.seat])
        SoloTable.Kind.SHOW -> s.round(table.log.size)
    }
    Box(Modifier.offset(22.dp, 170.dp).width(368.dp).zIndex(50f)) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(Color(0xF704161C)).border(1.dp, Color(0x55ECD8B4), RoundedCornerShape(30.dp)).padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (res.over) {
                val best = table.total.max()
                val top = (0..2).filter { table.total[it] == best }
                Label(if (top == listOf(0)) s.youWin else s.wins(top.joinToString(" · ") { names[it] }), size = 26, color = Ink.champ, weight = FontWeight.Black)
            }
            Label(headline, size = if (res.over) 15 else 19, color = Ink.champ, weight = FontWeight.ExtraBold)
            if (res.kind == SoloTable.Kind.FOUR) {
                val cards = Rules.fours(table.deal!!.all[res.seat])
                Label(names[res.seat], size = 15)
                cards.chunked(4).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { row.forEach { CardFace(it, 54f) } }
                }
            }
            val place = Rules.place(table.total)
            (0..2).sortedByDescending { table.total[it] }.forEach { seat ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(if (seat == 0) Ink.panel else Ink.deep).padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    val line = @Composable {
                        Label(s.num(place[seat] + 1), Modifier.width(26.dp), color = Ink.soft)
                        Label(names[seat], Modifier.width(150.dp), weight = FontWeight.ExtraBold)
                        val p = res.points[seat]
                        Label(if (p > 0) "+" + s.num(p) else s.num(p), Modifier.width(60.dp), color = if (p < 0) Ink.coral else Ink.mint)
                        Label(s.num(table.total[seat]), Modifier.width(70.dp), size = 22, color = Ink.champ, weight = FontWeight.Black)
                    }
                    line()
                }
            }
            Pill(if (res.over) s.fresh else s.next, Modifier.fillMaxWidth().height(56.dp).testTag("next"), fill = Ink.champ, ink = Ink.night, size = 18) { game.next() }
        }
    }
}

@Composable
private fun ScoreSheet(game: Game, s: Strings, names: List<String>, close: () -> Unit) {
    game.version
    val table = game.table
    Box(Modifier.fillMaxSize().zIndex(80f).background(Color(0xF204161C)).clickable { }.padding(18.dp)) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Label(s.scores + " · " + s.goal + " " + s.num(table.goal), Modifier.fillMaxWidth(), size = 20, weight = FontWeight.Black)
            val row = @Composable { head: String, cells: List<String>, strong: Boolean ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (strong) Ink.panel else Ink.deep).padding(horizontal = 8.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Label(head, Modifier.width(82.dp), size = 13, color = Ink.soft)
                    cells.forEach { Label(it, Modifier.width(92.dp), size = if (strong) 17 else 14, weight = if (strong) FontWeight.Black else FontWeight.Medium) }
                }
            }
            row("", names, false)
            Column(Modifier.fillMaxWidth().height(560.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                table.log.forEachIndexed { i, r -> row(s.round(i + 1), r.points.map(s::num), false) }
            }
            row(s.total, table.total.map(s::num), true)
        }
        Pill(s.close, Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(56.dp), fill = Ink.champ, ink = Ink.night) { close() }
    }
}
