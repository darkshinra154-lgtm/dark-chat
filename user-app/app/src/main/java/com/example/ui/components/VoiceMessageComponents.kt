package com.example.ui.components

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.media.PlaybackParams
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.SecurityUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Real Android MediaRecorder voice note recorder bar with live amplitude waveform,
 * pause/resume (API 24+), cancel, and send returning real M4A bytes + duration.
 */
@Composable
fun VoiceRecorderBar(
    isAr: Boolean,
    onCancel: () -> Unit,
    onRecorded: (bytes: ByteArray, durationMs: Long) -> Unit,
    onError: (String) -> Unit
) {
    val context = LocalContext.current
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var isPaused by remember { mutableStateOf(false) }
    val amps = remember { mutableStateListOf<Float>() }
    val outputFile = remember { File(context.cacheDir, "dc_voice_${System.currentTimeMillis()}.m4a") }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }

    DisposableEffect(Unit) {
        val rec = try {
            @Suppress("DEPRECATION")
            val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else MediaRecorder()
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioEncodingBitRate(64_000)
            r.setAudioSamplingRate(22_050)
            r.setOutputFile(outputFile.absolutePath)
            r.prepare()
            r.start()
            r
        } catch (e: Exception) {
            onError(e.localizedMessage ?: if (isAr) "تعذر بدء التسجيل الصوتي." else "Failed to start recording.")
            onCancel()
            null
        }
        recorder = rec

        onDispose {
            runCatching { rec?.stop() }
            runCatching { rec?.release() }
        }
    }

    LaunchedEffect(isPaused, recorder) {
        while (recorder != null && !isPaused) {
            delay(120L)
            elapsedMs += 120L
            val maxAmp = runCatching { recorder?.maxAmplitude ?: 0 }.getOrDefault(0)
            val norm = (maxAmp / 16000f).coerceIn(0.12f, 1f)
            amps.add(norm)
            if (amps.size > 26) amps.removeAt(0)
        }
    }

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(
                onClick = {
                    runCatching { recorder?.stop() }
                    runCatching { recorder?.release() }
                    recorder = null
                    runCatching { outputFile.delete() }
                    onCancel()
                }
            ) {
                Icon(Icons.Rounded.Delete, contentDescription = if (isAr) "إلغاء" else "Cancel", tint = MaterialTheme.colorScheme.error)
            }
            Icon(Icons.Rounded.Mic, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp))
            Text(
                text = SecurityUtils.formatDurationMs(elapsedMs),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            // Live waveform bars
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(26.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                amps.forEach { a ->
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height((22f * a).dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
            }
            IconButton(
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                        runCatching {
                            if (isPaused) recorder?.resume() else recorder?.pause()
                            isPaused = !isPaused
                        }
                    }
                }
            ) {
                Icon(
                    imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                    contentDescription = if (isPaused) "Resume" else "Pause",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable {
                        val dur = elapsedMs.coerceAtLeast(300L)
                        runCatching { recorder?.stop() }
                        runCatching { recorder?.release() }
                        recorder = null
                        val bytes = runCatching { outputFile.readBytes() }.getOrDefault(ByteArray(0))
                        runCatching { outputFile.delete() }
                        if (bytes.isNotEmpty()) {
                            onRecorded(bytes, dur)
                        } else {
                            onError(if (isAr) "التسجيل فارغ أو قصير جداً." else "Recording is empty.")
                            onCancel()
                        }
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = if (isAr) "إرسال" else "Send", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

/**
 * Real MediaPlayer voice message playback bubble with authenticated media caching,
 * scrubber seek bar, and 1x / 1.5x / 2x playback speed control.
 */
@Composable
fun VoiceMessageBubble(
    mediaId: String,
    durationMs: Long,
    isMine: Boolean,
    isAr: Boolean,
    onDownloadMedia: suspend (String) -> Result<Pair<ByteArray, String>>,
    onError: (String) -> Unit
) {
    val context = LocalContext.current
    var loading by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf(false) }
    var speedIdx by remember { mutableIntStateOf(0) }
    val speeds = remember { listOf(1.0f, 1.5f, 2.0f) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var totalMs by remember(durationMs) { mutableLongStateOf(durationMs.coerceAtLeast(1000L)) }
    var sliderVal by remember { mutableFloatStateOf(0f) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(mediaId) {
        onDispose {
            runCatching { player?.stop() }
            runCatching { player?.release() }
            player = null
        }
    }

    LaunchedEffect(playing, player) {
        while (playing && player != null) {
            delay(150L)
            val p = player ?: break
            val cur = runCatching { p.currentPosition.toLong() }.getOrDefault(0L)
            val dur = runCatching { p.duration.toLong() }.getOrDefault(totalMs).coerceAtLeast(1L)
            positionMs = cur
            totalMs = dur
            sliderVal = (cur.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
            if (!runCatching { p.isPlaying }.getOrDefault(false) && cur >= dur - 250L) {
                playing = false
                positionMs = 0L
                sliderVal = 0f
            }
        }
    }

    suspend fun ensureLocalFile(ctx: Context): File? {
        val cacheDir = File(ctx.filesDir, "media_cache").apply { mkdirs() }
        val cached = File(cacheDir, "$mediaId.m4a")
        if (cached.exists() && cached.length() > 0L) return cached
        val res = onDownloadMedia(mediaId)
        return res.getOrNull()?.let { (bytes, _) ->
            withContext(Dispatchers.IO) { cached.writeBytes(bytes) }
            cached
        } ?: run {
            onError(res.exceptionOrNull()?.localizedMessage ?: if (isAr) "تعذر تحميل الصوت." else "Audio download failed.")
            null
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = if (isMine) Color.White.copy(alpha = 0.22f) else MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .clickable {
                    if (playing) {
                        runCatching { player?.pause() }
                        playing = false
                        return@clickable
                    }
                    val existing = player
                    if (existing != null) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                            runCatching { existing.playbackParams = PlaybackParams().setSpeed(speeds[speedIdx]) }
                        }
                        runCatching { existing.start() }
                        playing = true
                        return@clickable
                    }
                    loading = true
                    // Trigger load via side effect below
                }
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (loading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Icon(
                        imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playing) "Pause" else "Play",
                        tint = if (isMine) Color.White else MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        LaunchedEffect(loading) {
            if (!loading) return@LaunchedEffect
            val file = ensureLocalFile(context)
            loading = false
            if (file != null) {
                val mp = MediaPlayer()
                runCatching {
                    mp.setDataSource(file.absolutePath)
                    mp.prepare()
                    totalMs = mp.duration.toLong().coerceAtLeast(1000L)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        mp.playbackParams = PlaybackParams().setSpeed(speeds[speedIdx])
                    }
                    mp.setOnCompletionListener {
                        playing = false
                        positionMs = 0L
                        sliderVal = 0f
                    }
                    mp.start()
                    player = mp
                    playing = true
                }.onFailure {
                    mp.release()
                    onError(it.localizedMessage ?: "Audio playback failed")
                }
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Slider(
                value = sliderVal,
                onValueChange = { v ->
                    sliderVal = v
                    val target = (v * totalMs).toInt()
                    positionMs = target.toLong()
                    runCatching { player?.seekTo(target) }
                },
                modifier = Modifier.height(22.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = SecurityUtils.formatDurationMs(if (playing || positionMs > 0L) positionMs else totalMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isMine) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.width(4.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isMine) Color.White.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable {
                            speedIdx = (speedIdx + 1) % speeds.size
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                runCatching {
                                    player?.let { p ->
                                        p.playbackParams = PlaybackParams().setSpeed(speeds[speedIdx])
                                    }
                                }
                            }
                        }
                ) {
                    Text(
                        text = when (speedIdx) {
                            1 -> "1.5x"
                            2 -> "2x"
                            else -> "1x"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isMine) Color.White else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}
