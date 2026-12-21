package com.example.online

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Base64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

data class RecordedVoiceClip(
    val audioBase64: String,
    val durationMs: Int
)

/**
 * Low-bitrate mono AMR-NB recorder (~1.5 KB/s) tuned for fast voice notes over slow 2G/3G links.
 */
class TableVoiceRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startedAtMs: Long = 0L

    var isRecording: Boolean = false
        private set

    fun startRecording(): Boolean {
        stopAndDiscard()
        return runCatching {
            val file = File(context.cacheDir, "matatu_voice_rec_${System.currentTimeMillis()}.3gp")
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.THREE_GPP)
                setAudioEncoder(MediaRecorder.AudioEncoder.AMR_NB)
                setAudioSamplingRate(8000)
                setAudioEncodingBitRate(12200)
                setMaxDuration(TableVoiceRepository.MAX_DURATION_MS)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = mr
            outputFile = file
            startedAtMs = System.currentTimeMillis()
            isRecording = true
            true
        }.getOrElse {
            stopAndDiscard()
            false
        }
    }

    fun stopAndEncode(): RecordedVoiceClip? {
        val mr = recorder ?: return null
        val file = outputFile
        val elapsed = (System.currentTimeMillis() - startedAtMs).toInt()
        recorder = null
        outputFile = null
        isRecording = false
        return runCatching {
            runCatching { mr.stop() }
            runCatching { mr.reset() }
            runCatching { mr.release() }
            if (file == null || !file.exists() || elapsed < 350) {
                file?.delete()
                return null
            }
            val bytes = file.readBytes()
            file.delete()
            if (bytes.isEmpty()) return null
            val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
            if (encoded.length > TableVoiceRepository.MAX_BASE64_LENGTH) return null
            RecordedVoiceClip(
                audioBase64 = encoded,
                durationMs = elapsed.coerceIn(350, TableVoiceRepository.MAX_DURATION_MS)
            )
        }.getOrElse {
            file?.delete()
            null
        }
    }

    fun stopAndDiscard() {
        val mr = recorder
        val file = outputFile
        recorder = null
        outputFile = null
        isRecording = false
        runCatching { mr?.stop() }
        runCatching { mr?.reset() }
        runCatching { mr?.release() }
        runCatching { file?.delete() }
    }
}

class TableVoicePlayer(private val context: Context) {
    private var mediaPlayer: MediaPlayer? = null
    private var tempFile: File? = null

    private val _playingId = MutableStateFlow<String?>(null)
    val playingId: StateFlow<String?> = _playingId.asStateFlow()

    fun play(message: TableChatMessage) {
        if (!message.isVoice) return
        if (_playingId.value == message.id) {
            stop()
            return
        }
        stop()
        runCatching {
            val bytes = Base64.decode(message.audioBase64, Base64.DEFAULT)
            val file = File(context.cacheDir, "matatu_voice_play_${message.id}.3gp")
            file.writeBytes(bytes)
            tempFile = file
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    stop()
                }
                setOnErrorListener { _, _, _ ->
                    stop()
                    true
                }
                prepare()
                start()
            }
            mediaPlayer = mp
            _playingId.value = message.id
        }.onFailure {
            stop()
        }
    }

    fun stop() {
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.reset() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
        runCatching { tempFile?.delete() }
        tempFile = null
        _playingId.value = null
    }
}
