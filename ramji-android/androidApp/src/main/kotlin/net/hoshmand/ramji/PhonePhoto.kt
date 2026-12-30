package net.hoshmand.ramji

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** گزیدن عکس خود از گالری. پنجره خود اندروید است، پس اپ به عکس‌های دیگر دسترسی ندارد و اجازه هم نمی‌خواهد. */
class PhonePhoto(private val activity: ComponentActivity) {
    private var waiting: CompletableDeferred<Uri?>? = null
    private val picker = activity.registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { waiting?.complete(it) }

    suspend fun ask(): Photo {
        waiting?.complete(null)
        val answer = CompletableDeferred<Uri?>().also { waiting = it }
        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        val uri = answer.await() ?: return Photo.None
        return withContext(Dispatchers.IO) { runCatching { Photo.Picked(square(uri)) }.getOrDefault(Photo.Bad) }
    }

    /** مثل سایت: مربع میانه عکس، ۱۹۲ پیکسل، زمینه سفید، JPEG. */
    private fun square(uri: Uri): String {
        fun open() = checkNotNull(activity.contentResolver.openInputStream(uri))
        val size = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open().use { BitmapFactory.decodeStream(it, null, size) }
        var step = 1
        while (minOf(size.outWidth, size.outHeight) / (step * 2) >= SIDE) step *= 2
        val picture = checkNotNull(open().use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = step }) })
        val turn = when (open().use { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1) }) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        val out = Bitmap.createBitmap(SIDE, SIDE, Bitmap.Config.ARGB_8888)
        val k = SIDE.toFloat() / minOf(picture.width, picture.height)
        Canvas(out).apply {
            drawColor(Color.WHITE)
            drawBitmap(picture, Matrix().apply {
                postTranslate(-picture.width / 2f, -picture.height / 2f)
                postRotate(turn)
                postScale(k, k)
                postTranslate(SIDE / 2f, SIDE / 2f)
            }, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
        }
        val bytes = ByteArrayOutputStream().also { out.compress(Bitmap.CompressFormat.JPEG, 82, it) }.toByteArray()
        return "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    private companion object { const val SIDE = 192 }
}
