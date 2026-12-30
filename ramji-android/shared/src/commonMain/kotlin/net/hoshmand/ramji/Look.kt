package net.hoshmand.ramji

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.hoshmand.ramji.res.Res
import net.hoshmand.ramji.res.vazir_black
import net.hoshmand.ramji.res.vazir_bold
import net.hoshmand.ramji.res.vazir_book
import net.hoshmand.ramji.res.vazir_semi
import net.hoshmand.ramji.res.vazir_strong
import org.jetbrains.compose.resources.Font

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
    Font(Res.font.vazir_book, FontWeight.Normal),
    Font(Res.font.vazir_semi, FontWeight.SemiBold),
    Font(Res.font.vazir_strong, FontWeight.Bold),
    Font(Res.font.vazir_bold, FontWeight.ExtraBold),
    Font(Res.font.vazir_black, FontWeight.Black),
)

@Composable
fun Label(
    text: String,
    modifier: Modifier = Modifier,
    size: Int = 16,
    color: Color = Ink.pearl,
    weight: FontWeight = FontWeight.Normal,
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
