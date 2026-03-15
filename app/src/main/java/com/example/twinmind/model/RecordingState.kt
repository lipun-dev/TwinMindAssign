package com.example.twinmind.model

sealed class RecordingState {
    object Idle : RecordingState()
    object Recording : RecordingState()
    object PausedPhoneCall : RecordingState()
    object PausedAudioFocus : RecordingState()
    object Stopped : RecordingState()
    data class Error(val message: String) : RecordingState()
    object SilenceWarning : RecordingState() // "No audio detected"
}