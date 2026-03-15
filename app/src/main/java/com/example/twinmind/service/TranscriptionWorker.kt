package com.example.twinmind.service

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.twinmind.model.mockAPI.MockTranscriptRequest
import com.example.twinmind.networking.TwinMindApi
import com.example.twinmind.roomLocal.TwinMindDao
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.io.File

@HiltWorker
class TranscriptionWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val dao: TwinMindDao,
    private val api: TwinMindApi
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        // 1. Get the next chunk that hasn't been transcribed yet
        val pendingChunk = dao.getNextPendingChunk() ?: return Result.success()

        return try {
            val file = File(pendingChunk.filePath)
            if (!file.exists()) {
                // If file is missing, we skip to prevent an infinite crash loop
                return Result.failure()
            }

            // 2. Prepare the file for Retrofit
            val request = MockTranscriptRequest(
                chunkId = "chunk_${pendingChunk.sequenceNumber}",
                timestamp = System.currentTimeMillis()
            )
            val response = api.transcribeAudioChunk(request)

            // 4. Update the Single Source of Truth (Room)
            val updatedChunk = pendingChunk.copy(
                isTranscribed = true,
                transcriptText = response.text
            )
            dao.updateChunk(updatedChunk)

            // 5. Success! WorkManager will run the next enqueued chunk automatically.
            Result.success()

        } catch (e: Exception) {
            e.printStackTrace()
            // CRITICAL: This satisfies the "Retry" requirement.
            // WorkManager will use exponential backoff to try again later.
            Result.retry()
        }
    }
}