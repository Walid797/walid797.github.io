package net.hoshmand.ramji

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecordingConfiguration
import android.media.AudioTrack
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.Executors
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.webrtc.DataChannel
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.MediaStreamTrack
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RtpReceiver
import org.webrtc.RtpTransceiver
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import org.webrtc.audio.JavaAudioDeviceModule
import org.webrtc.AudioSource as MicSource
import org.webrtc.AudioTrack as MicTrack

/**
 * گپ صوتی در اندروید با WebRTC. یک میکروفون هر دو راه را می‌رساند: اتصال‌های مستقیم و راه پشتیبان.
 * کتابخانه تنها وقتی خوانده می‌شود که سر میز آدم دیگری باشد. همه کارهایش در یک نخ جداست تا بازی نلرزد.
 */
class PhoneVoice(private val activity: ComponentActivity) : VoiceGear {
    private val work = Executors.newSingleThreadExecutor { Thread(it, "voice") }
    private val line = work.asCoroutineDispatcher()
    private val main = Handler(Looper.getMainLooper())
    private val audio by lazy { activity.getSystemService(Context.AUDIO_SERVICE) as AudioManager }

    private var asked: CompletableDeferred<Boolean>? = null
    private val ask = activity.registerForActivityResult(ActivityResultContracts.RequestPermission()) { asked?.complete(it) }

    override suspend fun allow(): Boolean {
        if (activity.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) return true
        val answer = CompletableDeferred<Boolean>()
        asked = answer
        ask.launch(Manifest.permission.RECORD_AUDIO)
        return answer.await()
    }

    /* ---------- کتابخانه؛ تنها در نخ voice ---------- */
    private var device: JavaAudioDeviceModule? = null
    private var factory: PeerConnectionFactory? = null
    private var source: MicSource? = null
    private var mic: MicTrack? = null
    private val peers = mutableSetOf<Line>()

    @Volatile private var heard: ((ShortArray, Int) -> Unit)? = null
    @Volatile private var lost: (() -> Unit)? = null
    /** دکمه روشن است: کتابخانه میکروفون را باز کند. */
    @Volatile private var wanted = false

    private fun ready(): PeerConnectionFactory = factory ?: run {
        PeerConnectionFactory.initialize(PeerConnectionFactory.InitializationOptions.builder(activity.applicationContext).createInitializationOptions())
        val module = JavaAudioDeviceModule.builder(activity.applicationContext)
            .setAudioAttributes(SPEECH)
            // تا دکمه خاموش است میکروفون باز نیست و نخ ضبط تنها خاموشی می‌دهد، هر ۱۰ هزارم ثانیه یک تکه
            .setAudioBufferCallback { _, _, _, _, _, at -> if (!wanted) Thread.sleep(10); at }
            .setSamplesReadyCallback { x ->
                val go = heard?.takeIf { wanted } ?: return@setSamplesReadyCallback
                val all = ByteBuffer.wrap(x.data).order(ByteOrder.nativeOrder()).asShortBuffer()
                val step = x.channelCount.coerceAtLeast(1)
                go(ShortArray(all.remaining() / step) { all.get(it * step) }, x.sampleRate)
            }
            .setAudioRecordErrorCallback(object : JavaAudioDeviceModule.AudioRecordErrorCallback {
                override fun onWebRtcAudioRecordInitError(why: String?) = failed(why)
                override fun onWebRtcAudioRecordStartError(code: JavaAudioDeviceModule.AudioRecordStartErrorCode?, why: String?) = failed(why)
                override fun onWebRtcAudioRecordError(why: String?) = failed(why)
            })
            .createAudioDeviceModule()
        device = module
        PeerConnectionFactory.builder().setAudioDeviceModule(module).createPeerConnectionFactory().also {
            factory = it
            // کتابخانه با نخستین اتصال خودش میکروفون را باز می‌کند. پیش از گرفتن اجازه این کار ناکام می‌ماند و پس از آن هم
            // دیگر باز نمی‌شود؛ با اجازه هم میکروفون بی‌دکمه روشن می‌ماند. پس از آغاز خاموش است و تنها دکمه بازش می‌کند
            module.setAudioRecordEnabled(false)
            module.requestStartRecording()
        }
    }

    private fun failed(why: String?) {
        Log.w("RamjiVoice", "microphone: $why")
        wanted = false
        lost?.invoke()
    }

    override suspend fun open(heard: (ShortArray, Int) -> Unit, lost: () -> Unit): Boolean = withContext(line) {
        try {
            val f = ready()
            if (mic == null) {
                val from = f.createAudioSource(MediaConstraints().apply {
                    for (k in listOf("googEchoCancellation", "googNoiseSuppression", "googAutoGainControl", "googHighpassFilter")) mandatory += MediaConstraints.KeyValuePair(k, "true")
                })
                source = from
                mic = f.createAudioTrack("mic", from)
            }
            this@PhoneVoice.heard = heard
            route(true)
            // از همین دم ضبط می‌کند، حتی اگر هیچ اتصال مستقیمی نباشد
            wanted = true
            device!!.setAudioRecordEnabled(true)
            for (n in 1..20) {
                if (!wanted || recording()) break
                delay(100)
            }
            if (wanted) {
                this@PhoneVoice.lost = lost
                watch(true)
                return@withContext true
            }
        } catch (e: Exception) {
            Log.w("RamjiVoice", "open", e)
        } catch (e: UnsatisfiedLinkError) {
            Log.w("RamjiVoice", "open", e)
        }
        stop()
        false
    }

    /** میکروفون راستی باز شده است. */
    private fun recording() = audio.activeRecordingConfigurations.any { it.clientAudioSource == MediaRecorder.AudioSource.VOICE_COMMUNICATION }

    override fun shut() { later { stop() } }

    private fun stop() {
        lost = null
        heard = null
        watch(false)
        wanted = false
        device?.setAudioRecordEnabled(false)
        route(false)
    }

    private fun later(go: () -> Unit) { if (!work.isShutdown) work.execute { runCatching(go).onFailure { Log.w("RamjiVoice", "work", it) } } }

    /* ---------- بلندگو و گوشکی ---------- */
    private var routed = false
    private var modeBefore = AudioManager.MODE_NORMAL

    /** بی گوشکی، گوشی در حالت گفتگو می‌رود تا صدای بلندگو دوباره به میکروفون نرود. با گوشکی به چیزی دست نمی‌خورد. */
    @Suppress("DEPRECATION")
    private fun route(on: Boolean) {
        if (on == routed) return
        if (on) {
            if (audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any { it.type in EARS }) return
            modeBefore = audio.mode
            audio.mode = AudioManager.MODE_IN_COMMUNICATION
            if (Build.VERSION.SDK_INT >= 31) audio.availableCommunicationDevices.find { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }?.let(audio::setCommunicationDevice)
            else audio.isSpeakerphoneOn = true
        } else {
            if (Build.VERSION.SDK_INT >= 31) audio.clearCommunicationDevice() else audio.isSpeakerphoneOn = false
            audio.mode = modeBefore
        }
        routed = on
    }

    private var watching = false
    private val plugged = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(added: Array<out AudioDeviceInfo>) = again()
        override fun onAudioDevicesRemoved(removed: Array<out AudioDeviceInfo>) = again()
        private fun again() = later {
            if (heard == null) return@later
            val ears = audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any { it.type in EARS }
            if (ears == routed) route(!ears)
        }
    }
    /** زنگ تلفن یا اپ دیگری میکروفون را گرفته: دکمه راست بگوید. */
    private val taken: Any? = if (Build.VERSION.SDK_INT >= 29) object : AudioManager.AudioRecordingCallback() {
        override fun onRecordingConfigChanged(all: List<AudioRecordingConfiguration>) {
            if (Build.VERSION.SDK_INT >= 29 && all.any { it.clientAudioSource == MediaRecorder.AudioSource.VOICE_COMMUNICATION && it.isClientSilenced }) lost?.invoke()
        }
    } else null

    private fun watch(on: Boolean) {
        if (on == watching) return
        watching = on
        if (on) audio.registerAudioDeviceCallback(plugged, main) else audio.unregisterAudioDeviceCallback(plugged)
        if (Build.VERSION.SDK_INT >= 29) (taken as AudioManager.AudioRecordingCallback).let { if (on) audio.registerAudioRecordingCallback(it, main) else audio.unregisterAudioRecordingCallback(it) }
    }

    /* ---------- راه پشتیبان: پخش تکه‌ها ---------- */
    private class Voice1(val track: AudioTrack, val thread: java.util.concurrent.ExecutorService)
    private val voices = mutableMapOf<Int, Voice1>()

    override fun relay(speaker: Int, samples: ShortArray, wait: Int) {
        val v = voices.getOrPut(speaker) {
            val size = maxOf(AudioTrack.getMinBufferSize(RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT), RATE / 5 * 2)
            Voice1(
                AudioTrack(SPEECH, AudioFormat.Builder().setSampleRate(RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).setEncoding(AudioFormat.ENCODING_PCM_16BIT).build(), size, AudioTrack.MODE_STREAM, AudioManager.AUDIO_SESSION_ID_GENERATE)
                    .also { if (it.state == AudioTrack.STATE_INITIALIZED) it.play() },
                Executors.newSingleThreadExecutor { Thread(it, "voice$speaker") },
            )
        }
        v.thread.execute {
            if (v.track.state != AudioTrack.STATE_INITIALIZED) return@execute
            if (wait > 0) v.track.write(ShortArray(RATE / 1000 * wait), 0, RATE / 1000 * wait)
            v.track.write(samples, 0, samples.size)
        }
    }

    /* ---------- راه مستقیم ---------- */
    override suspend fun peer(servers: List<net.hoshmand.ramji.IceServer>, news: PeerNews): Peer? = withContext(line) {
        try {
            Line(ready(), servers, news).also { peers += it }
        } catch (e: Exception) {
            Log.w("RamjiVoice", "peer", e)
            null
        } catch (e: UnsatisfiedLinkError) {
            Log.w("RamjiVoice", "no library for this phone", e)
            null
        }
    }

    private inner class Line(f: PeerConnectionFactory, servers: List<net.hoshmand.ramji.IceServer>, private val news: PeerNews) : Peer, PeerConnection.Observer {
        private val gathering = Gathering(servers.any { it.turn })
        private val pc: PeerConnection = f.createPeerConnection(
            PeerConnection.RTCConfiguration(servers.map { PeerConnection.IceServer.builder(it.urls).setUsername(it.user).setPassword(it.key).createIceServer() }).apply {
                sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
            },
            this,
        ) ?: error("no connection")
        private var voice: RtpTransceiver? = null
        private var words: DataChannel? = null
        private var far: MediaStreamTrack? = null
        private var talking = false
        private var hearing = false
        private var closed = false
        @Volatile override var open = false
            private set

        override suspend fun offer(): String = withContext(line) {
            live()
            channel(pc.createDataChannel("g", DataChannel.Init()))
            voice = pc.addTransceiver(MediaStreamTrack.MediaType.MEDIA_TYPE_AUDIO, RtpTransceiver.RtpTransceiverInit(RtpTransceiver.RtpTransceiverDirection.SEND_RECV))
            feed()
            finish(create { pc.createOffer(it, MediaConstraints()) })
        }

        override suspend fun answer(offer: String): String = withContext(line) {
            live()
            set { pc.setRemoteDescription(it, SessionDescription(SessionDescription.Type.OFFER, offer)) }
            live()
            voice = pc.transceivers.first { it.mediaType == MediaStreamTrack.MediaType.MEDIA_TYPE_AUDIO }.also { it.direction = RtpTransceiver.RtpTransceiverDirection.SEND_RECV }
            feed()
            finish(create { pc.createAnswer(it, MediaConstraints()) }).also { slim() }
        }

        override suspend fun accept(answer: String) = withContext(line) {
            live()
            set { pc.setRemoteDescription(it, SessionDescription(SessionDescription.Type.ANSWER, answer)) }
            live()
            slim()
        }

        private suspend fun finish(sdp: SessionDescription): String {
            live()
            set { pc.setLocalDescription(it, sdp) }
            gathering.wait()
            live()
            return pc.localDescription.description
        }

        /** پس از هر انتظار: شاید در این میان بسته شده باشد، و کتابخانه پس از بسته شدن اپ را می‌اندازد. */
        private fun live() = check(!closed) { "closed" }

        /** ۲۴ کیلوبیت، مثل سایت. */
        private fun slim() {
            val sender = voice?.sender ?: return
            runCatching {
                val p = sender.parameters
                p.encodings.firstOrNull()?.maxBitrateBps = 24_000
                sender.parameters = p
            }
        }

        private fun feed() { if (!closed) voice?.sender?.setTrack(if (talking) mic else null, false) }
        override fun talk(on: Boolean) = later { talking = on; feed() }
        override fun hear(on: Boolean) = later { hearing = on; if (!closed) far?.setEnabled(on) }
        override fun send(text: String) = later { if (open) words?.send(DataChannel.Buffer(ByteBuffer.wrap(text.toByteArray()), false)) }
        override fun close() = later(::end)

        fun end() {
            if (closed) return
            closed = true
            open = false
            peers -= this
            words?.unregisterObserver()
            words?.dispose()
            pc.dispose()
        }

        private fun channel(c: DataChannel) {
            words = c
            c.registerObserver(object : DataChannel.Observer {
                override fun onBufferedAmountChange(before: Long) {}
                override fun onStateChange() { later { if (!closed) open = c.state() == DataChannel.State.OPEN } }
                override fun onMessage(b: DataChannel.Buffer) { news.message(ByteArray(b.data.remaining()).also { b.data.get(it) }.decodeToString()) }
            })
            open = c.state() == DataChannel.State.OPEN
        }

        /* از نخ کتابخانه می‌آید */
        override fun onConnectionChange(now: PeerConnection.PeerConnectionState) = when (now) {
            PeerConnection.PeerConnectionState.CONNECTED -> news.state(Link.UP)
            PeerConnection.PeerConnectionState.DISCONNECTED -> news.state(Link.SHAKY)
            PeerConnection.PeerConnectionState.FAILED -> news.state(Link.FAILED)
            else -> Unit
        }
        override fun onIceCandidate(c: IceCandidate) = gathering.candidate(c.sdp)
        override fun onIceGatheringChange(now: PeerConnection.IceGatheringState) { if (now == PeerConnection.IceGatheringState.COMPLETE) gathering.done() }
        override fun onDataChannel(c: DataChannel) = later { if (!closed) channel(c) }
        override fun onTrack(t: RtpTransceiver) = later { if (!closed) far = t.receiver.track()?.also { it.setEnabled(hearing) } }
        override fun onSignalingChange(now: PeerConnection.SignalingState?) {}
        override fun onIceConnectionChange(now: PeerConnection.IceConnectionState?) {}
        override fun onIceConnectionReceivingChange(on: Boolean) {}
        override fun onIceCandidatesRemoved(all: Array<out IceCandidate>?) {}
        override fun onAddStream(s: MediaStream?) {}
        override fun onRemoveStream(s: MediaStream?) {}
        override fun onRenegotiationNeeded() {}
        override fun onAddTrack(r: RtpReceiver?, s: Array<out MediaStream>?) {}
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

    override fun close() {
        val old = voices.values.toList()
        voices.clear()
        for (v in old) {
            v.track.pause()
            v.track.flush()
            v.thread.execute { v.track.release() }
            v.thread.shutdown()
        }
        later {
            stop()
            peers.toList().forEach { it.end() }
            device?.requestStopRecording()
            mic?.dispose()
            source?.dispose()
            factory?.dispose()
            device?.release()
            mic = null; source = null; factory = null; device = null
        }
    }

    /** صفحه اپ بسته شد: نخ هم. */
    fun end() {
        close()
        work.shutdown()
    }

    private companion object {
        const val RATE = 8000
        val SPEECH: AudioAttributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
        val EARS = setOf(
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_USB_HEADSET,
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLUETOOTH_SCO, AudioDeviceInfo.TYPE_BLE_HEADSET, AudioDeviceInfo.TYPE_HEARING_AID,
        )
    }
}
