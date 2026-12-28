package com.example.core

import android.content.Context
import android.media.AudioManager
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import livekit.org.webrtc.AudioSource
import livekit.org.webrtc.AudioTrack
import livekit.org.webrtc.Camera2Enumerator
import livekit.org.webrtc.CameraVideoCapturer
import livekit.org.webrtc.DataChannel
import livekit.org.webrtc.DefaultVideoDecoderFactory
import livekit.org.webrtc.DefaultVideoEncoderFactory
import livekit.org.webrtc.EglBase
import livekit.org.webrtc.IceCandidate
import livekit.org.webrtc.MediaConstraints
import livekit.org.webrtc.MediaStream
import livekit.org.webrtc.PeerConnection
import livekit.org.webrtc.PeerConnectionFactory
import livekit.org.webrtc.RtpReceiver
import livekit.org.webrtc.RtpTransceiver
import livekit.org.webrtc.SdpObserver
import livekit.org.webrtc.SessionDescription
import livekit.org.webrtc.SurfaceTextureHelper
import livekit.org.webrtc.VideoSource
import livekit.org.webrtc.VideoTrack
import org.json.JSONObject

private const val WEBRTC_TAG = "WebRtcCallManager"

enum class WebRtcConnState {
    IDLE,
    RINGING,
    CONNECTING,
    CONNECTED,
    RECONNECTING,
    FAILED,
    ENDED
}

data class IceServerConfig(
    val urls: String,
    val username: String = "",
    val credential: String = ""
)

data class WebRtcCallUiState(
    val connectionState: WebRtcConnState = WebRtcConnState.IDLE,
    val micEnabled: Boolean = true,
    val cameraEnabled: Boolean = false,
    val speakerEnabled: Boolean = false,
    val isFrontCamera: Boolean = true,
    val remoteMicEnabled: Boolean = true,
    val remoteCameraEnabled: Boolean = false,
    val localVideoTrack: VideoTrack? = null,
    val remoteVideoTrack: VideoTrack? = null,
    val callDurationSec: Long = 0L,
    val engineLabel: String = "WebRTC",
    val errorMessage: String? = null
)

class WebRtcCallManager(
    context: Context,
    private val onSendSignal: (callId: String, action: String, payload: JSONObject) -> Unit
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private var previousAudioMode: Int = audioManager?.mode ?: AudioManager.MODE_NORMAL
    private var previousSpeaker: Boolean = false

    val eglBase: EglBase by lazy { EglBase.create() }
    private var factory: PeerConnectionFactory? = null
    private var peerConnection: PeerConnection? = null
    private var audioSource: AudioSource? = null
    private var localAudioTrack: AudioTrack? = null
    private var videoSource: VideoSource? = null
    private var localVideoTrack: VideoTrack? = null
    private var videoCapturer: CameraVideoCapturer? = null
    private var surfaceTextureHelper: SurfaceTextureHelper? = null

    private var currentCallId: String? = null
    private var isRemoteDescriptionSet = false
    private val pendingIceCandidates = mutableListOf<IceCandidate>()
    private var timerJob: Job? = null

    private val _state = MutableStateFlow(WebRtcCallUiState())
    val state: StateFlow<WebRtcCallUiState> = _state.asStateFlow()

    private fun ensureFactory(): PeerConnectionFactory {
        factory?.let { return it }
        PeerConnectionFactory.initialize(
            PeerConnectionFactory.InitializationOptions.builder(appContext)
                .setEnableInternalTracer(false)
                .createInitializationOptions()
        )
        val created = PeerConnectionFactory.builder()
            .setVideoEncoderFactory(DefaultVideoEncoderFactory(eglBase.eglBaseContext, true, true))
            .setVideoDecoderFactory(DefaultVideoDecoderFactory(eglBase.eglBaseContext))
            .createPeerConnectionFactory()
        factory = created
        return created
    }

    fun startSession(
        callId: String,
        isCaller: Boolean,
        enableVideo: Boolean,
        iceServers: List<IceServerConfig>
    ) {
        if (currentCallId == callId && peerConnection != null) return
        stopSession(sendEnd = false)

        currentCallId = callId
        isRemoteDescriptionSet = false
        pendingIceCandidates.clear()
        configureAudioRouting(speakerOn = enableVideo)

        _state.value = WebRtcCallUiState(
            connectionState = if (isCaller) WebRtcConnState.RINGING else WebRtcConnState.CONNECTING,
            micEnabled = true,
            cameraEnabled = enableVideo,
            speakerEnabled = enableVideo,
            engineLabel = "WebRTC P2P"
        )

        runCatching {
            val pcf = ensureFactory()
            val rtcServers = iceServers.ifEmpty {
                listOf(
                    IceServerConfig("stun:stun.l.google.com:19302"),
                    IceServerConfig("stun:stun1.l.google.com:19302")
                )
            }.map { cfg ->
                val b = PeerConnection.IceServer.builder(cfg.urls)
                if (cfg.username.isNotBlank()) b.setUsername(cfg.username)
                if (cfg.credential.isNotBlank()) b.setPassword(cfg.credential)
                b.createIceServer()
            }

            val rtcConfig = PeerConnection.RTCConfiguration(rtcServers).apply {
                sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
                continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
            }

            val pc = pcf.createPeerConnection(rtcConfig, object : PeerConnection.Observer {
                override fun onSignalingChange(newState: PeerConnection.SignalingState?) = Unit

                override fun onIceConnectionChange(newState: PeerConnection.IceConnectionState?) {
                    when (newState) {
                        PeerConnection.IceConnectionState.CONNECTED,
                        PeerConnection.IceConnectionState.COMPLETED -> {
                            _state.update { it.copy(connectionState = WebRtcConnState.CONNECTED, errorMessage = null) }
                            startTimer()
                        }
                        PeerConnection.IceConnectionState.DISCONNECTED -> {
                            _state.update { it.copy(connectionState = WebRtcConnState.RECONNECTING) }
                        }
                        PeerConnection.IceConnectionState.FAILED -> {
                            _state.update {
                                it.copy(
                                    connectionState = WebRtcConnState.FAILED,
                                    errorMessage = "تعذّر إنشاء مسار الاتصال المباشر WebRTC، تحقق من الشبكة."
                                )
                            }
                        }
                        PeerConnection.IceConnectionState.CLOSED -> {
                            _state.update { it.copy(connectionState = WebRtcConnState.ENDED) }
                        }
                        else -> Unit
                    }
                }

                override fun onIceConnectionReceivingChange(receiving: Boolean) = Unit
                override fun onIceGatheringChange(newState: PeerConnection.IceGatheringState?) = Unit

                override fun onIceCandidate(candidate: IceCandidate?) {
                    val cid = currentCallId ?: return
                    candidate ?: return
                    val payload = JSONObject()
                        .put("sdpMid", candidate.sdpMid ?: "")
                        .put("sdpMLineIndex", candidate.sdpMLineIndex)
                        .put("candidate", candidate.sdp)
                    onSendSignal(cid, "webrtc_ice", payload)
                }

                override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) = Unit
                override fun onAddStream(stream: MediaStream?) = Unit
                override fun onRemoveStream(stream: MediaStream?) = Unit
                override fun onDataChannel(dataChannel: DataChannel?) = Unit
                override fun onRenegotiationNeeded() = Unit

                override fun onAddTrack(receiver: RtpReceiver?, streams: Array<out MediaStream>?) {
                    val track = receiver?.track()
                    if (track is VideoTrack) {
                        _state.update { it.copy(remoteVideoTrack = track, remoteCameraEnabled = true) }
                    }
                }

                override fun onTrack(transceiver: RtpTransceiver?) {
                    val track = transceiver?.receiver?.track()
                    if (track is VideoTrack) {
                        _state.update { it.copy(remoteVideoTrack = track, remoteCameraEnabled = true) }
                    }
                }
            }) ?: throw IllegalStateException("PeerConnection creation returned null")

            peerConnection = pc

            // Local Audio Track
            val aSource = pcf.createAudioSource(MediaConstraints())
            val aTrack = pcf.createAudioTrack("dc_audio_0", aSource).apply { setEnabled(true) }
            audioSource = aSource
            localAudioTrack = aTrack
            pc.addTrack(aTrack, listOf("dc_stream"))

            // Local Video Track (optional for video calls)
            if (enableVideo) {
                attachCameraTrack(pcf, pc)
            }

            if (isCaller) {
                createAndSendOffer(callId, enableVideo)
            }
        }.onFailure { err ->
            Log.e(WEBRTC_TAG, "WebRTC start failed", err)
            _state.update {
                it.copy(
                    connectionState = WebRtcConnState.FAILED,
                    errorMessage = "تعذّر تهيئة الصوت/الفيديو — تحقق من أذونات الميكروفون والكاميرا."
                )
            }
        }
    }

    private fun attachCameraTrack(pcf: PeerConnectionFactory, pc: PeerConnection) {
        val enumerator = Camera2Enumerator(appContext)
        val devices = enumerator.deviceNames
        val targetDevice = devices.firstOrNull { enumerator.isFrontFacing(it) }
            ?: devices.firstOrNull()
            ?: return

        val capturer = enumerator.createCapturer(targetDevice, null) ?: return
        val helper = SurfaceTextureHelper.create("dc_capture", eglBase.eglBaseContext)
        val vSource = pcf.createVideoSource(capturer.isScreencast)
        capturer.initialize(helper, appContext, vSource.capturerObserver)
        capturer.startCapture(640, 480, 24)
        val vTrack = pcf.createVideoTrack("dc_video_0", vSource).apply { setEnabled(true) }

        videoCapturer = capturer
        surfaceTextureHelper = helper
        videoSource = vSource
        localVideoTrack = vTrack
        pc.addTrack(vTrack, listOf("dc_stream"))
        _state.update { it.copy(localVideoTrack = vTrack, cameraEnabled = true, isFrontCamera = enumerator.isFrontFacing(targetDevice)) }
    }

    fun createAndSendOffer(callId: String, includeVideo: Boolean) {
        val pc = peerConnection ?: return
        val constraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", if (includeVideo) "true" else "false"))
        }
        pc.createOffer(object : SdpObserver {
            override fun onCreateSuccess(sdp: SessionDescription?) {
                sdp ?: return
                pc.setLocalDescription(SimpleSdpObserver(), sdp)
                val payload = JSONObject().put("type", "offer").put("sdp", sdp.description)
                onSendSignal(callId, "webrtc_offer", payload)
                _state.update { it.copy(connectionState = WebRtcConnState.CONNECTING) }
            }
            override fun onSetSuccess() = Unit
            override fun onCreateFailure(err: String?) {
                Log.w(WEBRTC_TAG, "createOffer failed: $err")
            }
            override fun onSetFailure(err: String?) = Unit
        }, constraints)
    }

    fun handleSignal(callId: String, action: String, payload: JSONObject) {
        if (currentCallId != null && currentCallId != callId) return
        val pc = peerConnection ?: return

        when (action) {
            "webrtc_offer" -> {
                val sdpText = payload.optString("sdp")
                if (sdpText.isBlank()) return
                val remote = SessionDescription(SessionDescription.Type.OFFER, sdpText)
                pc.setRemoteDescription(object : SimpleSdpObserver() {
                    override fun onSetSuccess() {
                        isRemoteDescriptionSet = true
                        drainPendingIce(pc)
                        val constraints = MediaConstraints().apply {
                            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
                            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", "true"))
                        }
                        pc.createAnswer(object : SimpleSdpObserver() {
                            override fun onCreateSuccess(answer: SessionDescription?) {
                                answer ?: return
                                pc.setLocalDescription(SimpleSdpObserver(), answer)
                                onSendSignal(
                                    callId,
                                    "webrtc_answer",
                                    JSONObject().put("type", "answer").put("sdp", answer.description)
                                )
                            }
                        }, constraints)
                    }
                }, remote)
            }
            "webrtc_answer" -> {
                val sdpText = payload.optString("sdp")
                if (sdpText.isBlank()) return
                val remote = SessionDescription(SessionDescription.Type.ANSWER, sdpText)
                pc.setRemoteDescription(object : SimpleSdpObserver() {
                    override fun onSetSuccess() {
                        isRemoteDescriptionSet = true
                        drainPendingIce(pc)
                    }
                }, remote)
            }
            "webrtc_ice" -> {
                val candidate = payload.optString("candidate")
                val sdpMid = payload.optString("sdpMid")
                val mLine = payload.optInt("sdpMLineIndex", 0)
                if (candidate.isBlank()) return
                val ice = IceCandidate(sdpMid, mLine, candidate)
                if (isRemoteDescriptionSet) {
                    pc.addIceCandidate(ice)
                } else {
                    pendingIceCandidates.add(ice)
                }
            }
            "media_state" -> {
                val rMic = payload.optBoolean("micEnabled", _state.value.remoteMicEnabled)
                val rCam = payload.optBoolean("cameraEnabled", _state.value.remoteCameraEnabled)
                _state.update { it.copy(remoteMicEnabled = rMic, remoteCameraEnabled = rCam) }
            }
        }
    }

    private fun drainPendingIce(pc: PeerConnection) {
        val copy = pendingIceCandidates.toList()
        pendingIceCandidates.clear()
        copy.forEach { runCatching { pc.addIceCandidate(it) } }
    }

    fun toggleMic() {
        val next = !_state.value.micEnabled
        localAudioTrack?.setEnabled(next)
        _state.update { it.copy(micEnabled = next) }
        currentCallId?.let { cid ->
            onSendSignal(cid, "media_state", JSONObject().put("micEnabled", next).put("cameraEnabled", _state.value.cameraEnabled))
        }
    }

    fun toggleCamera() {
        val next = !_state.value.cameraEnabled
        val pc = peerConnection
        if (next && localVideoTrack == null && pc != null) {
            factory?.let { runCatching { attachCameraTrack(it, pc) } }
        } else {
            localVideoTrack?.setEnabled(next)
            _state.update { it.copy(cameraEnabled = next) }
        }
        currentCallId?.let { cid ->
            onSendSignal(cid, "media_state", JSONObject().put("micEnabled", _state.value.micEnabled).put("cameraEnabled", next))
        }
    }

    fun switchCamera() {
        videoCapturer?.switchCamera(null)
        _state.update { it.copy(isFrontCamera = !it.isFrontCamera) }
    }

    fun toggleSpeaker() {
        val next = !_state.value.speakerEnabled
        applySpeakerphone(next)
        _state.update { it.copy(speakerEnabled = next) }
    }

    private fun startTimer() {
        if (timerJob != null) return
        timerJob = scope.launch {
            while (isActive) {
                delay(1000)
                _state.update { it.copy(callDurationSec = it.callDurationSec + 1) }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun configureAudioRouting(speakerOn: Boolean) {
        audioManager?.let { am ->
            runCatching {
                previousAudioMode = am.mode
                previousSpeaker = am.isSpeakerphoneOn
                am.mode = AudioManager.MODE_IN_COMMUNICATION
                am.isSpeakerphoneOn = speakerOn
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun applySpeakerphone(speakerOn: Boolean) {
        audioManager?.let { am -> runCatching { am.isSpeakerphoneOn = speakerOn } }
    }

    @Suppress("DEPRECATION")
    private fun restoreAudioRouting() {
        audioManager?.let { am ->
            runCatching {
                am.isSpeakerphoneOn = previousSpeaker
                am.mode = previousAudioMode
            }
        }
    }

    fun stopSession(sendEnd: Boolean = false) {
        val cid = currentCallId
        timerJob?.cancel()
        timerJob = null
        currentCallId = null
        isRemoteDescriptionSet = false
        pendingIceCandidates.clear()

        runCatching { videoCapturer?.stopCapture() }
        runCatching { videoCapturer?.dispose() }
        videoCapturer = null

        runCatching { surfaceTextureHelper?.dispose() }
        surfaceTextureHelper = null

        runCatching { localVideoTrack?.dispose() }
        localVideoTrack = null
        runCatching { videoSource?.dispose() }
        videoSource = null

        runCatching { localAudioTrack?.dispose() }
        localAudioTrack = null
        runCatching { audioSource?.dispose() }
        audioSource = null

        runCatching { peerConnection?.close() }
        runCatching { peerConnection?.dispose() }
        peerConnection = null

        restoreAudioRouting()
        _state.value = WebRtcCallUiState()

        if (sendEnd && !cid.isNullOrBlank()) {
            onSendSignal(cid, "end", JSONObject())
        }
    }

    fun release() {
        stopSession(sendEnd = false)
        runCatching { factory?.dispose() }
        factory = null
        runCatching { eglBase.release() }
        scope.cancel()
    }

    private open class SimpleSdpObserver : SdpObserver {
        override fun onCreateSuccess(sdp: SessionDescription?) = Unit
        override fun onSetSuccess() = Unit
        override fun onCreateFailure(err: String?) = Unit
        override fun onSetFailure(err: String?) = Unit
    }
}
