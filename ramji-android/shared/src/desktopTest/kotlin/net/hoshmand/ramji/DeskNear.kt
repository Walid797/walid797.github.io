package net.hoshmand.ramji

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.google.zxing.qrcode.encoder.Encoder
import dev.onvoid.webrtc.CreateSessionDescriptionObserver
import dev.onvoid.webrtc.PeerConnectionFactory
import dev.onvoid.webrtc.PeerConnectionObserver
import dev.onvoid.webrtc.RTCAnswerOptions
import dev.onvoid.webrtc.RTCConfiguration
import dev.onvoid.webrtc.RTCDataChannel
import dev.onvoid.webrtc.RTCDataChannelBuffer
import dev.onvoid.webrtc.RTCDataChannelInit
import dev.onvoid.webrtc.RTCDataChannelObserver
import dev.onvoid.webrtc.RTCDataChannelState
import dev.onvoid.webrtc.RTCIceCandidate
import dev.onvoid.webrtc.RTCIceGatheringState
import dev.onvoid.webrtc.RTCOfferOptions
import dev.onvoid.webrtc.RTCPeerConnection
import dev.onvoid.webrtc.RTCSdpType
import dev.onvoid.webrtc.RTCSessionDescription
import dev.onvoid.webrtc.SetSessionDescriptionObserver
import dev.onvoid.webrtc.media.audio.HeadlessAudioDeviceModule
import java.nio.ByteBuffer
import java.util.concurrent.Executors
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** اتصال واقعی WebRTC در آزمون. به جای دوربین، آزمون متن کد را می‌دهد. */
internal class DeskNear(private val cameras: List<Lens> = listOf(Lens("0", LensKind.BACK)), var granted: Boolean = true) : NearGear {
    private val line = Executors.newSingleThreadExecutor { Thread(it, "near").apply { isDaemon = true } }
    private val on = line.asCoroutineDispatcher()
    private val factory by lazy { PeerConnectionFactory(HeadlessAudioDeviceModule()) }
    private val lines = java.util.concurrent.ConcurrentLinkedQueue<Line>()
    var broken = setOf<String>()

    /** اتصال‌ها ناگهان می‌میرد، بی خداحافظی. */
    fun cut(count: Int = Int.MAX_VALUE, spares: Boolean = false) = lines.filter { it.open || spares }.take(count).forEach { it.close() }
    val opened get() = lines.count { it.open }

    override suspend fun allow() = granted
    override fun code(text: String) = Encoder.encode(text, ErrorCorrectionLevel.L).matrix.let { m -> List(m.height) { y -> BooleanArray(m.width) { x -> m[x, y].toInt() == 1 } } }
    override suspend fun small(picture: ByteArray): String? = "data:image/jpeg;base64," + java.util.Base64.getEncoder().encodeToString(picture)
    override fun rest() {}
    @Composable override fun Camera(lens: String, modifier: Modifier, eye: CameraNews) {
        LaunchedEffect(lens) { if (lens in broken) eye.failed(lens) else eye.ready(lens.ifEmpty { cameras[0].id }, cameras) }
        Box(modifier.background(Color(0xFF5A6A6D)))
    }

    override suspend fun line(news: LineNews): NearLine? = withContext(on) { Line(news).also { lines += it } }

    private inner class Line(private val news: LineNews) : NearLine, PeerConnectionObserver {
        private val done = CompletableDeferred<Unit>()
        private val pc: RTCPeerConnection = factory.createPeerConnection(RTCConfiguration(), this)
        private var words: RTCDataChannel? = null
        @Volatile private var closed = false
        override val open get() = !closed && words?.state == RTCDataChannelState.OPEN
        override val waiting get() = words?.bufferedAmount ?: 0

        override suspend fun offer() = withContext(on) { channel(pc.createDataChannel("r", RTCDataChannelInit())); finish(make { pc.createOffer(RTCOfferOptions(), it) }) }
        override suspend fun answer(offer: String) = withContext(on) {
            set { pc.setRemoteDescription(RTCSessionDescription(RTCSdpType.OFFER, offer), it) }
            finish(make { pc.createAnswer(RTCAnswerOptions(), it) })
        }
        override suspend fun accept(answer: String) = withContext(on) { set { pc.setRemoteDescription(RTCSessionDescription(RTCSdpType.ANSWER, answer), it) } }
        private suspend fun finish(d: RTCSessionDescription): String {
            set { pc.setLocalDescription(d, it) }
            withTimeoutOrNull(4000) { done.await() }
            return pc.localDescription.sdp
        }
        override fun candidate(line: String) = this@DeskNear.line.execute { if (!closed) pc.addIceCandidate(RTCIceCandidate("0", 0, line)) }
        override fun send(text: String) = line.execute { if (open) words?.send(RTCDataChannelBuffer(ByteBuffer.wrap(text.toByteArray()), false)) }
        override fun close() { line.execute { if (!closed) { closed = true; pc.close() } } }
        private fun channel(c: RTCDataChannel) {
            words = c
            c.registerObserver(object : RTCDataChannelObserver {
                override fun onBufferedAmountChange(before: Long) {}
                override fun onStateChange() { if (c.state == RTCDataChannelState.OPEN) news.open() }
                override fun onMessage(b: RTCDataChannelBuffer) = news.message(ByteArray(b.data.remaining()).also { b.data.get(it) }.decodeToString())
            })
            if (c.state == RTCDataChannelState.OPEN) news.open()
        }
        override fun onIceCandidate(c: RTCIceCandidate) {}
        override fun onIceGatheringChange(now: RTCIceGatheringState) { if (now == RTCIceGatheringState.COMPLETE) done.complete(Unit) }
        override fun onDataChannel(c: RTCDataChannel) = channel(c)
    }

    private suspend fun make(go: (CreateSessionDescriptionObserver) -> Unit): RTCSessionDescription = suspendCancellableCoroutine { c ->
        go(object : CreateSessionDescriptionObserver {
            override fun onSuccess(d: RTCSessionDescription) = c.resume(d)
            override fun onFailure(why: String?) = c.resumeWithException(IllegalStateException(why))
        })
    }
    private suspend fun set(go: (SetSessionDescriptionObserver) -> Unit): Unit = suspendCancellableCoroutine { c ->
        go(object : SetSessionDescriptionObserver {
            override fun onSuccess() = c.resume(Unit)
            override fun onFailure(why: String?) = c.resumeWithException(IllegalStateException(why))
        })
    }
}
