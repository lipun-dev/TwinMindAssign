package com.example.twinmind.model.mockAPI

data class MockTranscriptResponse(
    val id: String,
    val chunk_id: String,
    val text: String,
    val status: String
)