package net.hoshmand.ramji

import androidx.compose.foundation.border
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.sp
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay

private val FACES = listOf("😂", "👏", "😍", "😎", "🔥", "👍", "😢", "😡", "🤔", "😴", "🎉", "🌹")

/** شکلک‌ها، جمله‌های آماده و پیام خودتان. */
@Composable
fun Talk(game: Online, s: Strings, close: () -> Unit) {
    var text by remember { mutableStateOf("") }
    val send = {
        if (text.isNotBlank()) {
            game.message(text.trim())
            close()
        }
    }
    Box(Modifier.fillMaxSize().zIndex(90f).background(Color(0x99000000)).clickable { close() }) {
        Column(
            Modifier.align(Alignment.TopCenter).offset(y = 40.dp).width(384.dp).clip(RoundedCornerShape(28.dp)).background(Ink.deep).clickable { }.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Label(s.chat, Modifier.fillMaxWidth(), size = 18, weight = FontWeight.Black)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Field(text, { text = it }, s.typeMessage, Modifier.width(260.dp).testTag("message"), done = send)
                Pill(s.sendIt, Modifier.width(88.dp).height(52.dp).testTag("send"), fill = Ink.champ, ink = Ink.night) { send() }
            }
            FACES.chunked(6).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    row.forEach { face ->
                        Box(
                            Modifier.size(52.dp).clip(RoundedCornerShape(26.dp)).background(Ink.panel).testTag("face$face").clickable { game.face(face); close() },
                            contentAlignment = Alignment.Center,
                        ) { Label(face, size = 24) }
                    }
                }
            }
            s.quick.withIndex().chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { (i, phrase) ->
                        Pill(phrase, Modifier.width(174.dp).height(46.dp).testTag("quick$i"), size = 12) { game.message(phrase, i); close() }
                    }
                }
            }
        }
    }
}

/** جمله یا شکلک کنار عکس گوینده (.say). جمله آماده به زبان خود شما دیده می‌شود. */
@Composable
fun Bubbles(game: Online, s: Strings) {
    for (b in game.bubbles) {
        val mine = b.from == 0
        val words = if (b.quick in s.quick.indices) s.quick[b.quick] else b.text
        val left = when (b.from) { 0 -> 86; 1 -> 236; else -> 4 }
        val fill = if (mine) Ink.champ else Ink.pearl
        Box(
            Modifier.offset(left.dp, if (mine) 560.dp else 170.dp).width(if (mine) 240.dp else 172.dp).height(100.dp),
            contentAlignment = if (mine) Alignment.BottomCenter else Alignment.TopCenter,
        ) {
            if (b.face) Txt(words, size = 46f, line = 1f)
            else {
                Box(Modifier.offset(y = if (mine) 7.dp else (-7).dp).size(16.dp).graphicsLayer { rotationZ = 45f }.background(fill, RoundedCornerShape(3.dp)))
                Txt(words, Modifier.widthIn(max = if (mine) 240.dp else 172.dp).background(fill, RoundedCornerShape(18.dp)).padding(horizontal = 15.dp, vertical = 8.dp), size = 16f, weight = W600, line = 1.45f, color = Ink.night, align = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
    }
}

/** پیوند، خطا و پایان میز. */
@Composable
fun Trouble(game: Online, s: Strings) {
    val problem = game.problem
    LaunchedEffect(problem) {
        if (problem != null) {
            delay(2500)
            game.problem = null
        }
    }
    if (game.offline) Note(s.reconnecting, Modifier.offset(y = 104.dp), Ink.coral)
    else if (problem != null) Note(s.error(problem), Modifier.offset(y = 104.dp), Ink.coral)
}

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

@Composable
fun Note(text: String, modifier: Modifier = Modifier, color: Color = Ink.champ) {
    Box(modifier.fillMaxWidth().zIndex(70f), contentAlignment = Alignment.Center) {
        Label(text, Modifier.clip(RoundedCornerShape(16.dp)).background(Color(0xEE04161C)).padding(horizontal = 16.dp, vertical = 6.dp), color = color)
    }
}
