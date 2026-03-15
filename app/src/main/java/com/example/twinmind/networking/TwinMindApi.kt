package com.example.twinmind.networking

import com.example.twinmind.model.mockAPI.MockSummaryResponse
import com.example.twinmind.model.mockAPI.MockTranscriptRequest
import com.example.twinmind.model.mockAPI.MockTranscriptResponse
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface TwinMindApi {
    // We send a simple JSON POST request instead of Multipart for the mock
    @POST("transcripts")
    suspend fun transcribeAudioChunk(@Body request: MockTranscriptRequest): MockTranscriptResponse

    // Fetch the summary we configured in MockAPI
    @GET("summaries/1")
    suspend fun getMockSummary(): MockSummaryResponse
}