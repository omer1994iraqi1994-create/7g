package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "room_measurements")
data class RoomMeasurementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val avgRsrpDbm: Int,
    val avgRsrqDb: Int?,
    val avgSnrDb: Int?,
    val signalLevel: Int,
    val networkLabel: String,
    val simSlotIndex: Int,
    val carrierName: String,
    val sampleCount: Int,
    val timestampMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "signal_samples")
data class SignalSampleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val rsrpDbm: Int,
    val rsrqDb: Int?,
    val snrDb: Int?,
    val signalLevel: Int,
    val networkLabel: String,
    val simSlotIndex: Int,
    val carrierName: String,
    val isRoaming: Boolean,
    val timestampMillis: Long = System.currentTimeMillis(),
)
