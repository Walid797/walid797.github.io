package net.hoshmand.ramji

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import net.hoshmand.ramji.res.Res
import net.hoshmand.ramji.res.table1
import org.jetbrains.compose.resources.painterResource

@Composable
fun HomeScreen(state: AppState, s: Strings) {
    var rules by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize()) {
        Image(painterResource(Res.drawable.table1), null, Modifier.offset((-4).dp, (-92).dp).size(420.dp))
        Label(s.name, Modifier.fillMaxWidth().offset(y = 22.dp), size = 34, weight = FontWeight.Black)
        // سه کارت رامجی روی میز
        listOf(3, 14, 27).forEachIndexed { i, card ->
            CardFace(card, 66f, Modifier.offset((135 + i * 36).dp, (150 + if (i == 1) -8 else 0).dp).rotate((i - 1) * 11f))
        }
        Column(
            Modifier.offset(y = 318.dp).fillMaxWidth().padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (state.table != null) Pill(s.returnTable, Modifier.fillMaxWidth().height(56.dp).testTag("return"), size = 18) { state.returnToTable() }
            if (state.hasSaved) Pill(s.resume, Modifier.fillMaxWidth().height(56.dp).testTag("resume"), size = 18) { state.resume() }
            Pill(s.play, Modifier.fillMaxWidth().height(68.dp).testTag("play"), fill = Ink.champ, ink = Ink.night, size = 21) { state.newGame() }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Pill(s.friends, Modifier.weight(1f).height(62.dp).testTag("friends"), fill = Ink.panel, size = 18) { state.openFriends() }
                Pill(s.me, Modifier.width(110.dp).height(62.dp).testTag("me"), fill = Ink.panel, size = 19) { state.openMe() }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Label(s.goal, color = Ink.soft)
                for (g in listOf(50, 100)) Choice(s.num(g), state.goal == g) { state.playTo(g) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Choice("English", !state.fa) { state.language(false) }
                Choice("فارسی", state.fa) { state.language(true) }
            }
            Pill(s.how, Modifier.fillMaxWidth().height(52.dp).testTag("how")) { rules = true }
        }
        Label(s.beta + " " + s.num(3), Modifier.fillMaxWidth().offset(y = 764.dp), size = 13, color = Ink.soft)
        if (rules) Box(Modifier.fillMaxSize().background(Ink.night).clickable { }.padding(20.dp)) {
            Column(
                Modifier.fillMaxWidth().height(690.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Label(s.how, Modifier.fillMaxWidth(), size = 24, weight = FontWeight.Black)
                for (line in s.rules) Label(line, Modifier.fillMaxWidth(), align = TextAlign.Start)
            }
            Pill(s.close, Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(56.dp), fill = Ink.champ, ink = Ink.night) { rules = false }
        }
        if (state.friends) FriendsPanel(state, s)
        if (state.me) SignInPanel(state, s)
        state.platform.backHandler(rules || state.friends || state.me) {
            if (rules) rules = false else if (state.me) state.closeMe() else state.closeFriends()
        }
    }
}

@Composable
private fun Choice(text: String, on: Boolean, pick: () -> Unit) {
    Box(
        Modifier.width(110.dp).height(46.dp).clip(RoundedCornerShape(23.dp))
            .background(if (on) Ink.champ else Ink.deep).clickable(onClick = pick),
        contentAlignment = Alignment.Center,
    ) { Label(text, color = if (on) Ink.night else Ink.soft, weight = FontWeight.ExtraBold) }
}
