package net.hoshmand.ramji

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
import dev.onvoid.webrtc.RTCIceServer
import dev.onvoid.webrtc.RTCOfferOptions
import dev.onvoid.webrtc.RTCPeerConnection
import dev.onvoid.webrtc.RTCPeerConnectionState
import dev.onvoid.webrtc.RTCRtpTransceiver
import dev.onvoid.webrtc.RTCRtpTransceiverDirection
import dev.onvoid.webrtc.RTCRtpTransceiverInit
import dev.onvoid.webrtc.RTCSdpType
import dev.onvoid.webrtc.RTCSessionDescription
import dev.onvoid.webrtc.SetSessionDescriptionObserver
import dev.onvoid.webrtc.media.MediaType
import dev.onvoid.webrtc.media.audio.AudioTrack
import dev.onvoid.webrtc.media.audio.CustomAudioSource
import dev.onvoid.webrtc.media.audio.HeadlessAudioDeviceModule
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.concurrent.thread
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/** گپ صوتی در آزمون، با WebRTC واقعی: میکروفونش یک آهنگ ثابت [hz] است و می‌شمارد چه آهنگ‌هایی شنیده است. */
internal class DeskVoice(private val hz: Int, private val granted: Boolean = true, private val straight: Boolean = true) : VoiceGear {
    private val line = Executors.newSingleThreadExecutor { Thread(it, "voice").apply { isDaemon = true } }
    private val on = line.asCoroutineDispatcher()
    private val factory by lazy { PeerConnectionFactory(HeadlessAudioDeviceModule().apply { initPlayout(); startPlayout() }) }
    private val source by lazy { CustomAudioSource() }
    private val mic by lazy { factory.createAudioTrack("mic", source) }
    val direct = ConcurrentHashMap<Int, Int>()
    val relayed = ConcurrentHashMap<Int, Int>()
    val messages = java.util.concurrent.atomic.AtomicInteger()
    @Volatile private var running = false
    @Volatile var lost: (() -> Unit)? = null

    override suspend fun allow() = granted

    override suspend fun open(heard: (ShortArray, Int) -> Unit, lost: () -> Unit): Boolean {
        this.lost = lost
        running = true
        thread(isDaemon = true) {
            var at = 0L
            var next = System.nanoTime()
            while (running) {
                val x = ShortArray(480) { (14000 * sin(2 * PI * hz * (at++ % 48000) / 48000)).toInt().toShort() }
                heard(x, 48000)
                if (straight) source.pushAudio(ByteArray(960).also { ByteBuffer.wrap(it).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(x) }, 16, 48000, 1, 480)
                next += 10_000_000
                Thread.sleep(maxOf(0, (next - System.nanoTime()) / 1_000_000))
            }
        }
        return true
    }

    override fun shut() { running = false; lost = null }
    override fun relay(speaker: Int, samples: ShortArray, wait: Int) = count(relayed, samples, 8000)
    override fun close() { running = false }

    private fun count(into: ConcurrentHashMap<Int, Int>, x: ShortArray, rate: Int) {
        fun power(f: Int): Double {
            var a = 0.0
            var b = 0.0
            for (i in x.indices) { a += x[i] * cos(2 * PI * f * i / rate); b += x[i] * sin(2 * PI * f * i / rate) }
            return hypot(a, b) * 2 / x.size
        }
        val best = listOf(500, 800, 1100, 1700).maxBy(::power)
        if (power(best) > 700) into.merge(best, 1, Int::plus)
    }

    override suspend fun peer(servers: List<IceServer>, news: PeerNews): Peer? = if (straight) withContext(on) { Line(servers, news) } else null

    private inner class Line(servers: List<IceServer>, private val news: PeerNews) : Peer, PeerConnectionObserver {
        private val gathering = Gathering(servers.any { it.turn })
        private val pc: RTCPeerConnection = factory.createPeerConnection(RTCConfiguration().apply { iceServers = servers.map { s -> RTCIceServer().apply { urls = s.urls; username = s.user; password = s.key } } }, this)
        private var voice: RTCRtpTransceiver? = null
        private var words: RTCDataChannel? = null
        private var talking = false
        @Volatile private var hearing = false
        private var closed = false
        override val open get() = !closed && words?.state == RTCDataChannelState.OPEN

        override suspend fun offer() = withContext(on) {
            channel(pc.createDataChannel("g", RTCDataChannelInit()))
            voice = pc.addTransceiver(MediaType.AUDIO, RTCRtpTransceiverInit().apply { direction = RTCRtpTransceiverDirection.SEND_RECV })
            feed()
            finish(make { pc.createOffer(RTCOfferOptions(), it) })
        }
        override suspend fun answer(offer: String) = withContext(on) {
            set { pc.setRemoteDescription(RTCSessionDescription(RTCSdpType.OFFER, offer), it) }
            voice = pc.transceivers.first().also { it.direction = RTCRtpTransceiverDirection.SEND_RECV }
            feed()
            finish(make { pc.createAnswer(RTCAnswerOptions(), it) })
        }
        override suspend fun accept(answer: String) = withContext(on) { set { pc.setRemoteDescription(RTCSessionDescription(RTCSdpType.ANSWER, answer), it) } }
        private suspend fun finish(d: RTCSessionDescription): String {
            set { pc.setLocalDescription(d, it) }
            gathering.wait()
            return pc.localDescription.sdp
        }
        private fun feed() { if (!closed) voice?.sender?.replaceTrack(if (talking) mic else null) }
        override fun talk(on: Boolean) = line.execute { talking = on; feed() }
        override fun hear(on: Boolean) { hearing = on }
        override fun send(text: String) = line.execute { if (open) words?.send(RTCDataChannelBuffer(ByteBuffer.wrap(text.toByteArray()), false)) }
        override fun close() = line.execute { if (!closed) { closed = true; pc.close() } }
        private fun channel(c: RTCDataChannel) {
            words = c
            c.registerObserver(object : RTCDataChannelObserver {
                override fun onBufferedAmountChange(before: Long) {}
                override fun onStateChange() {}
                override fun onMessage(b: RTCDataChannelBuffer) { messages.incrementAndGet(); news.message(ByteArray(b.data.remaining()).also { b.data.get(it) }.decodeToString()) }
            })
        }
        override fun onIceCandidate(c: RTCIceCandidate) = gathering.candidate(c.sdp)
        override fun onIceGatheringChange(now: RTCIceGatheringState) { if (now == RTCIceGatheringState.COMPLETE) gathering.done() }
        override fun onDataChannel(c: RTCDataChannel) = channel(c)
        override fun onTrack(t: RTCRtpTransceiver) {
            (t.receiver.track as? AudioTrack)?.addSink { data, _, rate, channels, _ ->
                if (hearing) {
                    val all = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                    count(direct, ShortArray(all.remaining() / channels) { all.get(it * channels) }, rate)
                }
            }
        }
        override fun onConnectionChange(now: RTCPeerConnectionState) = when (now) {
            RTCPeerConnectionState.CONNECTED -> news.state(Link.UP)
            RTCPeerConnectionState.DISCONNECTED -> news.state(Link.SHAKY)
            RTCPeerConnectionState.FAILED -> news.state(Link.FAILED)
            else -> Unit
        }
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
