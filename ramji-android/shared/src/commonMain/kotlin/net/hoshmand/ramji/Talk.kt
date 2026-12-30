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
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay

/** پیام کنار عکس گوینده (.say). جمله آماده به زبان خود شما دیده می‌شود. */
@Composable
fun Bubbles(game: Play, s: Strings) {
    for (b in game.bubbles) {
        val mine = b.from == 0
        val left = when (b.from) { 0 -> 86; 1 -> 236; else -> 4 }
        val fill = if (mine) Ink.champ else Ink.pearl
        Box(
            Modifier.offset(left.dp, if (mine) 560.dp else 162.dp).width(if (mine) 240.dp else 172.dp).height(108.dp).pop(b.id, 400).padding(top = if (mine) 0.dp else 8.dp, bottom = if (mine) 8.dp else 0.dp).testTag("say${b.from}"),
            contentAlignment = if (mine) Alignment.BottomCenter else Alignment.TopCenter,
        ) {
            Box(Modifier.offset(y = if (mine) 7.dp else (-7).dp).size(16.dp).graphicsLayer { rotationZ = 45f }.background(fill, RoundedCornerShape(3.dp)))
            Txt(
                s.quick.getOrNull(b.quick) ?: b.text, Modifier.widthIn(max = if (mine) 240.dp else 172.dp).background(fill, RoundedCornerShape(18.dp)).padding(horizontal = 15.dp, vertical = 8.dp),
                size = 16f, weight = W600, line = 1.45f, color = Ink.night, align = androidx.compose.ui.text.style.TextAlign.Center, direction = TextDirection.Content,
            )
        }
    }
}

/** شکلک‌هایی که از یک عکس به عکس دیگر پرواز می‌کند (throwFace)؛ ۲٫۳ ثانیه. */
@Composable
fun Flying(game: Play) {
    val board = game.board
    for (f in game.flying) androidx.compose.runtime.key(f.id) {
        Box(
            Modifier.size(80.dp).graphicsLayer {
                val u = (board.frame - f.at).toFloat() / Fly.MS
                if (u < 0 || u >= 1) { alpha = 0f; return@graphicsLayer }
                val (x, y, k, a) = path(f, EaseOut.transform(u))
                translationX = (x - 40) * density
                translationY = (y - 40) * density
                scaleX = k; scaleY = k
                alpha = a
            }.testTag("fly"),
            contentAlignment = Alignment.Center,
        ) { Txt(f.face, size = 46f, line = 1f) }
    }
}
private val EaseOut = androidx.compose.animation.core.CubicBezierEasing(0f, 0f, .58f, 1f)
private val FACE_AT = listOf(206f to 702f, 322f to 64f, 90f to 64f)
private data class Spot(val x: Float, val y: Float, val scale: Float, val alpha: Float)
private fun path(f: Fly, u: Float): Spot {
    val (a, b) = FACE_AT[f.from]
    val (x, y) = FACE_AT[f.to]
    val steps = listOf(
        0f to Spot(a, b, .4f, 1f), .22f to Spot((a + x) / 2 + 30, (b + y) / 2, 1.35f, 1f), .42f to Spot(x, y + 10, 1.15f, 1f), .55f to Spot(x, y + 2, 1.3f, 1f),
        .7f to Spot(x, y + 10, 1.1f, 1f), .9f to Spot(x, y + 10, 1.1f, 1f), 1f to Spot(x, y - 14, .8f, 0f),
    )
    val i = steps.indexOfLast { it.first <= u }.coerceIn(0, steps.size - 2)
    val (t0, p) = steps[i]
    val (t1, q) = steps[i + 1]
    val k = ((u - t0) / (t1 - t0)).coerceIn(0f, 1f)
    fun mix(m: Float, n: Float) = m + (n - m) * k
    return Spot(mix(p.x, q.x), mix(p.y, q.y), mix(p.scale, q.scale), mix(p.alpha, q.alpha))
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
