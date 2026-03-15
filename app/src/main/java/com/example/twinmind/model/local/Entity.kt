package com.example.twinmind.model.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "meetings")
data class MeetingEntity(
    @PrimaryKey val id: String,
    val title: String,
    val status: String, // "Recording", "Transcribing", "Completed", "Error"
    val createdAt: Long = System.currentTimeMillis()
)

// data/local/entity/AudioChunkEntity.kt
@Entity(
    tableName = "audio_chunks",
    foreignKeys = [ForeignKey(
        entity = MeetingEntity::class,
        parentColumns = ["id"],
        childColumns = ["meetingId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("meetingId")]
)
data class AudioChunkEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val meetingId: String,
    val filePath: String,
    val sequenceNumber: Int,       // CRITICAL: Ensures transcript stays in order
    val isTranscribed: Boolean = false,
    val transcriptText: String? = null
)