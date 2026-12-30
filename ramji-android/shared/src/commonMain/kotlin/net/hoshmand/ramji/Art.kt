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
import net.hoshmand.ramji.res.Res
import org.jetbrains.compose.resources.decodeToImageBitmap

/** عکس طرح‌ها از سرور: طرح نو یا خریده‌شده بی نسخه تازه اپ هم دیده می‌شود. */
class Art(private val load: suspend (String) -> ByteArray?, private val saved: suspend (String) -> ByteArray? = { null }) {
    private val ready = mutableMapOf<String, ImageBitmap>()
    /** تصویرهایی که در بازی بی‌انترنت از گوشی دوستان آمده؛ تنها تا بسته شدن اپ می‌ماند. */
    private val lent = mutableMapOf<String, ByteArray>()

    /** همین تصویر، اگر در این گوشی باشد؛ از انترنت چیزی خواسته نمی‌شود. */
    suspend fun own(path: String): ByteArray? = lent[path] ?: try {
        if (path in INSIDE) Res.readBytes("drawable/" + path.substringAfterLast('/')) else saved(path)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    /** تصویر از گوشی دوست؛ اگر تصویر درستی نباشد دور انداخته می‌شود. */
    suspend fun lend(path: String, bytes: ByteArray) {
        val picture = withContext(Dispatchers.Default) { runCatching { bytes.decodeToImageBitmap() }.getOrNull() } ?: return
        lent[path] = bytes
        ready[path] = picture
    }

    private suspend fun fetch(path: String): ByteArray? = when {
        // عکس بازیکن بی‌انترنت خودش همراه نامش آمده است
        path.startsWith(HERE) -> BYTES64.decode(path.substringAfter(','))
        else -> lent[path] ?: load(path)
    }

    fun cached(path: String) = ready[path]

    suspend fun get(path: String): ImageBitmap? = ready[path] ?: try {
        fetch(path)?.let { bytes -> withContext(Dispatchers.Default) { bytes.decodeToImageBitmap() } }?.also { ready[path] = it }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    private companion object {
        const val HERE = "/g/p/data:"
        val BYTES64 = kotlin.io.encoding.Base64.Default
        val INSIDE = setOf("/i/table1.webp", "/i/tall1.webp", "/i/back1.webp", "/i/chair1.webp", "/i/chair2.webp", "/i/frame1.webp", "/i/frame2.webp")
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
