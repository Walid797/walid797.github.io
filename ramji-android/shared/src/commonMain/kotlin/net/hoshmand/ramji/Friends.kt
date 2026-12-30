package net.hoshmand.ramji

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex

/** خانه نوشتن یک سطر. */
@Composable
fun Field(value: String, onValue: (String) -> Unit, hint: String, modifier: Modifier = Modifier, max: Int = 120, done: () -> Unit = {}) {
    BasicTextField(
        value = value,
        onValueChange = { onValue(it.take(max).replace("\n", "")) },
        modifier = modifier.height(52.dp).clip(RoundedCornerShape(16.dp)).background(Color(0x33000000))
            .border(1.5.dp, Color(0x66ECD8B4), RoundedCornerShape(16.dp)).padding(horizontal = 14.dp),
        singleLine = true,
        textStyle = TextStyle(color = Ink.pearl, fontSize = 16.sp, fontFamily = vazir(), textDirection = TextDirection.Content),
        cursorBrush = SolidColor(Ink.mint),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { done() }),
        decorationBox = { inner ->
            Box(contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) Label(hint, size = 14, color = Ink.soft)
                inner()
            }
        },
    )
}

/** بازی با دوستان: نام، میز نو یا رفتن سر میز با لینک و کد. */
@Composable
fun FriendsPanel(state: AppState, s: Strings) {
    var name by remember { mutableStateOf(state.name) }
    Box(Modifier.fillMaxSize().zIndex(20f).background(Ink.night).clickable { }.padding(20.dp)) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Label(s.friends, Modifier.fillMaxWidth(), size = 24, weight = FontWeight.Black)
            if (state.token != null && state.profile != null) Label(state.player, Modifier.fillMaxWidth().testTag("account"), color = Ink.mint, size = 18, weight = FontWeight.ExtraBold)
            else {
                Label(s.yourName, color = Ink.soft, size = 13)
                Field(name, { name = it; state.rename(it) }, s.yourName, Modifier.fillMaxWidth().testTag("name"), max = 14)
            }
            Pill(s.newTable, Modifier.fillMaxWidth().height(64.dp).testTag("newTable"), fill = Ink.champ, ink = Ink.night, size = 19, enabled = !state.busy) { state.createTable() }
            Label(s.joinHint, Modifier.fillMaxWidth().padding(top = 12.dp), color = Ink.soft, size = 13)
            Field(state.invite, { state.invite = it }, "ramji.hoshmand.net/t/…", Modifier.fillMaxWidth().testTag("invite")) { state.joinTable() }
            Pill(s.join, Modifier.fillMaxWidth().height(58.dp).testTag("join"), size = 18, enabled = !state.busy && Lobby.codeFrom(state.invite) != null) { state.joinTable() }
            val message = if (state.busy) s.connecting else state.failure?.let(s::error)
            if (message != null) Label(message, Modifier.fillMaxWidth(), color = if (state.busy) Ink.mint else Ink.coral)
        }
        Pill(s.back, Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(56.dp)) { state.closeFriends() }
    }
}

/** پیش از آغاز: سه چوکی، لینک دعوت و کامپیوتر. */
@Composable
fun LobbyCard(state: AppState, game: Online, s: Strings) {
    val view = game.view
    var copied by remember(game) { mutableStateOf(false) }
    Column(
        Modifier.offset(26.dp, 210.dp).width(360.dp).zIndex(15f).clip(RoundedCornerShape(28.dp)).background(Color(0xF204161C))
            .border(1.dp, Color(0x55ECD8B4), RoundedCornerShape(28.dp)).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val left = if (view.startAt > 0) ((view.startAt - game.now + 999) / 1000).coerceAtLeast(0).toInt() else null
        Label(if (left != null) s.starting(left) else s.waitingPlayers, size = 20, color = Ink.champ, weight = FontWeight.Black)
        for (seat in 0..2) {
            val person = view.seats[seat]
            Row(
                Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(18.dp)).background(if (seat == 0) Ink.panel else Ink.deep).padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Label(if (person == null) s.empty else nameOf(person, seat, s), Modifier.width(170.dp), color = if (person == null) Ink.soft else Ink.pearl, weight = FontWeight.ExtraBold)
                if (person == null && view.bet == 0) Pill(s.addComputer, Modifier.width(158.dp).height(36.dp).testTag("bot$seat"), size = 13) { game.addComputer(seat) }
                else if (person != null && seat != 0 && (person.bot > 0 || !person.present)) Pill(s.remove, Modifier.width(158.dp).height(36.dp).testTag("unbot$seat"), size = 13) { game.removeSeat(seat) }
            }
        }
        if (view.bet > 0) {
            Label(s.coinTable(view.bet), color = Ink.champ, weight = FontWeight.ExtraBold)
            if (!view.paid) Pill(s.accept(view.bet), Modifier.fillMaxWidth().height(52.dp).testTag("bet"), fill = Ink.champ, ink = Ink.night) { game.acceptBet() }
        }
        Label(s.code(game.seat.code), Modifier.testTag("code"), color = Ink.soft, size = 13)
        Pill(if (copied) s.copied else s.invite, Modifier.fillMaxWidth().height(52.dp), fill = Ink.champ, ink = Ink.night) {
            copied = state.platform.share("https://ramji.hoshmand.net/t/${game.seat.code}")
        }
    }
}

/** پرسش بله یا نه. */
@Composable
fun Ask(title: String, text: String, yes: String, no: String, onYes: () -> Unit, onNo: () -> Unit) {
    Box(Modifier.fillMaxSize().zIndex(95f).background(Color(0xCC04161C)).clickable { }, contentAlignment = Alignment.Center) {
        Column(
            Modifier.width(340.dp).clip(RoundedCornerShape(28.dp)).background(Ink.deep).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Label(title, size = 20, weight = FontWeight.Black)
            Label(text, color = Ink.soft)
            Pill(yes, Modifier.fillMaxWidth().height(52.dp).testTag("yes"), fill = Color(0x33FF6A55), ink = Color(0xFFFFB3A8)) { onYes() }
            Pill(no, Modifier.fillMaxWidth().height(52.dp).testTag("no"), fill = Ink.champ, ink = Ink.night) { onNo() }
        }
    }
}

@Composable
fun Note(text: String, modifier: Modifier = Modifier, color: Color = Ink.champ) {
    Box(modifier.fillMaxWidth().zIndex(70f), contentAlignment = Alignment.Center) {
        Label(text, Modifier.clip(RoundedCornerShape(16.dp)).background(Color(0xEE04161C)).padding(horizontal = 16.dp, vertical = 6.dp), color = color)
    }
}
