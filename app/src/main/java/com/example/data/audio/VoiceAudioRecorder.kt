package com.example.data.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import kotlin.math.abs

class VoiceAudioRecorder {

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _amplitudeLevel = MutableStateFlow(0f)
    val amplitudeLevel: StateFlow<Float> = _amplitudeLevel.asStateFlow()

    private val _elapsedSeconds = MutableStateFlow(0)
    val elapsedSeconds: StateFlow<Int> = _elapsedSeconds.asStateFlow()

    private var audioRecord: AudioRecord? = null
    private var recordingJob: Job? = null
    private var timerJob: Job? = null
    private val pcmStream = ByteArrayOutputStream()

    @SuppressLint("MissingPermission")
    fun startRecording(scope: CoroutineScope): Result<Unit> {
        if (_isRecording.value) return Result.success(Unit)

        val minBuf = AudioRecord.getMinBufferSize(
            SAMPLE_RATE_HZ,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)

        val recorder = try {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE_HZ,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf * 2
            )
        } catch (e: Exception) {
            return Result.failure(e)
        }

        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            return Result.failure(IllegalStateException("Mikrofon tidak dapat diinisialisasi pada perangkat ini."))
        }

        pcmStream.reset()
        audioRecord = recorder
        _elapsedSeconds.value = 0
        _amplitudeLevel.value = 0f
        _isRecording.value = true

        recorder.startRecording()

        recordingJob = scope.launch(Dispatchers.IO) {
            val buffer = ByteArray(minBuf)
            while (isActive && _isRecording.value) {
                val read = recorder.read(buffer, 0, buffer.size)
                if (read > 0) {
                    synchronized(pcmStream) {
                        if (pcmStream.size() < MAX_PCM_BYTES) {
                            pcmStream.write(buffer, 0, read)
                        }
                    }
                    _amplitudeLevel.value = computeNormalizedAmplitude(buffer, read)
                }
            }
        }

        timerJob = scope.launch {
            while (isActive && _isRecording.value) {
                delay(1000L)
                _elapsedSeconds.value = _elapsedSeconds.value + 1
            }
        }

        return Result.success(Unit)
    }

    fun stopAndBuildWav(): ByteArray? {
        _isRecording.value = false
        _amplitudeLevel.value = 0f
        timerJob?.cancel()
        timerJob = null
        recordingJob?.cancel()
        recordingJob = null

        try {
            audioRecord?.stop()
        } catch (_: Exception) {
        }
        try {
            audioRecord?.release()
        } catch (_: Exception) {
        }
        audioRecord = null

        val pcmBytes = synchronized(pcmStream) {
            pcmStream.toByteArray()
        }
        if (pcmBytes.isEmpty()) return null
        return buildWavBytes(pcmBytes, SAMPLE_RATE_HZ)
    }

    fun release() {
        _isRecording.value = false
        timerJob?.cancel()
        recordingJob?.cancel()
        try {
            audioRecord?.release()
        } catch (_: Exception) {
        }
        audioRecord = null
    }

    companion object {
        const val SAMPLE_RATE_HZ = 16_000
        private const val CHANNELS = 1
        private const val BITS_PER_SAMPLE = 16
        // ~120 seconds at 16kHz 16-bit mono (~3.8MB, well below 20MB Firebase AI inline limit)
        private const val MAX_PCM_BYTES = 16_000 * 2 * 120

        fun computeNormalizedAmplitude(buffer: ByteArray, length: Int): Float {
            if (length < 2) return 0f
            var peak = 0
            var i = 0
            while (i + 1 < length) {
                val low = buffer[i].toInt() and 0xFF
                val high = buffer[i + 1].toInt()
                val sample = (high shl 8) or low
                val absVal = abs(sample)
                if (absVal > peak) peak = absVal
                i += 2
            }
            return (peak / 12000f).coerceIn(0f, 1f)
        }

        fun buildWavBytes(pcmData: ByteArray, sampleRate: Int = SAMPLE_RATE_HZ): ByteArray {
            val byteRate = sampleRate * CHANNELS * (BITS_PER_SAMPLE / 8)
            val totalDataLen = pcmData.size + 36
            val out = ByteArray(44 + pcmData.size)

            // RIFF header
            out[0] = 'R'.code.toByte()
            out[1] = 'I'.code.toByte()
            out[2] = 'F'.code.toByte()
            out[3] = 'F'.code.toByte()
            writeIntLe(out, 4, totalDataLen)
            out[8] = 'W'.code.toByte()
            out[9] = 'A'.code.toByte()
            out[10] = 'V'.code.toByte()
            out[11] = 'E'.code.toByte()

            // fmt subchunk
            out[12] = 'f'.code.toByte()
            out[13] = 'm'.code.toByte()
            out[14] = 't'.code.toByte()
            out[15] = ' '.code.toByte()
            writeIntLe(out, 16, 16) // Subchunk1Size (16 for PCM)
            writeShortLe(out, 20, 1) // AudioFormat (1 = PCM)
            writeShortLe(out, 22, CHANNELS.toShort())
            writeIntLe(out, 24, sampleRate)
            writeIntLe(out, 28, byteRate)
            writeShortLe(out, 32, (CHANNELS * (BITS_PER_SAMPLE / 8)).toShort())
            writeShortLe(out, 34, BITS_PER_SAMPLE.toShort())

            // data subchunk
            out[36] = 'd'.code.toByte()
            out[37] = 'a'.code.toByte()
            out[38] = 't'.code.toByte()
            out[39] = 'a'.code.toByte()
            writeIntLe(out, 40, pcmData.size)

            System.arraycopy(pcmData, 0, out, 44, pcmData.size)
            return out
        }

        private fun writeIntLe(buf: ByteArray, offset: Int, value: Int) {
            buf[offset] = (value and 0xFF).toByte()
            buf[offset + 1] = ((value shr 8) and 0xFF).toByte()
            buf[offset + 2] = ((value shr 16) and 0xFF).toByte()
            buf[offset + 3] = ((value shr 24) and 0xFF).toByte()
        }

        private fun writeShortLe(buf: ByteArray, offset: Int, value: Short) {
            val v = value.toInt()
            buf[offset] = (v and 0xFF).toByte()
            buf[offset + 1] = ((v shr 8) and 0xFF).toByte()
        }
    }
}
