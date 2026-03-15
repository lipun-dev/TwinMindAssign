package com.example.twinmind.service

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.StatFs
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.twinmind.model.RecordingState
import com.example.twinmind.model.local.AudioChunkEntity
import com.example.twinmind.roomLocal.TwinMindDao
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.sqrt

@Singleton
class ChunkedAudioRecorder @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: TwinMindDao
) {

    private val _recordingState = MutableStateFlow<RecordingState>(RecordingState.Idle)
    val recordingState: StateFlow<RecordingState> = _recordingState.asStateFlow()

    private val outputDirectory = File(context.filesDir, "audio_chunks").apply { mkdirs() }
    // Standard for Speech-to-Text (Whisper/Gemini)
    private val sampleRate = 16000
    private val channelConfig = AudioFormat.CHANNEL_IN_MONO
    private val audioFormat = AudioFormat.ENCODING_PCM_16BIT
    private val bytesPerSample = 2
    private val bytesPerSecond = sampleRate * bytesPerSample

    // Chunking Math
    private val chunkSizeInBytes = bytesPerSecond * 30
    private val overlapSizeInBytes = bytesPerSecond * 2

    private var audioRecord: AudioRecord? = null
    private var isRecording = false
    private var silenceFramesCount = 0

    private val recorderScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var recordingJob: Job? = null

    @SuppressLint("MissingPermission") // Handle permissions in UI before calling
    fun startRecording(meetingId: String) {

        if (isStorageLow()) {
            _recordingState.value = RecordingState.Error("Recording stopped - Low storage")
            return
        }
        val minBufferSize = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat)
        val bufferSize = maxOf(minBufferSize, bytesPerSecond / 2) // Half-second buffer

        audioRecord = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            sampleRate, channelConfig, audioFormat, bufferSize
        )

        audioRecord?.startRecording()
        isRecording = true
        _recordingState.value = RecordingState.Recording

        // CRITICAL FIX: Launch on a background thread to prevent ANRs
        recordingJob = recorderScope.launch {
            processAudioStream(meetingId, bufferSize)
        }
    }

    private fun processAudioStream(meetingId: String, bufferSize: Int) {
        val buffer = ByteArray(bufferSize)
        var currentChunkBytesWritten = 0
        var chunkIndex = 0

        // Circular buffer to hold the last 2 seconds for overlap
        var overlapBuffer = ByteArray(overlapSizeInBytes)
        var currentOutputStream = createNewChunkFile(meetingId, chunkIndex)

        while (isRecording) {
            val bytesRead = audioRecord?.read(buffer, 0, buffer.size) ?: 0
            if (bytesRead > 0) {

                if (isStorageLow()) {
                    stopRecording()
                    break
                }
                // 1. Silence Detection
                checkSilence(buffer, bytesRead)

                // 2. Write to current chunk file
                currentOutputStream.write(buffer, 0, bytesRead)
                currentChunkBytesWritten += bytesRead

                // 3. Maintain the 2-second overlap buffer
                updateOverlapBuffer(overlapBuffer, buffer, bytesRead)

                // 4. Check if we reached 30 seconds
                if (currentChunkBytesWritten >= chunkSizeInBytes) {
                    currentOutputStream.close()

                    val savedFilePath = currentOutputStream.fd.toString()

                    // Finalize the current chunk file
                    val finalFile = File(outputDirectory, "${meetingId}_chunk_$chunkIndex.pcm")

                    // CRITICAL FIX: Launch DB IO in a separate child coroutine
                    // so it doesn't block the microphone reading loop causing dropped audio frames
                    recorderScope.launch {
                        finalizeChunkAndUpload(meetingId, finalFile.absolutePath, chunkIndex)
                    }

                    // Start new chunk
                    chunkIndex++
                    currentOutputStream = createNewChunkFile(meetingId, chunkIndex)

                    // Write the 2-second overlap to the beginning of the NEW file
                    currentOutputStream.write(overlapBuffer)
                    currentChunkBytesWritten = overlapBuffer.size
                }
            }
        }
        currentOutputStream.close()
    }

    private suspend fun finalizeChunkAndUpload(meetingId: String, filePath: String, sequence: Int) {
        val chunkEntity = AudioChunkEntity(
            meetingId = meetingId,
            filePath = filePath,
            sequenceNumber = sequence
        )
        dao.insertAudioChunk(chunkEntity)

        val uploadWorkRequest = OneTimeWorkRequestBuilder<TranscriptionWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            "transcribe_chunk_${System.currentTimeMillis()}", // Unique ID based on time
            ExistingWorkPolicy.APPEND_OR_REPLACE,
            uploadWorkRequest
        )
    }

    private fun isStorageLow(): Boolean {
        val stat = StatFs(outputDirectory.path)
        val bytesAvailable = stat.blockSizeLong * stat.availableBlocksLong
        val megabytesAvailable = bytesAvailable / (1024 * 1024)
        return megabytesAvailable < 50 // Stop if less than 50MB
    }

    private fun checkSilence(buffer: ByteArray, bytesRead: Int) {
        var sum = 0.0
        for (i in 0 until bytesRead step 2) {
            // Convert two bytes to a 16-bit short
            val sample = ((buffer[i + 1].toInt() shl 8) or (buffer[i].toInt() and 0xFF)).toShort()
            sum += sample * sample
        }
        val rms = sqrt(sum / (bytesRead / 2))

        // Adjust threshold based on testing (usually 30-50 for absolute silence)
        if (rms < 50) {
            silenceFramesCount++
            // If silent for ~10 seconds (approx 20 buffer reads if buffer is 0.5s)
            if (silenceFramesCount >= 20) {
                _recordingState.value = RecordingState.SilenceWarning
                silenceFramesCount = 0 // Reset after warning
            }
        } else {
            silenceFramesCount = 0
            if (_recordingState.value is RecordingState.SilenceWarning) {
                _recordingState.value = RecordingState.Recording // Resume normal state
            }
        }
    }

    private fun updateOverlapBuffer(overlapBuffer: ByteArray, newBuffer: ByteArray, bytesRead: Int) {
        // Shift existing data left, append new data to the right
        // (Simplified logic: in production, use System.arraycopy for exact byte shifting)
        val shiftAmount = minOf(bytesRead, overlapBuffer.size)
        System.arraycopy(overlapBuffer, shiftAmount, overlapBuffer, 0, overlapBuffer.size - shiftAmount)
        val newBufferStart = maxOf(0, bytesRead - shiftAmount)
        System.arraycopy(newBuffer, maxOf(0, bytesRead - overlapBuffer.size), overlapBuffer, overlapBuffer.size - shiftAmount, shiftAmount)
    }

    private fun createNewChunkFile(meetingId: String, index: Int): FileOutputStream {
        val file = File(outputDirectory, "${meetingId}_chunk_$index.pcm")
        return FileOutputStream(file)
    }

    fun pauseRecording(reason: RecordingState) {
        isRecording = false
        audioRecord?.stop()
        _recordingState.value = reason
    }

    fun resumeRecording() {
        if (!isRecording && audioRecord?.state == AudioRecord.STATE_INITIALIZED) {
            audioRecord?.startRecording()
            isRecording = true
            _recordingState.value = RecordingState.Recording
            // Note: In a complete implementation, you'd resume the loop here.
        }
    }

    fun stopRecording() {
        isRecording = false
        recordingJob?.cancel()
        audioRecord?.stop()
        audioRecord?.release()
        audioRecord = null
        _recordingState.value = RecordingState.Stopped

    }
}