package net.hoshmand.ramji

import android.graphics.Bitmap
import java.io.ByteArrayOutputStream
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** کد QR بازی بی‌انترنت: ساختن، و خواندن از تصویر خاکستری دوربین با کجی، تاری، نور کم و سطرهای درازتر. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NearCameraTest {
    private val near = PhoneNear(Robolectric.buildActivity(androidx.activity.ComponentActivity::class.java).get())
    private val text = "RL1|a|x9_Z|Ab+/|0123456789abcdef01234567|AAcOFRwjKjE4P0ZNVFtiaXB3foWMk5qhqK-2vcTL0tk|192.168.43.17~50212,10.20.30.40~40000"

    /** کد روی صفحه گوشی دوست، از چشم دوربین: مربع [side] در میانه تصویر، [turn] درجه کج. */
    private fun frame(side: Int, turn: Double, dark: Int, light: Int, stride: Int = 1344, w: Int = 1280, h: Int = 720): ByteArray {
        val q = near.code(text)
        val n = q.size + 8
        val a = Math.toRadians(turn)
        val sharp = Array(h) { y -> IntArray(w) { x ->
            val dx = x - w / 2.0; val dy = y - h / 2.0
            val u = Math.floor((dx * cos(a) + dy * sin(a)) / side * n + n / 2.0).toInt()
            val v = Math.floor((-dx * sin(a) + dy * cos(a)) / side * n + n / 2.0).toInt()
            if (u !in 0 until n || v !in 0 until n) 70 else if (q.getOrNull(v - 4)?.getOrNull(u - 4) == true) dark else light
        } }
        // تاری دوربین
        return ByteArray(stride * h) { i ->
            val x = i % stride; val y = i / stride
            if (x >= w) 0 else {
                var sum = 0
                for (j in -1..1) for (k in -1..1) sum += sharp[(y + j).coerceIn(0, h - 1)][(x + k).coerceIn(0, w - 1)]
                (sum / 9).toByte()
            }
        }
    }

    @Test fun `the camera reads the code`() {
        for ((side, turn) in listOf(600 to 0.0, 420 to 7.0, 330 to 90.0, 500 to 180.0, 500 to 38.0))
            assertEquals("side $side turned $turn", text, PhoneNear.read(frame(side, turn, 20, 235), 1344, 1280, 720))
        assertEquals("a dark room", text, PhoneNear.read(frame(500, 4.0, 30, 90), 1344, 1280, 720))
        assertEquals("the last line may be short", text, PhoneNear.read(frame(500, 0.0, 20, 235).copyOf(1344 * 719 + 1280), 1344, 1280, 720))
        assertNull(PhoneNear.read(ByteArray(1280 * 720) { 90 }, 1280, 1280, 720))
    }

    @Test fun `my photo becomes small`() = runBlocking {
        val big = ByteArrayOutputStream().also { Bitmap.createBitmap(900, 600, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
        val url = near.small(big)!!
        assertTrue(url.startsWith("data:image/jpeg;base64,") && url.length < 24_000)
        assertNull(near.small(byteArrayOf(1, 2, 3)))
    }
}
