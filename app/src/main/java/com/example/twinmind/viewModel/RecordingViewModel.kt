package com.example.twinmind.viewModel

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.twinmind.model.RecordingState
import com.example.twinmind.model.local.MeetingEntity
import com.example.twinmind.model.mockAPI.MockTranscriptRequest
import com.example.twinmind.networking.TwinMindApi
import com.example.twinmind.roomLocal.TwinMindDao
import com.example.twinmind.service.ChunkedAudioRecorder
import com.example.twinmind.service.RecordingService
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class RecordingViewModel @Inject constructor(
    private val api: TwinMindApi,
    private val dao: TwinMindDao,
    private val audioRecorder: ChunkedAudioRecorder,
    @ApplicationContext private val context: Context
) : ViewModel() {

    // Unique ID for the current session
    var currentMeetingId: String? = null
        private set

    // Expose the raw hardware state from our Singleton Recorder
    val recordingState = audioRecorder.recordingState

    // UI State for the Timer
    private val _timerText = MutableStateFlow("00:00")
    val timerText = _timerText.asStateFlow()

    private var timerJob: Job? = null
    private var elapsedSeconds = 0L

    // Live-updating Transcript from Room!
    private val _liveTranscript = MutableStateFlow("")
    val liveTranscript = _liveTranscript.asStateFlow()

    init {
        // Observe hardware state to control our UI timer
        viewModelScope.launch {
            recordingState.collect { state ->
                when (state) {
                    is RecordingState.Recording -> startUITimer()
                    is RecordingState.PausedPhoneCall,
                    is RecordingState.PausedAudioFocus -> stopUITimer() // Pause timer
                    is RecordingState.Stopped,
                    is RecordingState.Error -> {
                        stopUITimer()
                        finalizeMeetingInDb()
                    }
                    else -> stopUITimer()
                }
            }
        }
    }

    fun startRecording() {
        val meetingId = "mtg_${UUID.randomUUID().toString().take(8)}"
        currentMeetingId = meetingId
        elapsedSeconds = 0
        _timerText.value = "00:00"
        _liveTranscript.value = ""

        viewModelScope.launch {
            val newMeeting = MeetingEntity(
                id = meetingId,
                title = "Meeting on ${SimpleDateFormat("MMM dd, yyyy").format(Date())}",
                status = "Recording"
            )
            dao.insertMeeting(newMeeting)

            // 2. Start observing chunks as they finish transcribing
            observeTranscript(meetingId)

            // 3. Start the Foreground Service (which handles the actual mic & notifications)
            val serviceIntent = Intent(context, RecordingService::class.java).apply {
                action = RecordingService.ACTION_START
                putExtra(RecordingService.EXTRA_MEETING_ID, meetingId)
            }
            ContextCompat.startForegroundService(context, serviceIntent)
        }
    }

    fun stopRecording() {
        // Send stop command to the Foreground Service
        val serviceIntent = Intent(context, RecordingService::class.java).apply {
            action = RecordingService.ACTION_STOP
        }
        context.startService(serviceIntent)

        viewModelScope.launch {
            try {
                _liveTranscript.value = "Fetching transcription from API..."

                val response = api.transcribeAudioChunk(
                    request = MockTranscriptRequest("final_chunk", System.currentTimeMillis())
                )

                // Assign the text directly from the API to the UI StateFlow
                _liveTranscript.value = response.text

            } catch (e: Exception) {
                _liveTranscript.value = "Error fetching transcript: ${e.message}"
            }
        }
    }

    private fun observeTranscript(meetingId: String) {
        viewModelScope.launch {
            // This Flow updates automatically every time the WorkManager saves a transcribed chunk!
            dao.getChunksForMeeting(meetingId).collect { chunks ->
                val text = chunks
                    .filter { it.isTranscribed } // Only grab finished chunks
                    .joinToString(" ") { it.transcriptText ?: "" }


            }
        }
    }

    private fun startUITimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000)
                elapsedSeconds++
                _timerText.value = formatTime(elapsedSeconds)
            }
        }
    }

    private fun stopUITimer() {
        timerJob?.cancel()
    }

    private fun finalizeMeetingInDb() {

    }

    private fun formatTime(seconds: Long): String {
        val minutes = seconds / 60
        val remainingSeconds = seconds % 60
        return String.format("%02d:%02d", minutes, remainingSeconds)
    }
}