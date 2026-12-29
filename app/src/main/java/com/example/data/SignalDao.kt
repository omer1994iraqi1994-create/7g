package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SignalDao {
    @Query("SELECT * FROM room_measurements ORDER BY avgRsrpDbm DESC, timestampMillis DESC")
    fun observeRoomsSortedByStrength(): Flow<List<RoomMeasurementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoom(room: RoomMeasurementEntity)

    @Query("DELETE FROM room_measurements WHERE id = :id")
    suspend fun deleteRoomById(id: Long)

    @Query("SELECT * FROM signal_samples ORDER BY timestampMillis ASC")
    fun observeAllSamples(): Flow<List<SignalSampleEntity>>

    @Query("SELECT * FROM signal_samples WHERE timestampMillis >= :sinceMillis ORDER BY timestampMillis ASC")
    fun observeSamplesSince(sinceMillis: Long): Flow<List<SignalSampleEntity>>

    @Insert
    suspend fun insertSample(sample: SignalSampleEntity)

    @Query("DELETE FROM signal_samples WHERE timestampMillis < :olderThanMillis")
    suspend fun pruneSamplesOlderThan(olderThanMillis: Long)

    @Query("DELETE FROM signal_samples")
    suspend fun clearAllSamples()
}
