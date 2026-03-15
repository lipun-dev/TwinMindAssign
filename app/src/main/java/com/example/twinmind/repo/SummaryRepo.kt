package com.example.twinmind.repo

import android.util.Log
import com.example.twinmind.networking.TwinMindApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import javax.inject.Inject
import javax.inject.Singleton

data class StreamingSummaryState(
    val isLoading: Boolean = false,
    val title: String? = null,
    val summary: String? = null,
    val actionItems: List<String>? = null,
    val keyPoints: List<String>? = null,
    val error: String? = null
)

@Singleton
class SummaryRepository @Inject constructor(
    private val api: TwinMindApi
) {
    // This Flow will simulate a Server-Sent Event (SSE) stream
    fun streamSummary(fullTranscript: String): Flow<StreamingSummaryState> = flow {
        // Initial Loading State
        emit(StreamingSummaryState(isLoading = true))

        try {
            // 1. Fetch the full mock payload from MockAPI (Fast)
            val mockResponse = api.getMockSummary()
            Log.d("SummaryRepo", "✅ API response received → title=${mockResponse.title} | summary=${mockResponse.summary?.take(40)} | actionItems=${mockResponse.action_items?.size} | keyPoints=${mockResponse.key_points?.size}")

            // 2. Emit title

            // 2. Simulate streaming the Title (Delay, then emit)
            delay(1000)
            var currentState = StreamingSummaryState(isLoading = false, title = mockResponse.title)
            emit(currentState)

            // 3. Simulate streaming the Summary paragraph
            delay(1500)
            currentState = currentState.copy(summary = mockResponse.summary)
            emit(currentState)

            // 4. Simulate streaming Action Items
            delay(1000)
            currentState = currentState.copy(actionItems = mockResponse.action_items)
            emit(currentState)

            // 5. Simulate streaming Key Points (Final UI state)
            delay(1000)
            currentState = currentState.copy(keyPoints = mockResponse.key_points)
            emit(currentState)

        } catch (e: Exception) {
            // Fulfills the "Show specific error message" requirement
            emit(StreamingSummaryState(
                isLoading = false,
                error = "Failed to generate summary: ${e.localizedMessage}"
            ))
        }
    }.flowOn(Dispatchers.IO) // Ensure network/delays happen on background thread
}