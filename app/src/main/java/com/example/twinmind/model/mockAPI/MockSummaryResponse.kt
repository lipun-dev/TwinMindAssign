package com.example.twinmind.model.mockAPI

data class MockSummaryResponse(
    val id: String,
    val meeting_id: String,
    val title: String,
    val summary: String,
    val action_items: List<String>,
    val key_points: List<String>
)