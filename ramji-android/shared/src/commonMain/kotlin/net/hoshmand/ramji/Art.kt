package net.hoshmand.ramji

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.decodeToImageBitmap

/** عکس طرح‌ها از سرور: طرح نو یا خریده‌شده بی نسخه تازه اپ هم دیده می‌شود. */
class Art(private val load: suspend (String) -> ByteArray?) {
    private val ready = mutableMapOf<String, ImageBitmap>()

    fun cached(path: String) = ready[path]

    suspend fun get(path: String): ImageBitmap? = ready[path] ?: try {
        load(path)?.let { bytes -> withContext(Dispatchers.Default) { bytes.decodeToImageBitmap() } }?.also { ready[path] = it }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }
}

val LocalArt = staticCompositionLocalOf<Art?> { null }

/** پشت کارت برگزیده. */
val LocalCardBack = staticCompositionLocalOf<Painter?> { null }

/** تا عکس سرور نرسیده (یا بی انترنت) همان عکس داخل اپ نشان داده می‌شود. */
@Composable
fun remoteArt(path: String?): Painter? {
    val art = LocalArt.current ?: return null
    var image by remember(path) { mutableStateOf(path?.let(art::cached)) }
    LaunchedEffect(path) { if (path != null && image == null) image = art.get(path) }
    return remember(image) { image?.let { BitmapPainter(it) } }
}
