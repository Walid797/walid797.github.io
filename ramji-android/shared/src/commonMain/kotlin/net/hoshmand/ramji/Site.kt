package net.hoshmand.ramji

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.platform.testTag
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.hoshmand.ramji.res.Res
import net.hoshmand.ramji.res.hand4
import net.hoshmand.ramji.res.table1
import org.jetbrains.compose.resources.painterResource
import androidx.compose.ui.graphics.shadow.Shadow as Glow

/* تکه‌های مشترک صفحه‌ها. اندازه‌ها و رنگ‌ها از app.css سایت است؛ یک پیکسل سایت = یک dp */

val W600 = FontWeight.SemiBold
val W700 = FontWeight.Bold
val W800 = FontWeight.ExtraBold
val W900 = FontWeight.Black

/** text-shadow نوشته‌های روی میز. */
val OnTable = Shadow(Color(0xCC000000), Offset(0f, 2f), 8f)

/** جهت خواندن زبان برنامه (dir صفحه در سایت)؛ نام لاتین میان فارسی جمله را وارونه نمی‌کند. */
val LocalReading = staticCompositionLocalOf { TextDirection.Content }

/**
 * display:flex با flex:1 برای هر فرزند، درست مثل مرورگر: جای برابر، ولی هیچ فرزندی از درازترین کلمه‌اش باریک‌تر نمی‌شود
 * و بقیه جا میان دیگران تقسیم می‌شود. Row با weight این را ندارد و در گوشی باریک کلمه را از میان می‌شکند.
 */
@Composable
fun Flex(modifier: Modifier = Modifier, gap: Dp = 0.dp, content: @Composable () -> Unit) = Layout(content, modifier) { items, limits ->
    val space = gap.roundToPx()
    val total = limits.maxWidth - space * (items.size - 1).coerceAtLeast(0)
    val widths = shares(items.map { it.minIntrinsicWidth(limits.maxHeight) }, total)
    val height = items.indices.maxOfOrNull { items[it].minIntrinsicHeight(widths[it]) } ?: 0
    val placed = items.mapIndexed { i, x -> x.measure(Constraints.fixed(widths[i], height.coerceIn(limits.minHeight, limits.maxHeight))) }
    layout(limits.maxWidth, placed.maxOfOrNull { it.height } ?: 0) {
        var x = 0
        for (p in placed) { p.placeRelative(x, 0); x += p.width + space }
    }
}

/** تقسیم پهنا میان فرزندان: برابر، مگر آنکه کمترین پهنای یکی بیشتر باشد. */
internal fun shares(least: List<Int>, total: Int): List<Int> {
    val out = arrayOfNulls<Int>(least.size)
    while (true) {
        val open = out.indices.filter { out[it] == null }
        if (open.isEmpty()) break
        val left = (total - out.sumOf { it ?: 0 }).coerceAtLeast(0)
        val big = open.filter { least[it] > left / open.size }
        // همه جا نمی‌شود: به اندازه کمترین‌ها کوچک می‌شوند تا هیچ‌کدام بیرون نزند
        if (big.size == open.size) { val sum = open.sumOf { least[it] }.coerceAtLeast(1); for (i in open) out[i] = least[i] * left / sum; break }
        if (big.isEmpty()) { open.forEachIndexed { n, i -> out[i] = left / open.size + if (n < left % open.size) 1 else 0 }; break }
        for (i in big) out[i] = least[i]
    }
    return out.map { it!! }
}

/** نوشته با اندازه، ضخامت و بلندی سطر CSS. */
@Composable
fun Txt(
    text: String,
    modifier: Modifier = Modifier,
    size: Float = 16f,
    weight: FontWeight = FontWeight.Normal,
    line: Float = 1.5f,
    color: Color = Ink.pearl,
    align: TextAlign = TextAlign.Start,
    shadow: Shadow? = null,
    direction: TextDirection? = null,
    maxLines: Int = Int.MAX_VALUE,
    underline: Boolean = false,
) = BasicText(
    text, modifier,
    TextStyle(
        color = color, fontSize = size.sp, fontWeight = weight, fontFamily = vazir(), textAlign = align, shadow = shadow,
        textDecoration = if (underline) androidx.compose.ui.text.style.TextDecoration.Underline else null, textDirection = direction ?: LocalReading.current, lineHeight = (size * line).sp,
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    ),
    maxLines = maxLines,
)

/** دکمه سایت: بی موج، و هنگام فشردن کمی کوچک (scale .97). */
fun Modifier.tap(enabled: Boolean = true, onClick: () -> Unit): Modifier = composed {
    val touch = remember { MutableInteractionSource() }
    val down by touch.collectIsPressedAsState()
    val s by animateFloatAsState(if (down) .97f else 1f)
    graphicsLayer { scaleX = s; scaleY = s }.clickable(touch, indication = null, enabled = enabled, onClick = onClick)
}

/** آیکن‌های IC در app.js، همان مسیرها. */
object Icons {
    private fun circle(x: Float, y: Float, r: Float) = "M${x - r} ${y}a$r $r 0 1 0 ${2 * r} 0a$r $r 0 1 0 ${-2 * r} 0"
    val flag = "M6 21V4M6 5c4-2.500 7 2 12 0v9c-5 2-8-2.500-12 0"
    val book = "M12 6.500C9.500 4.500 6.500 4.500 4 5v13.500c2.500-.5 5.500-.5 8 1.500 2.500-2 5.500-2 8-1.500V5c-2.500-.5-5.500-.5-8 1.500zM12 6.500V20"
    // مستطیل چرخیده (-۸ درجه به گرد ۹،۱۲) همراه گوشه‌های گرد
    val cards = "M5.055 5.486L10.997 4.651A2 2 0 0 1 13.255 6.353L14.786 17.246A2 2 0 0 1 13.084 19.505L7.143 20.340A2 2 0 0 1 4.884 18.637L3.353 7.745A2 2 0 0 1 5.055 5.486z" +
        "M14 5l4.500 1a2 2 0 0 1 1.500 2.400l-2.300 9.800a2 2 0 0 1-2.400 1.500l-1.300-.3"
    val two = circle(9f, 8f, 3.5f) + "M2.500 20a6.500 6.500 0 0 1 13 0M16 4.800a3.500 3.500 0 0 1 0 6.400M18 14.200a6.500 6.500 0 0 1 3.500 5.800"
    val me = circle(12f, 8f, 4f) + "M4.500 20.500a7.500 7.500 0 0 1 15 0"
    val fwd = "M9.500 5.500l6.500 6.500-6.500 6.500"
    val plus = "M12 5v14M5 12h14"
    val link = "M10 14a4 4 0 0 0 5.700 0l3-3A4 4 0 0 0 13 5.300l-1 1M14 10a4 4 0 0 0-5.700 0l-3 3a4 4 0 0 0 5.700 5.700l1-1"
    val mic = "M12 3a3 3 0 0 1 3 3v5a3 3 0 0 1-6 0V6a3 3 0 0 1 3-3zM5 11a7 7 0 0 0 14 0M12 18v3"
    val eye = "M2.500 12S6 5.500 12 5.500 21.500 12 21.500 12 18 18.500 12 18.500 2.500 12 2.500 12z" + circle(12f, 12f, 3f)
    val shut = "M4 4l16 16"
    val speaker = "M4 9.500v5h3.500L12 18.500v-13L7.500 9.500z"
    val waves = "M15.500 9a4.200 4.200 0 0 1 0 6M18 6.500a7.800 7.800 0 0 1 0 11"
    val muted = "M16 9.500l5 5M21 9.500l-5 5"
    val find = circle(11f, 11f, 6.5f) + "M16 16l4.500 4.500"
    val gift = "M5.5 10.5h13a1.5 1.5 0 0 1 1.5 1.5v7a1.5 1.5 0 0 1-1.5 1.5h-13a1.5 1.5 0 0 1-1.5-1.5v-7a1.5 1.5 0 0 1 1.5-1.5zM3 7.500h18v3H3zM12 7.500v13M12 7.500C9 7.500 7 6 7.500 4.300S11 3 12 7.500c1-4.500 4-4.900 4.500-3.200S15 7.500 12 7.500z"
    val pen = "M4 20l1-4L16.500 4.500a2 2 0 0 1 3 3L8 19z"
    val down = "M6 9.500l6 6 6-6"
    val globe = "M3.5 12a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0 -17 0M3.500 12h17M12 3.500c5 5 5 12 0 17M12 3.500c-5 5-5 12 0 17"
    val sound = "M4 9.500v5h3.500L12 18.500v-13L7.500 9.500zM15.500 9a4.200 4.200 0 0 1 0 6M18 6.500a7.800 7.800 0 0 1 0 11"
    val chair = "M7 11V6.500A2.500 2.500 0 0 1 9.500 4h5A2.500 2.500 0 0 1 17 6.500V11M5 11.500a1.800 1.800 0 0 1 1.800 1.800V15h10.400v-1.700a1.800 1.800 0 1 1 1.800 1.700V18H5v-3a1.800 1.800 0 0 1 0-3.500zM7 18v2.500M17 18v2.500"
    val ok = "M5 12.500l4.500 4.500L19 7.500"
    val x = "M6.500 6.500l11 11M17.500 6.500l-11 11"
    val copy = "M11 8.500H17.500A2.500 2.500 0 0 1 20 11V17.500A2.500 2.500 0 0 1 17.500 20H11A2.500 2.500 0 0 1 8.500 17.500V11A2.500 2.500 0 0 1 11 8.500z" +
        "M15.500 8.500V6A2.500 2.500 0 0 0 13 3.500H6.500A2.500 2.500 0 0 0 4 6v6.500A2.500 2.500 0 0 0 6.500 15h2"
}

@Composable
fun Icon(path: String, size: Dp, color: Color, modifier: Modifier = Modifier, flip: Boolean = false, line: Float = 1.9f) {
    val shape = remember(path) { PathParser().parsePathString(path).toPath() }
    Canvas(modifier.size(size).graphicsLayer { scaleX = if (flip) -1f else 1f }) {
        scale(this.size.width / 24f, Offset.Zero) { drawPath(shape, color, style = Stroke(line, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
    }
}

/** نشان گوگل، همان چهار رنگ سایت. */
@Composable
fun GoogleMark(size: Dp) {
    val parts = remember {
        listOf(
            0xFFEA4335 to "M24 9.5c3.54 0 6.71 1.22 9.21 3.6l6.85-6.85C35.9 2.38 30.47 0 24 0 14.62 0 6.51 5.38 2.56 13.22l7.98 6.19C12.43 13.72 17.74 9.5 24 9.5z",
            0xFF4285F4 to "M46.98 24.55c0-1.57-.15-3.09-.38-4.55H24v9.02h12.94c-.58 2.96-2.26 5.48-4.78 7.18l7.73 6c4.51-4.18 7.09-10.36 7.09-17.65z",
            0xFFFBBC05 to "M10.53 28.59c-.48-1.45-.76-2.99-.76-4.59s.27-3.14.76-4.59l-7.98-6.19C.92 16.46 0 20.12 0 24c0 3.88.92 7.54 2.56 10.78l7.97-6.19z",
            0xFF34A853 to "M24 48c6.48 0 11.93-2.13 15.89-5.81l-7.73-6c-2.15 1.45-4.92 2.3-8.16 2.3-6.26 0-11.57-4.22-13.47-9.91l-7.98 6.19C6.51 42.62 14.62 48 24 48z",
        ).map { (c, d) -> Color(c) to PathParser().parsePathString(d).toPath() }
    }
    Canvas(Modifier.size(size)) { scale(this.size.width / 48f, Offset.Zero) { for ((c, p) in parts) drawPath(p, c) } }
}

/** چهره در قاب مربع با حلقه طلایی، یا قالب لیول؛ شماره لیول زیر آن (.av در سایت). */
@Composable
fun Face(size: Float, look: Int, modifier: Modifier = Modifier, pic: String = "", frame: Int = 0, level: String? = null, radius: Float = 8f, ring: Boolean = true, faded: Boolean = false, bot: Int = 0) {
    val shape = RoundedCornerShape(radius.dp)
    var m = modifier.size(size.dp)
    if (ring) m = m.dropShadow(shape, Glow(16.dp, Color(0xAA000000), offset = DpOffset(0.dp, 8.dp)))
    if (ring && frame == 0) m = m.drawBehind {
        for ((spread, color) in listOf(5f to Color(0xAA2B1A08), 4f to Color(0xFFF3CF86), 2f to Color(0xFF2B1A08))) {
            val d = spread.dp.toPx()
            drawRoundRect(color, Offset(-d, -d), androidx.compose.ui.geometry.Size(this.size.width + 2 * d, this.size.height + 2 * d), androidx.compose.ui.geometry.CornerRadius((radius + spread).dp.toPx()))
        }
    }
    val gray = if (faded) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) else null
    if (faded) m = m.alpha(.6f)
    Box(m) {
        Image(painterResource(portraitOf(bot, look)), null, Modifier.fillMaxSize().clip(shape), colorFilter = gray)
        remoteArt(if (pic.isNotEmpty()) "/g/p/$pic" else null)?.let { Image(it, null, Modifier.fillMaxSize().clip(shape), contentScale = ContentScale.Crop, colorFilter = gray) }
        if (frame > 0) frameOf(frame).let { Image(it, null, Modifier.align(Alignment.Center).requiredSize((size * 1.852f).dp)) }
        if (level != null) Box(
            Modifier.align(Alignment.BottomCenter).offset(y = (size * .24f).dp).requiredSize(22.dp)
                .background(Ink.night, RoundedCornerShape(9.5.dp)).drawBehind {
                    val d = 2.5.dp.toPx()
                    drawRoundRect(Ink.night, Offset(-d, -d), androidx.compose.ui.geometry.Size(this.size.width + 2 * d, this.size.height + 2 * d), androidx.compose.ui.geometry.CornerRadius(9.5.dp.toPx()))
                }.background(Ink.champ, RoundedCornerShape(7.dp)),
            contentAlignment = Alignment.Center,
        ) { Txt(level, size = 14f, weight = W900, color = Ink.night, line = 1.2f) }
    }
}

/** میز بالای صفحه: طرح ۳۹۰ پیکسلی که با بلندی گوشی کوچک می‌شود (.hero). */
@Composable
fun Hero(base: Float, k: Float, table: Int, left: Float, bottom: Float, side: Float, veil: Boolean = false, art: Painter? = null, content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.fillMaxWidth().height((base * k).dp).clipToBounds(), contentAlignment = Alignment.TopCenter) {
        Box(
            Modifier.wrapContentSize(Alignment.TopCenter, unbounded = true).requiredSize(390.dp, base.dp)
                .graphicsLayer { scaleX = k; scaleY = k; transformOrigin = TransformOrigin(.5f, 0f) },
        ) {
            val picture: Painter = art ?: remoteArt(if (table > 1) "/i/table$table.webp" else null) ?: painterResource(Res.drawable.table1)
            Image(picture, null, Modifier.wrapContentSize(Alignment.TopStart, unbounded = true).offset(left.dp, (base - bottom - side).dp).size(side.dp))
            Canvas(Modifier.wrapContentSize(Alignment.TopCenter, unbounded = true).requiredSize(990.dp, base.dp)) {
                val c = Offset(size.width * .5f, size.height * .45f)
                val r = kotlin.math.hypot(size.width * .5f, size.height * .55f)
                drawRect(Brush.radialGradient(0f to Color(0x0004161C), .35f to Color(0x0004161C), 1f to Color(0x8C04161C), center = c, radius = r))
                if (veil) drawRect(Brush.verticalGradient(.55f to Color(0x0004161C), .86f to Color(0xD004161C)))
            }
            content()
        }
    }
}

/** سه کارت روی میز. در سایت این عکس ۱۸۰×۱۴۲ در قاب ۲۰۰×۱۵۰ می‌نشیند. */
@Composable
fun BoxScope.Hand(top: Float) =
    Image(painterResource(Res.drawable.hand4), null, Modifier.align(Alignment.TopCenter).offset(y = (top + 4).dp).size(180.dp, 142.dp), contentScale = ContentScale.FillBounds)

/** نقطه آنلاین بودن. */
@Composable
fun Dot(on: Boolean, modifier: Modifier = Modifier, around: Color = Ink.night) =
    Box(modifier.size(19.dp).background(around, CircleShape), contentAlignment = Alignment.Center) { Box(Modifier.size(13.dp).background(if (on) Ink.mint else Color(0xFF6D8188), CircleShape)) }

/** کلید روشن و خاموش. */
@Composable
fun Toggle(on: Boolean) = Box(Modifier.size(52.dp, 30.dp).background(if (on) Color(0xFF0F7F6A) else Color(0xFF7D9095), RoundedCornerShape(15.dp)).padding(3.dp)) {
    Box(Modifier.align(if (on) Alignment.CenterEnd else Alignment.CenterStart).size(24.dp).background(Color.White, CircleShape))
}

/** برق طلایی که هر ۳.۶ ثانیه از روی دکمه می‌گذرد (sheen). */
fun Modifier.sheen(): Modifier = composed {
    val run = rememberInfiniteTransition()
    val at by run.animateFloat(0f, 1f, infiniteRepeatable(tween(3600, easing = LinearEasing)))
    drawWithContent {
        drawContent()
        if (at > .6f) {
            val u = (at - .6f) / .4f
            val x = size.width * (2 * u * u * (3 - 2 * u) - 1)
            // نوار ۱۰۵ درجه: از ۳۸٪ تا ۶۲٪ پهنا
            drawRect(Brush.linearGradient(.38f to Color(0x00FFFFFF), .5f to Color(0xB0FFFFFF), .62f to Color(0x00FFFFFF), start = Offset(x, 0f), end = Offset(x + size.width, size.width * .27f)))
        }
    }
}

/** صفحه‌ای که اگر جا نشود می‌لغزد (.pg). دکمه‌های پایین با Spacer(weight) به ته می‌روند. */
@Composable
fun Page(gap: Int = 12, bottom: Int = 24, content: @Composable ColumnScope.() -> Unit) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val tall = maxHeight
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).height(IntrinsicSize.Max).heightIn(min = tall).padding(bottom = bottom.dp),
        verticalArrangement = Arrangement.spacedBy(gap.dp), content = content,
    )
}

/** دکمه برگشت گرد گوشه صفحه (.bk). */
@Composable
fun BoxScope.BackButton(fa: Boolean, go: () -> Unit) =
    Box(Modifier.align(Alignment.TopStart).padding(start = 16.dp, top = 18.dp).size(44.dp).tap(onClick = go).background(Color(0xB304161C), CircleShape).testTag("back"), contentAlignment = Alignment.Center) {
        Icon(Icons.fwd, 24.dp, Ink.pearl, flip = !fa)
    }

/** دکمه بیضی کوچک (.pill). */
@Composable
fun Tab(text: String, modifier: Modifier = Modifier, gold: Boolean = false, enabled: Boolean = true, icon: String? = null, onClick: () -> Unit) = Row(
    modifier.heightIn(min = 44.dp).tap(enabled, onClick).background(if (!enabled) Ink.night else if (gold) Ink.champ else Color(0x1FECD8B4), RoundedCornerShape(22.dp)).padding(horizontal = 18.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically,
) {
    val ink = if (!enabled) Ink.mint else if (gold) Ink.night else Ink.champ
    if (icon != null) Icon(icon, 20.dp, ink)
    Txt(text, size = 15f, weight = W800, color = ink, align = TextAlign.Center)
}
