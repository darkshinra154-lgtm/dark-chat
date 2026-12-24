package com.example.core

import android.content.Context
import android.media.AudioManager
import android.util.Log
import io.livekit.android.LiveKit
import io.livekit.android.RoomOptions
import io.livekit.android.events.RoomEvent
import io.livekit.android.events.collect
import io.livekit.android.renderer.TextureViewRenderer
import io.livekit.android.room.Room
import io.livekit.android.room.track.LocalVideoTrack
import io.livekit.android.room.track.Track
import io.livekit.android.room.track.VideoTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val TAG = "LiveKitCallManager"

enum class LiveKitConnectionState {
    IDLE,
    CONNECTING,
    CONNECTED,
    RECONNECTING,
    FAILED,
    DISCONNECTED
}

data class RemoteCallParticipant(
    val identity: String,
    val displayName: String,
    val isSpeaking: Boolean,
    val videoTrack: VideoTrack?
)

data class LiveKitCallUiState(
    val connectionState: LiveKitConnectionState = LiveKitConnectionState.IDLE,
    val micEnabled: Boolean = true,
    val cameraEnabled: Boolean = false,
    val speakerEnabled: Boolean = false,
    val localVideoTrack: VideoTrack? = null,
    val remoteParticipants: List<RemoteCallParticipant> = emptyList(),
    val localIsSpeaking: Boolean = false,
    val errorMessage: String? = null
)

class LiveKitCallManager(private val context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var previousAudioMode: Int = audioManager?.mode ?: AudioManager.MODE_NORMAL
    private var previousSpeaker: Boolean = false

    private var room: Room? = null
    private var eventsJob: Job? = null

    private val _state = MutableStateFlow(LiveKitCallUiState())
    val state: StateFlow<LiveKitCallUiState> = _state.asStateFlow()

    fun initRenderer(renderer: TextureViewRenderer) {
        val r = room ?: return
        runCatching {
            r.initVideoRenderer(renderer)
        }.onFailure { err ->
            Log.w(TAG, "initVideoRenderer skipped: ${err.message}")
        }
    }

    fun getRoom(): Room? = room

    fun connect(
        url: String,
        token: String,
        enableAudio: Boolean,
        enableVideo: Boolean
    ) {
        if (url.isBlank() || token.isBlank()) {
            _state.value = _state.value.copy(
                connectionState = LiveKitConnectionState.FAILED,
                errorMessage = "تعذّر بدء الاتصال حالياً، يرجى المحاولة بعد قليل."
            )
            return
        }
        if (room != null && _state.value.connectionState == LiveKitConnectionState.CONNECTED) {
            return
        }

        disconnectInternal(releaseAudio = false)

        configureAudioRouting(speakerOn = enableVideo)
        _state.value = LiveKitCallUiState(
            connectionState = LiveKitConnectionState.CONNECTING,
            micEnabled = enableAudio,
            cameraEnabled = enableVideo,
            speakerEnabled = enableVideo
        )

        val newRoom = LiveKit.create(
            appContext = appContext,
            options = RoomOptions(
                adaptiveStream = true,
                dynacast = true
            )
        )
        room = newRoom

        eventsJob = scope.launch {
            newRoom.events.collect { event ->
                when (event) {
                    is RoomEvent.Connected -> {
                        _state.value = _state.value.copy(
                            connectionState = LiveKitConnectionState.CONNECTED,
                            errorMessage = null
                        )
                        syncParticipants(newRoom)
                    }
                    is RoomEvent.Reconnecting -> {
                        _state.value = _state.value.copy(
                            connectionState = LiveKitConnectionState.RECONNECTING
                        )
                    }
                    is RoomEvent.Reconnected -> {
                        _state.value = _state.value.copy(
                            connectionState = LiveKitConnectionState.CONNECTED,
                            errorMessage = null
                        )
                        syncParticipants(newRoom)
                    }
                    is RoomEvent.Disconnected -> {
                        _state.value = _state.value.copy(
                            connectionState = LiveKitConnectionState.DISCONNECTED,
                            remoteParticipants = emptyList(),
                            localVideoTrack = null
                        )
                    }
                    is RoomEvent.FailedToConnect -> {
                        _state.value = _state.value.copy(
                            connectionState = LiveKitConnectionState.FAILED,
                            errorMessage = "تعذّر توصيل المكالمة، تحقق من اتصالك بالإنترنت."
                        )
                    }
                    is RoomEvent.TrackSubscribed,
                    is RoomEvent.TrackUnsubscribed,
                    is RoomEvent.TrackMuted,
                    is RoomEvent.TrackUnmuted,
                    is RoomEvent.ParticipantConnected,
                    is RoomEvent.ParticipantDisconnected,
                    is RoomEvent.ActiveSpeakersChanged,
                    is RoomEvent.TrackPublished,
                    is RoomEvent.TrackUnpublished -> {
                        syncParticipants(newRoom)
                    }
                    else -> Unit
                }
            }
        }

        scope.launch {
            try {
                newRoom.connect(url = url, token = token)
                _state.value = _state.value.copy(
                    connectionState = LiveKitConnectionState.CONNECTED,
                    errorMessage = null
                )
                if (enableAudio) {
                    runCatching { newRoom.localParticipant.setMicrophoneEnabled(true) }
                        .onFailure { Log.w(TAG, "Mic enable failed: ${it.message}") }
                }
                if (enableVideo) {
                    runCatching { newRoom.localParticipant.setCameraEnabled(true) }
                        .onFailure { Log.w(TAG, "Camera enable failed: ${it.message}") }
                }
                syncParticipants(newRoom)
            } catch (e: Exception) {
                Log.e(TAG, "LiveKit connect failed", e)
                _state.value = _state.value.copy(
                    connectionState = LiveKitConnectionState.FAILED,
                    errorMessage = "تعذّر توصيل المكالمة، تحقق من الإنترنت وأذونات الصوت."
                )
            }
        }
    }

    private fun syncParticipants(r: Room) {
        val localTrack = r.localParticipant
            .getTrackPublication(Track.Source.CAMERA)
            ?.takeIf { !it.muted }
            ?.track as? VideoTrack

        val remotes = r.remoteParticipants.values.map { p ->
            val vTrack = p.getTrackPublication(Track.Source.CAMERA)
                ?.takeIf { !it.muted }
                ?.track as? VideoTrack
            RemoteCallParticipant(
                identity = p.identity?.value ?: p.sid?.value.orEmpty(),
                displayName = p.name?.takeIf { it.isNotBlank() } ?: p.identity?.value ?: "Guest",
                isSpeaking = p.isSpeaking,
                videoTrack = vTrack
            )
        }

        _state.value = _state.value.copy(
            localVideoTrack = localTrack,
            localIsSpeaking = r.localParticipant.isSpeaking,
            remoteParticipants = remotes
        )
    }

    fun toggleMicrophone() {
        val target = !_state.value.micEnabled
        _state.value = _state.value.copy(micEnabled = target)
        val r = room ?: return
        scope.launch {
            runCatching { r.localParticipant.setMicrophoneEnabled(target) }
                .onFailure { err ->
                    Log.w(TAG, "toggleMicrophone failed: ${err.message}")
                    _state.value = _state.value.copy(errorMessage = friendlyUserErrorMessage(err, true))
                }
            syncParticipants(r)
        }
    }

    fun setMicrophoneEnabled(enabled: Boolean) {
        _state.value = _state.value.copy(micEnabled = enabled)
        val r = room ?: return
        scope.launch {
            runCatching { r.localParticipant.setMicrophoneEnabled(enabled) }
            syncParticipants(r)
        }
    }

    fun toggleCamera() {
        val target = !_state.value.cameraEnabled
        _state.value = _state.value.copy(cameraEnabled = target)
        val r = room ?: return
        scope.launch {
            runCatching { r.localParticipant.setCameraEnabled(target) }
                .onFailure { err ->
                    Log.w(TAG, "toggleCamera failed: ${err.message}")
                    _state.value = _state.value.copy(errorMessage = friendlyUserErrorMessage(err, true))
                }
            syncParticipants(r)
        }
    }

    fun setCameraEnabled(enabled: Boolean) {
        _state.value = _state.value.copy(cameraEnabled = enabled)
        val r = room ?: return
        scope.launch {
            runCatching { r.localParticipant.setCameraEnabled(enabled) }
            syncParticipants(r)
        }
    }

    fun switchCamera() {
        val r = room ?: return
        val localTrack = r.localParticipant.getTrackPublication(Track.Source.CAMERA)?.track as? LocalVideoTrack
        localTrack?.switchCamera()
    }

    fun toggleSpeakerphone() {
        val target = !_state.value.speakerEnabled
        applySpeakerphone(target)
        _state.value = _state.value.copy(speakerEnabled = target)
    }

    @Suppress("DEPRECATION")
    private fun configureAudioRouting(speakerOn: Boolean) {
        audioManager?.let { am ->
            previousAudioMode = am.mode
            previousSpeaker = am.isSpeakerphoneOn
            am.mode = AudioManager.MODE_IN_COMMUNICATION
            am.isSpeakerphoneOn = speakerOn
        }
    }

    @Suppress("DEPRECATION")
    private fun applySpeakerphone(speakerOn: Boolean) {
        audioManager?.isSpeakerphoneOn = speakerOn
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

    private fun disconnectInternal(releaseAudio: Boolean) {
        eventsJob?.cancel()
        eventsJob = null
        room?.let { r ->
            runCatching { r.disconnect() }
            runCatching { r.release() }
        }
        room = null
        if (releaseAudio) {
            restoreAudioRouting()
        }
    }

    fun release() {
        disconnectInternal(releaseAudio = true)
        scope.cancel()
    }
}
