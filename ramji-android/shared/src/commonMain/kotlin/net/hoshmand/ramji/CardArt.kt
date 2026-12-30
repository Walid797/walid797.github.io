package net.hoshmand.ramji

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.ceil
import kotlin.math.roundToInt
import net.hoshmand.ramji.engine.Rules
import net.hoshmand.ramji.res.Res
import net.hoshmand.ramji.res.back1
import org.jetbrains.compose.resources.painterResource

/* کارت‌ها همه در یک پرده کشیده می‌شوند: جابه‌جایی ۵۲ کارت صفحه را از نو نمی‌چیند. اندازه پایه ۵۸×۸۰ سایت. */
const val CARD_W = 58f
const val CARD_H = 80f

private val RED = Color(0xFFC8102E)
private val BLACK = Color(0xFF0B2028)
private val RANK = mapOf(11 to "J", 12 to "Q", 13 to "K", 14 to "A")
fun rank(card: Int) = Rules.value(card).let { RANK[it] ?: "$it" }
val SUIT = listOf("♠", "♥", "♣", "♦")

/** شکل خال‌ها در قاب ۱×۱؛ کشیده می‌شود تا در همه گوشی‌ها یکسان باشد (۰ پیک، ۱ دل، ۲ چلیپا، ۳ خشت). */
private val SHAPES: List<Path> by lazy {
    listOf(
        Path().apply {
            moveTo(.5f, 0f); cubicTo(.62f, .2f, 1f, .38f, 1f, .62f); cubicTo(1f, .86f, .68f, .9f, .54f, .72f); lineTo(.64f, 1f); lineTo(.36f, 1f)
            lineTo(.46f, .72f); cubicTo(.32f, .9f, 0f, .86f, 0f, .62f); cubicTo(0f, .38f, .38f, .2f, .5f, 0f); close()
        },
        Path().apply {
            moveTo(.5f, .95f); cubicTo(.2f, .72f, 0f, .52f, 0f, .3f); cubicTo(0f, .02f, .38f, -.04f, .5f, .24f)
            cubicTo(.62f, -.04f, 1f, .02f, 1f, .3f); cubicTo(1f, .52f, .8f, .72f, .5f, .95f); close()
        },
        Path().apply {
            for ((x, y) in listOf(.5f to .24f, .23f to .6f, .77f to .6f)) addOval(Rect(x - .23f, y - .23f, x + .23f, y + .23f))
            moveTo(.5f, .42f); lineTo(.66f, 1f); lineTo(.34f, 1f); close()
        },
        Path().apply {
            moveTo(.5f, 0f); cubicTo(.64f, .2f, .78f, .36f, .94f, .5f); cubicTo(.78f, .64f, .64f, .8f, .5f, 1f)
            cubicTo(.36f, .8f, .22f, .64f, .06f, .5f); cubicTo(.22f, .36f, .36f, .2f, .5f, 0f); close()
        },
    )
}

class CardArt(private val back: Painter, private val ranks: Map<String, TextLayoutResult>) {
    private fun DrawScope.suit(kind: Int, x: Float, y: Float, s: Float, color: Color) =
        withTransform({ translate(x, y); scale(s, s, Offset.Zero) }) { drawPath(SHAPES[kind], color) }

    /** روی کارت؛ واحد این نقاشی px سایت ضرب در [u] است. */
    fun DrawScope.face(card: Int, u: Float) {
        val suit = Rules.suit(card)
        val red = suit % 2 == 1
        val color = if (red) RED else BLACK
        val size = Size(CARD_W * u, CARD_H * u)
        val round = CornerRadius(9 * u)
        drawRoundRect(PAPER(size), size = size, cornerRadius = round)
        if (Rules.value(card) in 11..13) {
            val inside = Path().apply { addRoundRect(RoundRect(Rect(Offset.Zero, size), round)) }
            // گرادیان ۱۵۰ درجه سایت: از ۳۴٪ به بعد رنگی
            clipPath(inside) {
                val p = Path().apply { moveTo(size.width, size.height * .115f); lineTo(size.width, size.height); lineTo(0f, size.height); lineTo(0f, size.height * .535f); close() }
                drawPath(p, Brush.linearGradient(if (red) listOf(Color(0xFFFFD2CA), Color(0xFFFFB0A4)) else listOf(Color(0xFFECD8B4), Color(0xFFE0C594)), Offset(size.width * .3f, size.height * .3f), Offset(size.width, size.height)))
            }
        }
        drawRoundRect(Color(0x8004161C), size = size, cornerRadius = round, style = Stroke(.6f * u))
        suit(suit, 5.5f * u, 27f * u, 9.5f * u, color)
        suit(suit, 28f * u, 45f * u, 25f * u, color)
        val t = ranks.getValue(rank(card))
        withTransform({ translate(5 * u, 2 * u) }) { drawText(t, color = color) }
    }

    fun DrawScope.back(u: Float) {
        val size = Size(CARD_W * u, CARD_H * u)
        with(back) { draw(size) }
        drawRoundRect(Color(0x8004161C), size = size, cornerRadius = CornerRadius(4 * u), style = Stroke(.6f * u))
    }

    /* هر کارت یک بار کشیده و نگه داشته می‌شود؛ در هر قاب تنها ۵۲ عکس جابه‌جا می‌شود. خانه ۵۲ پشت کارت است. */
    private val ready = arrayOfNulls<ImageBitmap>(53)
    private var scale = 0f
    private fun DrawScope.picture(n: Int, u: Float): ImageBitmap {
        if (scale != u) { ready.fill(null); scale = u }
        return ready[n] ?: ImageBitmap(ceil((CARD_W + 2 * PAD) * u * SHARP).toInt(), ceil((CARD_H + 2 * PAD) * u * SHARP).toInt()).also { image ->
            CanvasDrawScope().draw(this, LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(image), Size(image.width.toFloat(), image.height.toFloat())) {
                withTransform({ scale(SHARP, SHARP, Offset.Zero); translate(PAD * u, PAD * u) }) { if (n == 52) back(u) else face(n, u) }
            }
            ready[n] = image
        }
    }

    fun DrawScope.card(s: Sprite, p: Pose, t: Long, u: Float) {
        s.at(t, p)
        val up = s.faceUp(t)
        withTransform({
            translate(p.x * u, p.y * u)
            rotate(p.a, Offset.Zero)
            scale(p.k * s.squash(t), p.k, Offset.Zero)
            translate(-CARD_W * u / 2, -CARD_H * u / 2)
        }) {
            val size = Size(CARD_W * u, CARD_H * u)
            val r = (if (up) 9 else 4) * u
            if (up && s.win > 0 && t >= s.win) {
                // .win: حلقه و درخشش طلایی
                for (i in 1..11) grow(size, r, (2.5f + i * 1.7f) * u, Color(0xFFECD8B4).copy(alpha = .085f))
                grow(size, r, 2.5f * u, Color(0xFFECD8B4))
            } else {
                translate(0f, 2 * u) { grow(size, r, 1.6f * u, Color(0x1A000000)); grow(size, r, .2f * u, Color(0x26000000)) }
            }
            val image = picture(if (up) s.id else 52, u)
            drawImage(
                image, IntOffset.Zero, IntSize(image.width, image.height), IntOffset((-PAD * u).roundToInt(), (-PAD * u).roundToInt()),
                IntSize((image.width / SHARP).roundToInt(), (image.height / SHARP).roundToInt()), filterQuality = FilterQuality.Medium,
            )
            if (up) {
                if (s.win > 0 && t in s.win + 100..s.win + 1200) {
                    val e = 1 - (1 - (t - s.win - 100) / 1100f).let { it * it }
                    val x = size.width * (-1.2f + 2.4f * e)
                    clipPath(Path().apply { addRoundRect(RoundRect(Rect(Offset.Zero, size), CornerRadius(r))) }) {
                        drawRect(
                            Brush.linearGradient(.3f to Color(0x00FFFFFF), .5f to Color(0xF0FFFFFF), .7f to Color(0x00FFFFFF), start = Offset(x, size.height * .3f), end = Offset(x + size.width, size.height * .62f)),
                        )
                    }
                }
                if (s.dim) drawRoundRect(Color(0x61000000), size = size, cornerRadius = CornerRadius(r))
            }
        }
    }

    private fun DrawScope.grow(size: Size, r: Float, d: Float, color: Color) =
        drawRoundRect(color, Offset(-d, -d), Size(size.width + 2 * d, size.height + 2 * d), CornerRadius(r + d))

    companion object {
        private const val PAD = 1f
        /** کارت برنده ۱٫۳ برابر دیده می‌شود. */
        private const val SHARP = 1.3f
        private fun PAPER(s: Size) = Brush.linearGradient(listOf(Color(0xFFFFFDF8), Color(0xFFF4EEE2)), Offset(s.width * .3f, 0f), Offset(s.width * .7f, s.height))
    }
}

/** خال کوچک در نوشته‌ها. */
@Composable
fun SuitMark(kind: Int, size: Float, color: Color) = Canvas(Modifier.size(size.dp)) {
    withTransform({ scale(this@Canvas.size.width, this@Canvas.size.width, Offset.Zero) }) { drawPath(SHAPES[kind], color) }
}

@Composable
fun rememberCardArt(): CardArt {
    val back = LocalCardBack.current ?: painterResource(Res.drawable.back1)
    val pen = rememberTextMeasurer()
    val ranks = remember(pen) {
        ((2..10).map { "$it" } + RANK.values).associateWith { pen.measure(it, TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Black, letterSpacing = (-1.5).sp, lineHeight = 22.sp)) }
    }
    return remember(back, ranks) { CardArt(back, ranks) }
}

/** همه کارت‌ها، یا تنها آن‌ها که از چوکی خودم بالاترند ([above]). */
@Composable
fun Cards(board: Board, art: CardArt, above: Boolean) {
    val pose = remember { Pose() }
    val sorted = remember(board.order) { board.cards.filter { (it.z >= 299) == above }.sortedBy { it.z } }
    Canvas(Modifier.fillMaxSize()) {
        val t = board.frame
        val u = size.width / STAGE_W
        with(art) { for (c in sorted) card(c, pose, t, u) }
    }
}
