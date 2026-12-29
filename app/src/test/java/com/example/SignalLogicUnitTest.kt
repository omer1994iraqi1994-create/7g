package com.example

import com.example.data.SignalSampleEntity
import com.example.reminder.SignalHaptics
import com.example.signal.DiagnosisActionTarget
import com.example.signal.DiagnosisSeverity
import com.example.signal.LiveSignalReading
import com.example.signal.NetworkGeneration
import com.example.signal.ReadingStatus
import com.example.signal.SignalDiagnosisEngine
import com.example.signal.SignalQuality
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SignalLogicUnitTest {

    @Test
    fun classifyRsrp_matchesLteThresholds() {
        assertEquals(SignalQuality.EXCELLENT, LiveSignalReading.classifyRsrp(-80, NetworkGeneration.LTE_4G))
        assertEquals(SignalQuality.GOOD, LiveSignalReading.classifyRsrp(-92, NetworkGeneration.LTE_4G))
        assertEquals(SignalQuality.FAIR, LiveSignalReading.classifyRsrp(-102, NetworkGeneration.LTE_4G))
        assertEquals(SignalQuality.WEAK, LiveSignalReading.classifyRsrp(-112, NetworkGeneration.LTE_4G))
        assertEquals(SignalQuality.VERY_WEAK, LiveSignalReading.classifyRsrp(-121, NetworkGeneration.LTE_4G))
        assertEquals(SignalQuality.UNAVAILABLE, LiveSignalReading.classifyRsrp(null, NetworkGeneration.LTE_4G))
    }

    @Test
    fun diagnosis_detects3GFallback() {
        val reading = LiveSignalReading(
            status = ReadingStatus.OK,
            rsrpDbm = -88,
            signalLevel = 3,
            networkGeneration = NetworkGeneration.UMTS_3G,
            networkLabel = "3G H+",
        )
        val result = SignalDiagnosisEngine.diagnose(
            reading = reading,
            recentSamples = emptyList(),
            hasLocationPermission = true,
            hasPhoneStatePermission = true,
        )
        assertEquals(DiagnosisSeverity.WARNING, result.severity)
        assertEquals(DiagnosisActionTarget.LOCK_4G, result.actionTarget)
    }

    @Test
    fun diagnosis_detectsInterferenceWhenRsrpGoodButRsrqPoor() {
        val reading = LiveSignalReading(
            status = ReadingStatus.OK,
            rsrpDbm = -88,
            rsrqDb = -18,
            snrDb = -2,
            signalLevel = 3,
            networkGeneration = NetworkGeneration.LTE_4G,
            networkLabel = "4G LTE",
        )
        val result = SignalDiagnosisEngine.diagnose(
            reading = reading,
            recentSamples = emptyList(),
            hasLocationPermission = true,
            hasPhoneStatePermission = true,
        )
        assertEquals(DiagnosisSeverity.CAUTION, result.severity)
        assertEquals(DiagnosisActionTarget.OPEN_PLACES, result.actionTarget)
    }

    @Test
    fun diagnosis_detectsUnstableHistoryFromRealSamples() {
        val reading = LiveSignalReading(
            status = ReadingStatus.OK,
            rsrpDbm = -92,
            rsrqDb = -10,
            snrDb = 12,
            signalLevel = 3,
            networkGeneration = NetworkGeneration.LTE_4G,
            networkLabel = "4G LTE",
        )
        val samples = listOf(-80, -108, -82, -110, -85, -105).mapIndexed { i, dbm ->
            SignalSampleEntity(
                rsrpDbm = dbm,
                rsrqDb = -10,
                snrDb = 10,
                signalLevel = 2,
                networkLabel = "4G LTE",
                simSlotIndex = 0,
                carrierName = "Carrier",
                isRoaming = false,
                timestampMillis = 1000L * (i + 1),
            )
        }
        val result = SignalDiagnosisEngine.diagnose(
            reading = reading,
            recentSamples = samples,
            hasLocationPermission = true,
            hasPhoneStatePermission = true,
        )
        assertEquals(DiagnosisActionTarget.LOCK_4G, result.actionTarget)
        assertEquals(DiagnosisSeverity.CAUTION, result.severity)
    }

    @Test
    fun diagnosis_handlesMissingPermissionHonestly() {
        val reading = LiveSignalReading(status = ReadingStatus.NEEDS_PERMISSION)
        val result = SignalDiagnosisEngine.diagnose(
            reading = reading,
            recentSamples = emptyList(),
            hasLocationPermission = false,
            hasPhoneStatePermission = false,
        )
        assertEquals(DiagnosisActionTarget.GRANT_PERMISSION, result.actionTarget)
        assertEquals(DiagnosisSeverity.INFO, result.severity)
    }

    @Test
    fun haptics_normalizationIncreasesWithStrongerSignal() {
        val weak = SignalHaptics.normalizeRsrp(-120)
        val mid = SignalHaptics.normalizeRsrp(-95)
        val strong = SignalHaptics.normalizeRsrp(-70)
        assertTrue(weak < mid)
        assertTrue(mid < strong)
    }
}
