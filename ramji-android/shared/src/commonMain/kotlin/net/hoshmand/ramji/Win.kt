package net.hoshmand.ramji

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import net.hoshmand.ramji.engine.Rules
import net.hoshmand.ramji.res.Res
import net.hoshmand.ramji.res.coin
import net.hoshmand.ramji.res.tablea8
import org.jetbrains.compose.resources.painterResource

/* صفحه پایان بازی: winPage و winBet سایت. */

@Composable
fun WinPage(state: AppState, game: Play, s: Strings) {
    val board = game.board
    val w = board.words
    val view = game.view
    val total = board.total
    val place = Rules.place(total)
    val order = (0..2).sortedByDescending { total[it] }
    val top = order.filter { total[it] == total.max() }.sorted()
    val prizes = view.result?.prizes.orEmpty()
    val own = prizes.getOrNull(0)
    val signed = state.token != null
    val person = { p: Int -> view.seats[p] ?: Person() }
    // خودم با نام خودم دیده می‌شوم، نه «شما»
    val name = { p: Int -> if (p == 0 && !view.watching) person(0).name.ifEmpty { s.you } else nameAt(view, p, s.fa) }
    LaunchedEffect(game) { if (view.solo) state.soloWon(place[0]) }

    BoxWithConstraints(Modifier.fillMaxSize().background(Ink.night), contentAlignment = Alignment.TopCenter) {
        val tall = maxHeight
        Column(
            Modifier.widthIn(max = 460.dp).fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = tall).padding(bottom = 24.dp).testTag("win"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val coins = view.bet > 0
            val table = if (!view.solo) view.table else state.profile?.table ?: 1
            val heading = when {
                coins && own != null -> w.placed(own.place)
                top.size == 1 && top[0] == 0 && !view.watching -> w.youWin
                else -> w.wins(top.joinToString(w.and) { name(it) }, top.size > 1)
            }
            Hero(if (coins) 330f else 412f, 1f, table, if (coins) -15f else -125f, if (coins) -50f else 4f, if (coins) 420f else 640f, veil = true, art = if (coins && view.arena > 0) remoteArt("/i/tablea${view.arena}.webp") ?: painterResource(Res.drawable.tablea8) else null) {
                Txt(heading, Modifier.align(Alignment.TopCenter).offset(y = 18.dp).fillMaxWidth().testTag("winner"), size = 34f, weight = W900, line = 1.25f, align = TextAlign.Center, shadow = OnTable)
                if (!coins) Row(Modifier.offset(12.dp, 84.dp).fillMaxWidth().padding(end = 24.dp), verticalAlignment = Alignment.Top) {
                    for ((i, p) in listOf(order[1], order[0], order[2]).withIndex()) {
                        val big = i == 1
                        val size = if (big) 86f else 56f
                        Column(Modifier.weight(1f).padding(top = if (big) 24.dp else 52.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Box(Modifier.padding(top = 8.dp, bottom = if (big) 34.dp else 26.dp)) {
                                Portrait(person(p), size)
                                Box(
                                    Modifier.align(Alignment.BottomCenter).offset(y = (size * .34f + 2.5f).dp).requiredSize(33.dp).background(Ink.night, RoundedCornerShape(11.dp)).padding(2.5.dp).background(Ink.champ, RoundedCornerShape(9.dp)),
                                    contentAlignment = Alignment.Center,
                                ) { Txt(w.n(place[p] + 1), size = 16f, weight = W900, color = Ink.night, line = 1.2f) }
                            }
                            Txt(name(p), size = if (big) 20f else 16f, weight = W900, align = TextAlign.Center, shadow = OnTable)
                            Txt(w.score(total[p]), Modifier.testTag("final$p"), size = 14f, align = TextAlign.Center, shadow = OnTable)
                            if (!view.solo && !view.near) {
                                val x = prizes.getOrNull(p)
                                Txt(if (x != null && x.account && x.points > 0) w.plus(x.points) else w.noPoints, size = 15f, weight = W900, color = GoldText, align = TextAlign.Center, shadow = OnTable)
                            }
                        }
                    }
                }
            }
            Column(Modifier.padding(horizontal = 16.dp).weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (coins) Coins(view, prizes, order.sortedByDescending { prizes.getOrNull(it)?.coins ?: -1 }, total, name, w, s)
                when {
                    view.solo -> if (signed) Card { Pair(w.computerPoints, "+${w.n(listOf(5, 2, 0)[place[0]])}") }
                    view.near -> Card { Txt(s.nrWin, color = Ink.night) }
                    view.watching -> {}
                    !signed -> Card { Txt(w.winGuest, color = Ink.night) }
                    prizes.none { it != null } -> Card { Txt(w.winAlone, color = Ink.night) }
                    own != null && !own.onlyBots && own.after >= 0 -> Card { Earned(state, own, w, s) }
                }
                Spacer(Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BigButton(board.go, Modifier.weight(1.6f).testTag("again"), Color.White, Ink.night, board.goOn) { board.press() }
                    BigButton(w.menu, Modifier.weight(1f).testTag("winMenu")) { if (game is Online) game.leave() else state.leave() }
                }
                val alarm = board.alarm
                val clock by remember(alarm, s) { derivedStateOf { if (alarm == null) "" else clockText(alarm.end - game.now, alarm.all, s) } }
                Txt(clock, Modifier.fillMaxWidth().heightIn(min = 20.dp), size = 14f, color = Ink.soft, align = TextAlign.Center, direction = TextDirection.Ltr)
            }
        }
        board.toast?.let { Notice(it) }
    }
}

/** راهِ رفته تا لیول بعدی. */
internal fun progress(points: Int): Float {
    val l = Rules.level(points)
    if (l >= Rules.LEVELS.size) return 1f
    val from = Rules.LEVELS[l - 1]
    return (points - from).toFloat() / (Rules.LEVELS[l] - from)
}

@Composable
private fun Card(content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxWidth().background(Ink.champ, RoundedCornerShape(30.dp)).padding(horizontal = 18.dp, vertical = 16.dp).testTag("earned"), content = content)

@Composable
private fun Pair(text: String, value: String) = Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Txt(text, size = 15f, line = 1.8f, color = Ink.night)
    Txt(value, size = 15f, line = 1.8f, weight = W900, color = Ink.night, direction = TextDirection.Ltr)
}

/** پوینت، سکه و لیول تازه من. */
@Composable
private fun Earned(state: AppState, x: Prize, w: Words, s: Strings) {
    val was = Rules.level(x.before)
    val now = Rules.level(x.after)
    if (now > was) Row(Modifier.padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(26.dp), verticalAlignment = Alignment.CenterVertically) {
        Face(58f, state.face, pic = state.profile?.pic.orEmpty(), frame = now)
        Column {
            Txt(w.newLevel(now), size = 15f, weight = W700, color = Ink.night)
            Txt(w.level(now), size = 24f, weight = W900, line = 1.3f, color = Ink.night)
        }
    }
    if (x.win > 0) Pair(if (x.place > 0) w.lineSecond else w.lineWin, "+${w.n(x.win)}")
    if (x.hammer > 0) Pair(w.hammer, "+${w.n(x.hammer)}")
    if (x.four > 0) Pair(w.four, "+${w.n(x.four)}")
    if (x.coinPart > 0 || x.missions > 0 || x.full) Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (x.coinPart > 0 || x.missions > 0) {
            Image(painterResource(Res.drawable.coin), null, Modifier.size(40.dp))
            Txt("+${w.n(x.coinPart + x.missions)}", size = 24f, weight = W900, color = Ink.night, direction = TextDirection.Ltr)
        }
        Txt(listOfNotNull(if (x.missions > 0) "${w.missions} +${w.n(x.missions)}" else null, if (x.full) w.coinLimit else null).joinToString(" · "), size = 14f, weight = W700, color = Ink.night)
    }
    Box(Modifier.padding(top = 10.dp, bottom = 6.dp).fillMaxWidth().height(12.dp).clip(CircleShape).background(Color(0x2E04161C))) {
        Box(Modifier.fillMaxWidth(progress(x.after)).height(12.dp).background(Ink.panel, CircleShape))
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Txt(w.total(x.after), size = 15f, line = 1.8f, color = Ink.night)
        Txt(if (now < 6) w.toGo(Rules.LEVELS[now] - x.after, w.level(now + 1)) else w.topLevel, size = 15f, line = 1.8f, color = Ink.night)
    }
    if (now > was) Row(
        Modifier.padding(top = 14.dp).fillMaxWidth().background(Color(0xFF0B5F4A), RoundedCornerShape(22.dp)).padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            for (kind in listOf("table", "back")) remoteArt("/i/$kind$now.webp")?.let { Image(it, null, Modifier.heightIn(max = 44.dp).widthIn(max = 52.dp)) }
            Txt(w.rewards, size = 15f, weight = W800)
        }
        Txt(w.title(now), Modifier.background(Color(0x7304161C), RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 3.dp), size = 15f, weight = W800, color = Ink.champ)
    }
}

/** میز سکه: برد من و سهم هر نفر. */
@Composable
private fun Coins(view: TableView, prizes: List<Prize?>, order: List<Int>, total: List<Int>, name: (Int) -> String, w: Words, s: Strings) {
    val own = prizes.getOrNull(0)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (own != null) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
            Txt((if (own.coins > 0) "+" else "") + s.money(own.coins), size = 30f, weight = W900, color = GoldText, direction = TextDirection.Ltr)
            Image(painterResource(Res.drawable.coin), null, Modifier.size(36.dp))
        }
        Column(Modifier.fillMaxWidth().background(Color(0xFF0A2F3A), RoundedCornerShape(26.dp)).padding(16.dp)) {
            for (p in order) {
                val x = prizes.getOrNull(p)
                val who = view.seats[p] ?: Person()
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Face(44f, who.look, pic = who.pic)
                    Column(Modifier.weight(1f)) {
                        Txt(name(p), weight = W700)
                        Txt(w.betLine(total[p], x?.points ?: 0), size = 13f, color = Color(0xFFA9C9C9))
                    }
                    if (x != null) Txt(s.money(x.coins), size = 18f, weight = W900, color = GoldText)
                }
            }
        }
        if (own?.onlyBots == true) Txt(w.onlyComputers, Modifier.padding(horizontal = 4.dp, vertical = 2.dp), size = 14f, line = 1.8f, color = Color(0xFFD5E4E5))
    }
}
