package com.example.twinmind.roomLocal

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.twinmind.model.local.AudioChunkEntity
import com.example.twinmind.model.local.MeetingEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TwinMindDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeeting(meeting: MeetingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAudioChunk(chunk: AudioChunkEntity)

    // Used by WorkManager to find the next file to upload
    @Query("SELECT * FROM audio_chunks WHERE isTranscribed = 0 ORDER BY sequenceNumber ASC LIMIT 1")
    suspend fun getNextPendingChunk(): AudioChunkEntity?

    @Update
    suspend fun updateChunk(chunk: AudioChunkEntity)

    // Used to stitch the final transcript together
    @Query("SELECT * FROM audio_chunks WHERE meetingId = :meetingId ORDER BY sequenceNumber ASC")
    fun getChunksForMeeting(meetingId: String): Flow<List<AudioChunkEntity>>
}