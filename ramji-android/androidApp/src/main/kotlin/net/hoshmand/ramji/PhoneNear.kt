package net.hoshmand.ramji

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.Paint
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.SystemClock
import android.util.Base64
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.ReaderException
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.google.zxing.qrcode.encoder.Encoder
import java.io.ByteArrayOutputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.nio.ByteBuffer
import java.util.concurrent.Executors
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.webrtc.DataChannel
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription

/** بازی بدون انترنت در اندروید: اتصال مستقیم روی هات‌سپات، و دوربین که تنها کد QR را می‌خواند. هیچ تصویری نگه داشته نمی‌شود. */
class PhoneNear(private val activity: ComponentActivity) : NearGear {
    /* ---------- دوربین ---------- */
    private var asked: CompletableDeferred<Boolean>? = null
    private val ask = activity.registerForActivityResult(ActivityResultContracts.RequestPermission()) { asked?.complete(it) }

    override suspend fun allow(): Boolean {
        if (!activity.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)) return false
        if (activity.checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) return true
        asked?.complete(false)
        val answer = CompletableDeferred<Boolean>().also { asked = it }
        ask.launch(Manifest.permission.CAMERA)
        return answer.await()
    }

    @androidx.annotation.OptIn(androidx.camera.camera2.interop.ExperimentalCamera2Interop::class)
    @Composable
    override fun Camera(lens: String, modifier: Modifier, eye: CameraNews) {
        val context = LocalContext.current
        val picture = remember {
            PreviewView(context).apply {
                // تا گوشه‌های گرد بریده شود
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }
        }
        AndroidView({ picture }, modifier)
        LaunchedEffect(lens) {
            var cameras: ProcessCameraProvider? = null
            val reader = Executors.newSingleThreadExecutor { Thread(it, "qr") }
            try {
                val p = ProcessCameraProvider.awaitInstance(context).also { cameras = it }
                @Suppress("DEPRECATION")
                val all = p.availableCameraInfos.map { info ->
                    val id = androidx.camera.camera2.interop.Camera2CameraInfo.from(info).cameraId
                    Triple(id, info, Lens(id, if (info.lensFacing == CameraSelector.LENS_FACING_FRONT) LensKind.FRONT else LensKind.BACK))
                }
                val one = (if (lens.isEmpty()) all.firstOrNull { it.third.kind == LensKind.BACK } ?: all.firstOrNull() else all.find { it.first == lens }) ?: error("no camera $lens")
                val size = ResolutionSelector.Builder().setResolutionStrategy(ResolutionStrategy(android.util.Size(1280, 720), ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER)).build()
                val screen = Preview.Builder().setResolutionSelector(size).build().also { it.surfaceProvider = picture.surfaceProvider }
                val eyes = ImageAnalysis.Builder().setResolutionSelector(size).setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()
                var last = 0L
                eyes.setAnalyzer(reader) { frame ->
                    // هشت بار در ثانیه بس است؛ گوشی‌های ضعیف داغ نمی‌شوند
                    val now = SystemClock.elapsedRealtime()
                    val text = frame.use { if (now - last < 120) null else { last = now; read(it) } }
                    if (text != null) eye.found(text)
                }
                p.unbindAll()
                p.bindToLifecycle(activity, one.second.cameraSelector, screen, eyes)
                eye.ready(one.first, all.map { it.third })
                awaitCancellation()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "camera $lens", e)
                eye.failed(lens)
            } finally {
                cameras?.unbindAll()
                reader.shutdown()
            }
        }
    }

    override fun code(text: String) = Encoder.encode(text, ErrorCorrectionLevel.L).matrix.let { m -> List(m.height) { y -> BooleanArray(m.width) { x -> m[x, y].toInt() == 1 } } }

    /* ---------- اتصال ---------- */
    private val work = Executors.newSingleThreadExecutor { Thread(it, "near") }
    private val queue = work.asCoroutineDispatcher()
    private var factory: PeerConnectionFactory? = null
    private val lines = mutableSetOf<Line>()

    /**
     * نگهبان شبکه کتابخانه خاموش است: او هات‌سپات خود گوشی را شبکه نمی‌شمارد و نشانی میزبان را پنهان می‌کند.
     */
    private fun ready() = factory ?: run {
        PeerConnectionFactory.initialize(PeerConnectionFactory.InitializationOptions.builder(activity.applicationContext).createInitializationOptions())
        PeerConnectionFactory.builder().setOptions(PeerConnectionFactory.Options().apply { disableNetworkMonitor = true; networkIgnoreMask = LOOPBACK }).createPeerConnectionFactory().also { factory = it }
    }

    private val net by lazy { activity.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager }

    /**
     * وای‌فای هات‌سپات انترنت ندارد و اندروید در این وقت همه چیز را از سیم‌کارت می‌فرستد؛ پس اپ تا پایان بازی به وای‌فای بسته می‌شود.
     * گوشی‌ای که خودش هات‌سپات است بسته نمی‌شود، وگرنه مهمان‌هایش را نمی‌بیند.
     */
    @Suppress("DEPRECATION")
    private fun hold() = runCatching {
        val all = net.allNetworks.mapNotNull { n -> net.getNetworkCapabilities(n)?.let { n to it } }
        val wifi = all.firstOrNull { (_, c) -> c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) && !c.hasTransport(NetworkCapabilities.TRANSPORT_VPN) }?.first
        val known = all.mapNotNull { (n, _) -> net.getLinkProperties(n)?.interfaceName }
        val hotspot = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty().any { i ->
            // خط‌های پنهان سیم‌کارت (IMS) هم نشانی خانگی دارند ولی پخش همگانی ندارند
            i.isUp && !i.isLoopback && !i.isPointToPoint && i.name !in known && !SIM.containsMatchIn(i.name) &&
                i.interfaceAddresses.any { it.broadcast != null && (it.address as? Inet4Address)?.isSiteLocalAddress == true }
        }
        net.bindProcessToNetwork(wifi.takeUnless { hotspot })
    }.onFailure { Log.w(TAG, "wifi", it) }

    override suspend fun line(news: LineNews): NearLine? = withContext(queue) {
        try {
            hold()
            Line(ready(), news).also { lines += it }
        } catch (e: Exception) {
            Log.w(TAG, "line", e)
            null
        } catch (e: UnsatisfiedLinkError) {
            Log.w(TAG, "no library for this phone", e)
            null
        }
    }

    private fun later(go: () -> Unit) { if (!work.isShutdown) work.execute { runCatching(go).onFailure { Log.w(TAG, "work", it) } } }

    private inner class Line(f: PeerConnectionFactory, private val news: LineNews) : NearLine, PeerConnection.Observer {
        private val done = CompletableDeferred<Unit>()
        private val pc = f.createPeerConnection(PeerConnection.RTCConfiguration(emptyList()).apply { sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN }, this) ?: error("no connection")
        private var words: DataChannel? = null
        private var closed = false
        @Volatile override var open = false
            private set
        @Volatile override var waiting = 0L
            private set

        override suspend fun offer(): String = withContext(queue) {
            live()
            channel(pc.createDataChannel("r", DataChannel.Init()))
            finish(create { pc.createOffer(it, MediaConstraints()) })
        }
        override suspend fun answer(offer: String): String = withContext(queue) {
            live()
            set { pc.setRemoteDescription(it, SessionDescription(SessionDescription.Type.OFFER, offer)) }
            live()
            finish(create { pc.createAnswer(it, MediaConstraints()) })
        }
        override suspend fun accept(answer: String) = withContext(queue) {
            live()
            set { pc.setRemoteDescription(it, SessionDescription(SessionDescription.Type.ANSWER, answer)) }
        }
        private suspend fun finish(sdp: SessionDescription): String {
            live()
            set { pc.setLocalDescription(it, sdp) }
            withTimeoutOrNull(4000) { done.await() }
            live()
            return pc.localDescription.description
        }
        /** کتابخانه پس از بسته شدن، اپ را می‌اندازد. */
        private fun live() = check(!closed) { "closed" }

        override fun candidate(line: String) = later { if (!closed) pc.addIceCandidate(IceCandidate("0", 0, line)) }
        override fun send(text: String) {
            val b = text.toByteArray()
            later {
                if (open) words?.let { it.send(DataChannel.Buffer(ByteBuffer.wrap(b), false)); waiting = it.bufferedAmount() }
            }
        }
        override fun close() { open = false; later(::end) }
        fun end() {
            if (closed) return
            closed = true
            open = false
            lines -= this
            words?.unregisterObserver()
            words?.dispose()
            pc.dispose()
        }

        private fun channel(c: DataChannel) {
            words = c
            c.registerObserver(object : DataChannel.Observer {
                override fun onBufferedAmountChange(before: Long) { later { if (!closed) waiting = c.bufferedAmount() } }
                override fun onStateChange() { later { if (!closed) state(c) } }
                override fun onMessage(b: DataChannel.Buffer) { news.message(ByteArray(b.data.remaining()).also { b.data.get(it) }.decodeToString()) }
            })
            state(c)
        }
        private fun state(c: DataChannel) {
            val now = c.state() == DataChannel.State.OPEN
            if (now && !open) { open = true; news.open() } else open = now
        }

        /* از نخ کتابخانه می‌آید */
        override fun onIceGatheringChange(now: PeerConnection.IceGatheringState) { if (now == PeerConnection.IceGatheringState.COMPLETE) done.complete(Unit) }
        override fun onDataChannel(c: DataChannel) = later { if (!closed) channel(c) }
        override fun onIceCandidate(c: IceCandidate) {}
        override fun onSignalingChange(now: PeerConnection.SignalingState?) {}
        override fun onIceConnectionChange(now: PeerConnection.IceConnectionState?) {}
        override fun onIceConnectionReceivingChange(on: Boolean) {}
        override fun onIceCandidatesRemoved(all: Array<out IceCandidate>?) {}
        override fun onAddStream(s: MediaStream?) {}
        override fun onRemoveStream(s: MediaStream?) {}
        override fun onRenegotiationNeeded() {}
    }

    private suspend fun create(go: (SdpObserver) -> Unit): SessionDescription = suspendCancellableCoroutine { c ->
        go(object : Sdp() {
            override fun onCreateSuccess(sdp: SessionDescription) = c.resume(sdp)
            override fun onCreateFailure(why: String?) = c.resumeWithException(IllegalStateException(why))
        })
    }
    private suspend fun set(go: (SdpObserver) -> Unit): Unit = suspendCancellableCoroutine { c ->
        go(object : Sdp() {
            override fun onSetSuccess() = c.resume(Unit)
            override fun onSetFailure(why: String?) = c.resumeWithException(IllegalStateException(why))
        })
    }
    private abstract class Sdp : SdpObserver {
        override fun onCreateSuccess(sdp: SessionDescription) {}
        override fun onSetSuccess() {}
        override fun onCreateFailure(why: String?) {}
        override fun onSetFailure(why: String?) {}
    }

    override suspend fun small(picture: ByteArray): String? = withContext(Dispatchers.Default) {
        val p = BitmapFactory.decodeByteArray(picture, 0, picture.size) ?: return@withContext null
        val out = Bitmap.createBitmap(120, 120, Bitmap.Config.ARGB_8888)
        val k = 120f / minOf(p.width, p.height)
        android.graphics.Canvas(out).drawBitmap(p, Matrix().apply { postTranslate(-p.width / 2f, -p.height / 2f); postScale(k, k); postTranslate(60f, 60f) }, Paint(Paint.FILTER_BITMAP_FLAG))
        val bytes = ByteArrayOutputStream().also { out.compress(Bitmap.CompressFormat.JPEG, 80, it) }.toByteArray()
        "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    /** اپ دوباره از هر شبکه‌ای که انترنت دارد کار می‌گیرد. */
    override fun rest() = later {
        if (factory == null) return@later
        lines.toList().forEach { it.end() }
        factory?.dispose()
        factory = null
        net.bindProcessToNetwork(null)
    }

    /** صفحه اپ بسته شد: نخ هم. */
    fun end() {
        rest()
        work.shutdown()
    }

    companion object {
        private const val TAG = "RamjiNear"
        /** ADAPTER_TYPE_LOOPBACK در کتابخانه؛ در جاوا خودش کنار گذاشته نمی‌شود. */
        private const val LOOPBACK = 1 shl 4
        private val SIM = Regex("rmnet|ccmni|pdp|seth|wwan|dummy|tun")
        private val HINTS = mapOf(DecodeHintType.TRY_HARDER to true)

        /** کد QR در مربع میانه یک تصویر دوربین؛ null یعنی نیست. */
        internal fun read(frame: ImageProxy): String? {
            val y = frame.planes[0]
            val bytes = ByteArray(y.buffer.remaining()).also { y.buffer.get(it) }
            return read(bytes, y.rowStride, frame.width, frame.height)
        }

        internal fun read(light: ByteArray, stride: Int, width: Int, height: Int): String? {
            val side = minOf(width, height)
            // سطر آخر شاید تا پایان پهنا نیامده باشد
            val all = if (light.size >= stride * height) light else light.copyOf(stride * height)
            val source = PlanarYUVLuminanceSource(all, stride, height, (width - side) / 2, (height - side) / 2, side, side, false)
            return try { QRCodeReader().decode(BinaryBitmap(HybridBinarizer(source)), HINTS).text } catch (e: ReaderException) { null }
        }
    }
}
