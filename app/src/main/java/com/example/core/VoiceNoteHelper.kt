package com.example.core

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Base64
import java.io.File

/**
 * Real voice-note recorder & player using Android MediaRecorder/MediaPlayer.
 * Encodes recorded .m4a audio to Base64 for upload to /api/uploads.
 */
class VoiceNoteRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startTimeMs: Long = 0L

    fun start(): Boolean {
        stopAndDiscard()
        return runCatching {
            val file = File(context.cacheDir, "vn_${System.currentTimeMillis()}.m4a")
            outputFile = file
            val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            rec.setAudioSource(MediaRecorder.AudioSource.MIC)
            rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            rec.setAudioEncodingBitRate(64_000)
            rec.setAudioSamplingRate(22_050)
            rec.setOutputFile(file.absolutePath)
            rec.prepare()
            rec.start()
            recorder = rec
            startTimeMs = System.currentTimeMillis()
            true
        }.getOrElse {
            stopAndDiscard()
            false
        }
    }

    data class RecordedAudio(
        val fileName: String,
        val base64: String,
        val durationSec: Int
    )

    fun stopAndRead(): RecordedAudio? {
        val file = outputFile
        val elapsedSec = ((System.currentTimeMillis() - startTimeMs) / 1000L).toInt().coerceAtLeast(1)
        runCatching { recorder?.stop() }
        runCatching { recorder?.release() }
        recorder = null
        outputFile = null
        if (file == null || !file.exists() || file.length() < 128L) {
            runCatching { file?.delete() }
            return null
        }
        return runCatching {
            val bytes = file.readBytes()
            val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
            file.delete()
            RecordedAudio(
                fileName = file.name,
                base64 = encoded,
                durationSec = elapsedSec
            )
        }.getOrNull()
    }

    fun stopAndDiscard() {
        runCatching { recorder?.stop() }
        runCatching { recorder?.release() }
        recorder = null
        runCatching { outputFile?.delete() }
        outputFile = null
    }
}

object VoiceNotePlayer {
    private var mediaPlayer: MediaPlayer? = null
    private var currentUrl: String? = null

    fun togglePlay(url: String, onCompleted: () -> Unit): Boolean {
        if (currentUrl == url && mediaPlayer?.isPlaying == true) {
            stop()
            return false
        }
        stop()
        return runCatching {
            val mp = MediaPlayer().apply {
                setDataSource(url)
                setOnCompletionListener {
                    stop()
                    onCompleted()
                }
                prepareAsync()
                setOnPreparedListener { start() }
            }
            mediaPlayer = mp
            currentUrl = url
            true
        }.getOrElse {
            stop()
            false
        }
    }

    fun stop() {
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
        currentUrl = null
    }
}
