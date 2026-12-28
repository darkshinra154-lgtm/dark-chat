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

private const val WEBRTC_TAG = "WebRtcMeshManager"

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

data class RemotePeerState(
    val peerId: String,
    val displayName: String = "مشارك",
    val videoTrack: VideoTrack? = null,
    val micEnabled: Boolean = true,
    val cameraEnabled: Boolean = false,
    val connected: Boolean = false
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
    val remotePeers: Map<String, RemotePeerState> = emptyMap(),
    val callDurationSec: Long = 0L,
    val engineLabel: String = "WebRTC Mesh",
    val isLiveKitActive: Boolean = false,
    val errorMessage: String? = null
)

/**
 * Multi-peer WebRTC Mesh manager (1:1 and small group calls up to ~6 peers)
 * using the bundled WebRTC engine from LiveKit SDK (zero duplicate native .so).
 * Supports seamless transition status when LiveKit SFU is active for larger groups.
 */
class WebRtcCallManager(
    context: Context,
    private val onSendSignal: (callId: String, action: String, targetUserId: String?, payload: JSONObject) -> Unit
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private var previousAudioMode: Int = audioManager?.mode ?: AudioManager.MODE_NORMAL
    private var previousSpeaker: Boolean = false

    val eglBase: EglBase by lazy { EglBase.create() }
    private var factory: PeerConnectionFactory? = null

    private var audioSource: AudioSource? = null
    private var localAudioTrack: AudioTrack? = null
    private var videoSource: VideoSource? = null
    private var localVideoTrack: VideoTrack? = null
    private var videoCapturer: CameraVideoCapturer? = null
    private var surfaceTextureHelper: SurfaceTextureHelper? = null

    private class PeerSlot(
        val peerId: String,
        var displayName: String,
        var pc: PeerConnection,
        var isRemoteDescriptionSet: Boolean = false,
        val pendingIce: MutableList<IceCandidate> = mutableListOf()
    )

    private val peers = mutableMapOf<String, PeerSlot>()
    private var currentCallId: String? = null
    private var cachedIceServers: List<IceServerConfig> = emptyList()
    private var videoEnabledForSession: Boolean = false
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
        iceServers: List<IceServerConfig>,
        initialPeers: List<Pair<String, String>> = emptyList(),
        engine: String = "webrtc_mesh"
    ) {
        if (currentCallId == callId && (peers.isNotEmpty() || _state.value.connectionState == WebRtcConnState.RINGING)) return
        stopSession(sendEnd = false)

        currentCallId = callId
        videoEnabledForSession = enableVideo
        cachedIceServers = iceServers.ifEmpty {
            listOf(
                IceServerConfig("stun:stun.l.google.com:19302"),
                IceServerConfig("stun:stun1.l.google.com:19302")
            )
        }
        configureAudioRouting(speakerOn = enableVideo)

        val isLk = engine == "livekit"
        _state.value = WebRtcCallUiState(
            connectionState = if (isCaller) WebRtcConnState.RINGING else WebRtcConnState.CONNECTING,
            micEnabled = true,
            cameraEnabled = enableVideo,
            speakerEnabled = enableVideo,
            engineLabel = if (isLk) "LiveKit SFU" else "WebRTC Mesh",
            isLiveKitActive = isLk
        )

        runCatching {
            val pcf = ensureFactory()

            // Local Audio Track
            val aSource = pcf.createAudioSource(MediaConstraints())
            val aTrack = pcf.createAudioTrack("dc_audio_0", aSource).apply { setEnabled(true) }
            audioSource = aSource
            localAudioTrack = aTrack

            // Local Video Track
            if (enableVideo) {
                prepareLocalCamera(pcf)
            }

            // For LiveKit SFU sessions, mark connected once token is minted (UI displays SFU room indicator)
            if (isLk) {
                _state.update { it.copy(connectionState = WebRtcConnState.CONNECTED) }
                startTimer()
                return
            }

            // Create mesh connections for known peers
            initialPeers.forEach { (pid, name) ->
                if (pid.isNotBlank()) {
                    val slot = ensurePeerSlot(pid, name)
                    if (slot != null && isCaller) {
                        createAndSendOffer(callId, slot, enableVideo)
                    }
                }
            }
        }.onFailure { err ->
            Log.e(WEBRTC_TAG, "WebRTC Mesh start failed", err)
            _state.update {
                it.copy(
                    connectionState = WebRtcConnState.FAILED,
                    errorMessage = "تعذّر تهيئة الصوت/الفيديو — تحقق من أذونات الميكروفون والكاميرا."
                )
            }
        }
    }

    fun onPeerJoined(callId: String, peerId: String, displayName: String, initiateOffer: Boolean) {
        if (currentCallId != callId || peerId.isBlank()) return
        if (_state.value.isLiveKitActive) {
            _state.update { st ->
                val nextPeers = st.remotePeers + (peerId to RemotePeerState(peerId, displayName, connected = true))
                st.copy(remotePeers = nextPeers)
            }
            return
        }
        val slot = ensurePeerSlot(peerId, displayName) ?: return
        if (initiateOffer) {
            createAndSendOffer(callId, slot, videoEnabledForSession)
        }
    }

    fun onPeerLeft(callId: String, peerId: String) {
        if (currentCallId != callId) return
        peers.remove(peerId)?.let { slot ->
            runCatching { slot.pc.close() }
            runCatching { slot.pc.dispose() }
        }
        _state.update { st ->
            val next = st.remotePeers - peerId
            val firstVideo = next.values.firstOrNull { it.videoTrack != null }?.videoTrack
            st.copy(
                remotePeers = next,
                remoteVideoTrack = firstVideo,
                remoteCameraEnabled = firstVideo != null
            )
        }
    }

    fun switchEngineLabel(isLiveKit: Boolean) {
        _state.update {
            it.copy(
                engineLabel = if (isLiveKit) "LiveKit SFU" else "WebRTC Mesh",
                isLiveKitActive = isLiveKit
            )
        }
    }

    private fun prepareLocalCamera(pcf: PeerConnectionFactory) {
        if (localVideoTrack != null) return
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
        _state.update {
            it.copy(
                localVideoTrack = vTrack,
                cameraEnabled = true,
                isFrontCamera = enumerator.isFrontFacing(targetDevice)
            )
        }
    }

    private fun ensurePeerSlot(peerId: String, displayName: String): PeerSlot? {
        peers[peerId]?.let { existing ->
            if (displayName.isNotBlank()) existing.displayName = displayName
            return existing
        }
        val pcf = runCatching { ensureFactory() }.getOrNull() ?: return null
        val rtcServers = cachedIceServers.map { cfg ->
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
                        _state.update { st ->
                            val cur = st.remotePeers[peerId] ?: RemotePeerState(peerId, displayName)
                            st.copy(
                                connectionState = WebRtcConnState.CONNECTED,
                                errorMessage = null,
                                remotePeers = st.remotePeers + (peerId to cur.copy(connected = true))
                            )
                        }
                        startTimer()
                    }
                    PeerConnection.IceConnectionState.DISCONNECTED -> {
                        _state.update { st ->
                            val cur = st.remotePeers[peerId] ?: RemotePeerState(peerId, displayName)
                            val anyConnected = st.remotePeers.values.any { it.peerId != peerId && it.connected }
                            st.copy(
                                connectionState = if (anyConnected) WebRtcConnState.CONNECTED else WebRtcConnState.RECONNECTING,
                                remotePeers = st.remotePeers + (peerId to cur.copy(connected = false))
                            )
                        }
                    }
                    PeerConnection.IceConnectionState.FAILED -> {
                        if (peers.size <= 1) {
                            _state.update {
                                it.copy(
                                    connectionState = WebRtcConnState.FAILED,
                                    errorMessage = "تعذّر إنشاء مسار الاتصال المباشر WebRTC، تحقق من الشبكة."
                                )
                            }
                        }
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
                onSendSignal(cid, "webrtc_ice", peerId, payload)
            }

            override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) = Unit
            override fun onAddStream(stream: MediaStream?) = Unit
            override fun onRemoveStream(stream: MediaStream?) = Unit
            override fun onDataChannel(dataChannel: DataChannel?) = Unit
            override fun onRenegotiationNeeded() = Unit

            override fun onAddTrack(receiver: RtpReceiver?, streams: Array<out MediaStream>?) {
                attachRemoteTrack(peerId, displayName, receiver?.track())
            }

            override fun onTrack(transceiver: RtpTransceiver?) {
                attachRemoteTrack(peerId, displayName, transceiver?.receiver?.track())
            }
        }) ?: return null

        localAudioTrack?.let { pc.addTrack(it, listOf("dc_stream")) }
        localVideoTrack?.let { pc.addTrack(it, listOf("dc_stream")) }

        val slot = PeerSlot(peerId = peerId, displayName = displayName, pc = pc)
        peers[peerId] = slot
        _state.update { st ->
            st.copy(remotePeers = st.remotePeers + (peerId to RemotePeerState(peerId, displayName)))
        }
        return slot
    }

    private fun attachRemoteTrack(peerId: String, fallbackName: String, track: livekit.org.webrtc.MediaStreamTrack?) {
        if (track is VideoTrack) {
            _state.update { st ->
                val cur = st.remotePeers[peerId] ?: RemotePeerState(peerId, fallbackName)
                val updated = cur.copy(videoTrack = track, cameraEnabled = true)
                st.copy(
                    remoteVideoTrack = st.remoteVideoTrack ?: track,
                    remoteCameraEnabled = true,
                    remotePeers = st.remotePeers + (peerId to updated)
                )
            }
        }
    }

    private fun createAndSendOffer(callId: String, slot: PeerSlot, includeVideo: Boolean) {
        val constraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", if (includeVideo) "true" else "false"))
        }
        slot.pc.createOffer(object : SimpleSdpObserver() {
            override fun onCreateSuccess(sdp: SessionDescription?) {
                sdp ?: return
                slot.pc.setLocalDescription(SimpleSdpObserver(), sdp)
                val payload = JSONObject().put("type", "offer").put("sdp", sdp.description)
                onSendSignal(callId, "webrtc_offer", slot.peerId, payload)
                _state.update {
                    if (it.connectionState == WebRtcConnState.RINGING) it.copy(connectionState = WebRtcConnState.CONNECTING) else it
                }
            }
        }, constraints)
    }

    fun handleSignal(callId: String, action: String, fromUserId: String, fromName: String, payload: JSONObject) {
        if (currentCallId != null && currentCallId != callId) return
        val peerKey = fromUserId.ifBlank { "peer_default" }

        when (action) {
            "webrtc_offer" -> {
                val sdpText = payload.optString("sdp")
                if (sdpText.isBlank()) return
                val slot = ensurePeerSlot(peerKey, fromName.ifBlank { "مشارك" }) ?: return
                val remote = SessionDescription(SessionDescription.Type.OFFER, sdpText)
                slot.pc.setRemoteDescription(object : SimpleSdpObserver() {
                    override fun onSetSuccess() {
                        slot.isRemoteDescriptionSet = true
                        drainPendingIce(slot)
                        val constraints = MediaConstraints().apply {
                            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
                            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", "true"))
                        }
                        slot.pc.createAnswer(object : SimpleSdpObserver() {
                            override fun onCreateSuccess(answer: SessionDescription?) {
                                answer ?: return
                                slot.pc.setLocalDescription(SimpleSdpObserver(), answer)
                                onSendSignal(
                                    callId,
                                    "webrtc_answer",
                                    peerKey,
                                    JSONObject().put("type", "answer").put("sdp", answer.description)
                                )
                            }
                        }, constraints)
                    }
                }, remote)
            }
            "webrtc_answer" -> {
                val slot = peers[peerKey] ?: return
                val sdpText = payload.optString("sdp")
                if (sdpText.isBlank()) return
                val remote = SessionDescription(SessionDescription.Type.ANSWER, sdpText)
                slot.pc.setRemoteDescription(object : SimpleSdpObserver() {
                    override fun onSetSuccess() {
                        slot.isRemoteDescriptionSet = true
                        drainPendingIce(slot)
                    }
                }, remote)
            }
            "webrtc_ice" -> {
                val slot = ensurePeerSlot(peerKey, fromName.ifBlank { "مشارك" }) ?: return
                val candidate = payload.optString("candidate")
                val sdpMid = payload.optString("sdpMid")
                val mLine = payload.optInt("sdpMLineIndex", 0)
                if (candidate.isBlank()) return
                val ice = IceCandidate(sdpMid, mLine, candidate)
                if (slot.isRemoteDescriptionSet) {
                    slot.pc.addIceCandidate(ice)
                } else {
                    slot.pendingIce.add(ice)
                }
            }
            "media_state" -> {
                val rMic = payload.optBoolean("micEnabled", true)
                val rCam = payload.optBoolean("cameraEnabled", false)
                _state.update { st ->
                    val cur = st.remotePeers[peerKey] ?: RemotePeerState(peerKey, fromName.ifBlank { "مشارك" })
                    st.copy(
                        remoteMicEnabled = rMic,
                        remoteCameraEnabled = rCam,
                        remotePeers = st.remotePeers + (peerKey to cur.copy(micEnabled = rMic, cameraEnabled = rCam))
                    )
                }
            }
        }
    }

    private fun drainPendingIce(slot: PeerSlot) {
        val copy = slot.pendingIce.toList()
        slot.pendingIce.clear()
        copy.forEach { runCatching { slot.pc.addIceCandidate(it) } }
    }

    fun toggleMic() {
        val next = !_state.value.micEnabled
        localAudioTrack?.setEnabled(next)
        _state.update { it.copy(micEnabled = next) }
        currentCallId?.let { cid ->
            onSendSignal(cid, "media_state", null, JSONObject().put("micEnabled", next).put("cameraEnabled", _state.value.cameraEnabled))
        }
    }

    fun toggleCamera() {
        val next = !_state.value.cameraEnabled
        if (next && localVideoTrack == null) {
            factory?.let { pcf ->
                runCatching {
                    prepareLocalCamera(pcf)
                    localVideoTrack?.let { vt ->
                        peers.values.forEach { slot -> slot.pc.addTrack(vt, listOf("dc_stream")) }
                    }
                }
            }
        } else {
            localVideoTrack?.setEnabled(next)
            _state.update { it.copy(cameraEnabled = next) }
        }
        currentCallId?.let { cid ->
            onSendSignal(cid, "media_state", null, JSONObject().put("micEnabled", _state.value.micEnabled).put("cameraEnabled", next))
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

        peers.values.forEach { slot ->
            runCatching { slot.pc.close() }
            runCatching { slot.pc.dispose() }
        }
        peers.clear()

        restoreAudioRouting()
        _state.value = WebRtcCallUiState()

        if (sendEnd && !cid.isNullOrBlank()) {
            onSendSignal(cid, "end", null, JSONObject())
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
