package com.notalarm.app.core.media

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.sqrt

data class VoiceRecorderState(
    val isRecording: Boolean = false,
    val isPaused: Boolean = false,
    val elapsedMs: Long = 0L,
    val liveAmplitudes: List<Float> = emptyList(),
    val errorMessage: String? = null
)

data class RecordedAudioResult(
    val filePath: String,
    val durationMs: Long,
    val waveformCsv: String
)

@Singleton
class VoiceRecorderManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val mediaStorageManager: MediaStorageManager
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var recorder: MediaRecorder? = null
    private var currentFile: File? = null
    private var meterJob: Job? = null

    private var accumulatedElapsedMs = 0L
    private var activeSegmentStartedMs = 0L
    private val allSamples = mutableListOf<Float>()

    private val _state = MutableStateFlow(VoiceRecorderState())
    val state: StateFlow<VoiceRecorderState> = _state.asStateFlow()

    fun startRecording(): Boolean {
        if (_state.value.isRecording) return true
        val outputFile = mediaStorageManager.createAudioOutputFile()
        val instance = createRecorderInstance()

        return try {
            instance.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(96_000)
                setAudioSamplingRate(44_100)
                setOutputFile(outputFile.absolutePath)
                prepare()
                start()
            }
            recorder = instance
            currentFile = outputFile
            accumulatedElapsedMs = 0L
            activeSegmentStartedMs = System.currentTimeMillis()
            allSamples.clear()
            _state.value = VoiceRecorderState(
                isRecording = true,
                isPaused = false,
                elapsedMs = 0L,
                liveAmplitudes = emptyList()
            )
            startMetering()
            true
        } catch (e: Exception) {
            runCatching { instance.release() }
            outputFile.delete()
            recorder = null
            currentFile = null
            _state.value = VoiceRecorderState(
                errorMessage = "Ses kaydı başlatılamadı: ${e.localizedMessage ?: "Bilinmeyen hata"}"
            )
            false
        }
    }

    fun togglePause() {
        val rec = recorder ?: return
        val current = _state.value
        if (!current.isRecording) return

        runCatching {
            if (current.isPaused) {
                rec.resume()
                activeSegmentStartedMs = System.currentTimeMillis()
                _state.value = current.copy(isPaused = false)
            } else {
                rec.pause()
                accumulatedElapsedMs += (System.currentTimeMillis() - activeSegmentStartedMs)
                _state.value = current.copy(isPaused = true, elapsedMs = accumulatedElapsedMs)
            }
        }
    }

    fun stopAndSave(): RecordedAudioResult? {
        val rec = recorder ?: return null
        val file = currentFile ?: return null
        meterJob?.cancel()
        meterJob = null

        val current = _state.value
        val totalDuration = if (current.isPaused) {
            accumulatedElapsedMs
        } else {
            accumulatedElapsedMs + (System.currentTimeMillis() - activeSegmentStartedMs)
        }.coerceAtLeast(300L)

        val stoppedCleanly = runCatching {
            rec.stop()
            true
        }.getOrDefault(false)
        runCatching { rec.release() }

        recorder = null
        currentFile = null
        val waveformCsv = downsampleWaveform(allSamples, TARGET_BARS)
            .joinToString(",") { String.format(Locale.US, "%.2f", it) }
        allSamples.clear()
        _state.value = VoiceRecorderState()

        if (!stoppedCleanly || !file.exists() || file.length() == 0L) {
            file.delete()
            return null
        }

        return RecordedAudioResult(
            filePath = file.absolutePath,
            durationMs = totalDuration,
            waveformCsv = waveformCsv
        )
    }

    fun cancelRecording() {
        meterJob?.cancel()
        meterJob = null
        runCatching { recorder?.stop() }
        runCatching { recorder?.release() }
        recorder = null
        currentFile?.delete()
        currentFile = null
        allSamples.clear()
        _state.value = VoiceRecorderState()
    }

    private fun startMetering() {
        meterJob?.cancel()
        meterJob = scope.launch {
            while (isActive && _state.value.isRecording) {
                val st = _state.value
                if (!st.isPaused) {
                    val rawAmp = runCatching { recorder?.maxAmplitude ?: 0 }.getOrDefault(0)
                    val normalized = sqrt((rawAmp / 32767f).coerceIn(0f, 1f)).coerceIn(0.08f, 1f)
                    allSamples.add(normalized)
                    val elapsed = accumulatedElapsedMs + (System.currentTimeMillis() - activeSegmentStartedMs)
                    _state.value = st.copy(
                        elapsedMs = elapsed,
                        liveAmplitudes = allSamples.takeLast(LIVE_WINDOW_BARS)
                    )
                }
                delay(80L)
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun createRecorderInstance(): MediaRecorder {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            MediaRecorder()
        }
    }

    private fun downsampleWaveform(samples: List<Float>, targetCount: Int): List<Float> {
        if (samples.isEmpty()) return List(targetCount) { 0.25f }
        if (samples.size <= targetCount) return samples
        val step = samples.size.toFloat() / targetCount.toFloat()
        return List(targetCount) { idx ->
            val start = (idx * step).toInt().coerceIn(0, samples.lastIndex)
            val end = (((idx + 1) * step).toInt()).coerceIn(start + 1, samples.size)
            samples.subList(start, end).maxOrNull() ?: 0.2f
        }
    }

    companion object {
        private const val LIVE_WINDOW_BARS = 44
        private const val TARGET_BARS = 32
    }
}
