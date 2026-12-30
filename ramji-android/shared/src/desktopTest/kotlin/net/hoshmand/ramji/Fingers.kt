package net.hoshmand.ramji

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp

/* کارت‌ها در یک پرده کشیده می‌شوند؛ پس مانند انگشت، جای هر کارت لمس می‌شود. */

/** بزرگی صفحه در آزمون. کشیدن بی کارت گرافیک کند است؛ پس بازی کوچک می‌رود و تنها برای عکس بزرگ می‌شود. */
object Zoom { var now by mutableFloatStateOf(SMALL); const val SMALL = .125f }

@Composable
fun Small(content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalDensity provides Density(Zoom.now)) { Box(Modifier.size(412.dp, 800.dp)) { content() } }

@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.touchCard(board: Board, card: Int, density: Float = Zoom.now) {
    val p = board.spot(card)
    onNodeWithTag("hand").performTouchInput { down(Offset(p.x * density, (p.y - 260) * density)); up() }
}

@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.dragCard(board: Board, card: Int, x: Float, y: Float, density: Float = Zoom.now) {
    val p = board.spot(card)
    onNodeWithTag("hand").performTouchInput {
        down(Offset(p.x * density, (p.y - 260) * density))
        for (i in 1..5) moveTo(Offset((p.x + (x - p.x) * i / 5) * density, (p.y + (y - p.y) * i / 5 - 260) * density))
        up()
    }
}
