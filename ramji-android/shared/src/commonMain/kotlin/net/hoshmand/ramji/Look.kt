package net.hoshmand.ramji

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.hoshmand.ramji.engine.Rules
import net.hoshmand.ramji.res.Res
import net.hoshmand.ramji.res.back1
import net.hoshmand.ramji.res.vazir_black
import net.hoshmand.ramji.res.vazir_bold
import net.hoshmand.ramji.res.vazir_regular
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.painterResource

object Ink {
    val night = Color(0xFF04161C)
    val deep = Color(0xFF0A3340)
    val panel = Color(0xFF0D4555)
    val champ = Color(0xFFECD8B4)
    val pearl = Color(0xFFF8F4ED)
    val soft = Color(0xFFA9C3C7)
    val mint = Color(0xFF8FE6D2)
    val coral = Color(0xFFFF6A55)
    val gold = Color(0xFFF6D48C)
}

@Composable
fun vazir(): FontFamily = FontFamily(
    Font(Res.font.vazir_regular, FontWeight.Medium),
    Font(Res.font.vazir_bold, FontWeight.ExtraBold),
    Font(Res.font.vazir_black, FontWeight.Black),
)

@Composable
fun Label(
    text: String,
    modifier: Modifier = Modifier,
    size: Int = 16,
    color: Color = Ink.pearl,
    weight: FontWeight = FontWeight.Medium,
    align: TextAlign = TextAlign.Center,
) {
    BasicText(
        text, modifier,
        TextStyle(
            color = color, fontSize = size.sp, fontWeight = weight, fontFamily = vazir(), textAlign = align,
            textDirection = TextDirection.Content, lineHeight = (size * 1.55f).sp,
        ),
    )
}

/** دکمه گرد برنامه. */
@Composable
fun Pill(
    text: String,
    modifier: Modifier = Modifier,
    fill: Color = Color(0x1FECD8B4),
    ink: Color = Ink.champ,
    size: Int = 16,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier.clip(RoundedCornerShape(31.dp)).background(if (enabled) fill else Color(0x14FFFFFF))
            .clickable(enabled = enabled, onClick = onClick).padding(horizontal = 14.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) { Label(text, size = size, color = if (enabled) ink else Ink.soft, weight = FontWeight.ExtraBold) }
}

/** شکل خال‌ها کشیده می‌شود تا در همه گوشی‌ها یکسان باشد (۰ پیک، ۱ دل، ۲ چلیپا، ۳ خشت). */
private fun DrawScope.suit(kind: Int, x: Float, y: Float, s: Float, color: Color) {
    fun p(build: Path.() -> Unit) = drawPath(Path().apply(build), color)
    fun Path.m(a: Float, b: Float) = moveTo(x + a * s, y + b * s)
    fun Path.l(a: Float, b: Float) = lineTo(x + a * s, y + b * s)
    fun Path.c(a: Float, b: Float, cc: Float, d: Float, e: Float, f: Float) =
        cubicTo(x + a * s, y + b * s, x + cc * s, y + d * s, x + e * s, y + f * s)
    when (kind) {
        0 -> {
            p { m(.5f, 0f); c(.62f, .2f, 1f, .38f, 1f, .62f); c(1f, .86f, .68f, .9f, .54f, .72f); l(.64f, 1f); l(.36f, 1f); l(.46f, .72f); c(.32f, .9f, 0f, .86f, 0f, .62f); c(0f, .38f, .38f, .2f, .5f, 0f); close() }
        }
        1 -> p { m(.5f, .95f); c(.2f, .72f, 0f, .52f, 0f, .3f); c(0f, .02f, .38f, -.04f, .5f, .24f); c(.62f, -.04f, 1f, .02f, 1f, .3f); c(1f, .52f, .8f, .72f, .5f, .95f); close() }
        2 -> {
            for ((cx, cy) in listOf(.5f to .24f, .23f to .6f, .77f to .6f)) drawCircle(color, .23f * s, Offset(x + cx * s, y + cy * s))
            p { m(.5f, .42f); l(.66f, 1f); l(.34f, 1f); close() }
        }
        else -> p { m(.5f, 0f); c(.64f, .2f, .78f, .36f, .94f, .5f); c(.78f, .64f, .64f, .8f, .5f, 1f); c(.36f, .8f, .22f, .64f, .06f, .5f); c(.22f, .36f, .36f, .2f, .5f, 0f); close() }
    }
}

private val RANK = mapOf(11 to "J", 12 to "Q", 13 to "K", 14 to "A")

/** روی کارت، در قاب ۵۸×۸۰ سایت و بزرگ‌شده تا عرض خواسته. */
@Composable
fun CardFace(card: Int, width: Float, modifier: Modifier = Modifier, glow: Boolean = false, dim: Boolean = false) {
    val k = width / 58f
    val suit = Rules.suit(card)
    val value = Rules.value(card)
    val red = suit % 2 == 1
    val color = if (red) Color(0xFFC8102E) else Color(0xFF0B2028)
    val court = value in 11..13
    val shape = RoundedCornerShape((9 * k).dp)
    Box(
        modifier.size(width.dp, (80 * k).dp).shadow(4.dp, shape).clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFFFFFDF8), Color(0xFFF4EEE2))))
            .border(if (glow) 2.5.dp else 0.6.dp, if (glow) Ink.gold else Color(0x8004161C), shape),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (court) drawPath(
                Path().apply { moveTo(w, h * .12f); lineTo(w, h); lineTo(0f, h); lineTo(0f, h * .72f); close() },
                if (red) Color(0xFFFFC2B8) else Color(0xFFE6CC9E),
            )
            suit(suit, w * .09f, h * .34f, w * .21f, color)
            suit(suit, w * .40f, h * .52f, w * .50f, color)
            if (dim) drawRect(Color(0x66000000))
        }
        BasicText(
            RANK[value] ?: "$value", Modifier.offset((5 * k).dp, (1 * k).dp),
            TextStyle(color = color, fontSize = (20 * k).sp, fontWeight = FontWeight.Black, letterSpacing = (-1.2 * k).sp),
        )
    }
}

@Composable
fun CardBack(width: Float, modifier: Modifier = Modifier) {
    Image(
        LocalCardBack.current ?: painterResource(Res.drawable.back1), null,
        modifier.size(width.dp, (width * 1.4f).dp).clip(RoundedCornerShape((width / 7).dp)),
        contentScale = ContentScale.FillBounds,
    )
}
