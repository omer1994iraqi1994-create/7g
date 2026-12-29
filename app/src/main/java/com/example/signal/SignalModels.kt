package com.example.signal

/**
 * Safe SIM descriptor with zero sensitive identifiers (no phone number, IMEI, IMSI, or ICCID).
 */
data class SimOption(
    val subscriptionId: Int,
    val slotIndex: Int,
    val carrierName: String,
    val displayLabel: String,
)

enum class NetworkGeneration(val badge: String, val arabicLabel: String) {
    NR_5G("5G", "الجيل الخامس"),
    LTE_4G("4G", "LTE / الجيل الرابع"),
    UMTS_3G("3G", "الجيل الثالث"),
    GSM_2G("2G", "الجيل الثاني"),
    UNKNOWN("—", "غير معروف"),
}

enum class SignalQuality(val arabicLabel: String) {
    EXCELLENT("ممتازة"),
    GOOD("جيدة"),
    FAIR("متوسطة"),
    WEAK("ضعيفة"),
    VERY_WEAK("ضعيفة جداً"),
    UNAVAILABLE("غير متوفرة"),
}

enum class SignalTrend(val arabicLabel: String) {
    STRONGER("أقوى"),
    WEAKER("أضعف"),
    STEADY("ثابتة"),
}

enum class ReadingStatus {
    OK,
    NO_TELEPHONY,
    AIRPLANE_MODE,
    NEEDS_PERMISSION,
    NO_SIGNAL_DATA,
}

/**
 * Represents a real reading obtained directly from Android telephony APIs.
 * Nullable fields indicate the OS/modem did not report that metric (never fabricated).
 */
data class LiveSignalReading(
    val status: ReadingStatus,
    val rsrpDbm: Int? = null,
    val rsrqDb: Int? = null,
    val snrDb: Int? = null,
    val signalLevel: Int = 0, // 0..4
    val networkGeneration: NetworkGeneration = NetworkGeneration.UNKNOWN,
    val networkLabel: String = "غير معروف",
    val carrierName: String = "",
    val simSlotIndex: Int = 0,
    val isRoaming: Boolean = false,
    val timestampMillis: Long = System.currentTimeMillis(),
) {
    val hasRealSignalStrength: Boolean
        get() = status == ReadingStatus.OK && rsrpDbm != null

    val quality: SignalQuality
        get() = classifyRsrp(rsrpDbm, networkGeneration)

    companion object {
        fun classifyRsrp(rsrpDbm: Int?, generation: NetworkGeneration): SignalQuality {
            if (rsrpDbm == null) return SignalQuality.UNAVAILABLE
            return when (generation) {
                NetworkGeneration.UMTS_3G -> when {
                    rsrpDbm >= -75 -> SignalQuality.EXCELLENT
                    rsrpDbm >= -85 -> SignalQuality.GOOD
                    rsrpDbm >= -95 -> SignalQuality.FAIR
                    rsrpDbm >= -105 -> SignalQuality.WEAK
                    else -> SignalQuality.VERY_WEAK
                }
                NetworkGeneration.GSM_2G -> when {
                    rsrpDbm >= -70 -> SignalQuality.EXCELLENT
                    rsrpDbm >= -82 -> SignalQuality.GOOD
                    rsrpDbm >= -92 -> SignalQuality.FAIR
                    rsrpDbm >= -100 -> SignalQuality.WEAK
                    else -> SignalQuality.VERY_WEAK
                }
                else -> when { // LTE / 5G standard RSRP thresholds
                    rsrpDbm >= -85 -> SignalQuality.EXCELLENT
                    rsrpDbm >= -95 -> SignalQuality.GOOD
                    rsrpDbm >= -105 -> SignalQuality.FAIR
                    rsrpDbm >= -115 -> SignalQuality.WEAK
                    else -> SignalQuality.VERY_WEAK
                }
            }
        }
    }
}

enum class DiagnosisSeverity {
    GOOD,
    CAUTION,
    WARNING,
    INFO,
}

enum class DiagnosisActionTarget {
    NONE,
    LOCK_4G,
    FIND_SIGNAL,
    OPEN_PLACES,
    GRANT_PERMISSION,
    OPEN_GUIDE,
}

data class DiagnosisResult(
    val headline: String,
    val reason: String,
    val nextStep: String,
    val severity: DiagnosisSeverity,
    val actionLabel: String?,
    val actionTarget: DiagnosisActionTarget,
    val supportingMetric: String? = null,
)
