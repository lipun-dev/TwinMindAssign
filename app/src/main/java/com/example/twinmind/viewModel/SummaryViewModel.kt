package com.example.twinmind.viewModel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.twinmind.repo.StreamingSummaryState
import com.example.twinmind.repo.SummaryRepository
import com.example.twinmind.roomLocal.TwinMindDao
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SummaryViewModel @Inject constructor(
    private val repository: SummaryRepository,
    private val dao: TwinMindDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(StreamingSummaryState())
    val uiState: StateFlow<StreamingSummaryState> = _uiState.asStateFlow()

    // We keep track of whether we've started generating to avoid re-triggering on recomposition
    private var hasStartedGenerating = false

    fun checkAndGenerateSummary(meetingId: String) {
        if (hasStartedGenerating) return
        hasStartedGenerating = true

        viewModelScope.launch {
            // 1. Get the full transcript from Room (Single Source of Truth)

            val fullTranscript = "Transcript data"

            Log.d("SummaryViewModel","summaryGenerationCalled")
            // 2. Trigger the Repository Flow and collect the streaming emissions
            repository.streamSummary(fullTranscript).collect { streamingState ->

                _uiState.value = streamingState
            }
        }
    }

    fun retryGeneration(meetingId: String) {
        hasStartedGenerating = false
        checkAndGenerateSummary(meetingId)
    }
}