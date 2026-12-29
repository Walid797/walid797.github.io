package net.hoshmand.ramji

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

/** جمله یا شکلک کنار عکس گوینده. جمله آماده به زبان خود شما دیده می‌شود. */
@Composable
fun Bubbles(game: Online, s: Strings) {
    val spots = listOf(106 to 596, 228 to 136, 8 to 136)
    for (b in game.bubbles) {
        val (x, y) = spots[b.from]
        Box(Modifier.offset(x.dp, y.dp).width(176.dp).zIndex(65f), contentAlignment = Alignment.Center) {
            val words = if (b.quick in s.quick.indices) s.quick[b.quick] else b.text
            Label(
                words,
                Modifier.widthIn(max = 176.dp).clip(RoundedCornerShape(16.dp)).background(if (b.face) Color(0x00000000) else Ink.pearl).padding(horizontal = 10.dp, vertical = 2.dp),
                size = if (b.face) 34 else 13, color = Ink.night, weight = FontWeight.ExtraBold,
            )
        }
    }
}

/** پیوند، خطا و پایان میز. */
@Composable
fun Trouble(state: AppState, game: Online, s: Strings) {
    val problem = game.problem
    LaunchedEffect(problem) {
        if (problem != null) {
            delay(2500)
            game.problem = null
        }
    }
    if (game.offline) Note(s.reconnecting, Modifier.offset(y = 104.dp), Ink.coral)
    else if (problem != null) Note(s.error(problem), Modifier.offset(y = 104.dp), Ink.coral)
    val ended = game.ended
    LaunchedEffect(ended) { if (ended != null) state.tableEnded(ended) }
}
