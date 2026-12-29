package com.example.signal

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.telephony.CellInfo
import android.telephony.CellInfoGsm
import android.telephony.CellInfoLte
import android.telephony.CellInfoNr
import android.telephony.CellInfoWcdma
import android.telephony.CellSignalStrengthGsm
import android.telephony.CellSignalStrengthLte
import android.telephony.CellSignalStrengthNr
import android.telephony.CellSignalStrengthWcdma
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.Executors
import kotlin.coroutines.resume

/**
 * Reads ONLY real cellular signal metrics from Android telephony APIs (API 29+).
 *
 * Strict privacy guarantees:
 * - Never reads IMEI / MEID / deviceId.
 * - Never reads IMSI / subscriberId.
 * - Never reads ICCID / SIM serial number.
 * - Never reads phone number (line1Number / SubscriptionInfo.number).
 * - Never fabricates or mocks any signal value.
 */
class CellularSignalMonitor(private val context: Context) {

    private val cellExecutor = Executors.newSingleThreadExecutor()

    fun hasLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasPhoneStatePermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_PHONE_STATE,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasTelephonyFeature(): Boolean {
        return context.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)
    }

    fun isAirplaneModeOn(): Boolean {
        return try {
            Settings.Global.getInt(
                context.contentResolver,
                Settings.Global.AIRPLANE_MODE_ON,
                0,
            ) == 1
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Returns safe SIM slot options (slot index + carrier/display label only).
     */
    @SuppressLint("MissingPermission")
    fun getActiveSims(): List<SimOption> {
        if (!hasPhoneStatePermission() || !hasTelephonyFeature()) return emptyList()
        val subManager = context.getSystemService(SubscriptionManager::class.java) ?: return emptyList()
        return try {
            val list = subManager.activeSubscriptionInfoList.orEmpty()
            list.map { info ->
                val slotNumber = info.simSlotIndex + 1
                val rawCarrier = info.carrierName?.toString()?.trim().orEmpty()
                    .ifEmpty { info.displayName?.toString()?.trim().orEmpty() }
                val label = if (rawCarrier.isNotEmpty()) {
                    "شريحة $slotNumber • $rawCarrier"
                } else {
                    "الشريحة $slotNumber"
                }
                SimOption(
                    subscriptionId = info.subscriptionId,
                    slotIndex = info.simSlotIndex,
                    carrierName = rawCarrier,
                    displayLabel = label,
                )
            }
        } catch (_: SecurityException) {
            emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    @SuppressLint("MissingPermission")
    fun readCurrentSignal(selectedSubId: Int?): LiveSignalReading {
        if (isAirplaneModeOn()) {
            return LiveSignalReading(status = ReadingStatus.AIRPLANE_MODE)
        }
        if (!hasTelephonyFeature()) {
            return LiveSignalReading(status = ReadingStatus.NO_TELEPHONY)
        }
        val baseTm = context.getSystemService(TelephonyManager::class.java)
            ?: return LiveSignalReading(status = ReadingStatus.NO_TELEPHONY)

        val tm = resolveTelephonyManager(baseTm, selectedSubId)
        val simSlotIndex = resolveSlotIndex(selectedSubId)
        val carrierName = safeCarrierName(tm)
        val isRoaming = try {
            tm.serviceState?.roaming ?: tm.isNetworkRoaming
        } catch (_: Exception) {
            false
        }

        val networkTypeInt = readNetworkType(tm)
        val (generationFromType, labelFromType) = mapNetworkType(networkTypeInt)

        // 1. Prefer registered CellInfo when ACCESS_FINE_LOCATION is granted.
        if (hasLocationPermission()) {
            val cellList = try {
                tm.allCellInfo
            } catch (_: SecurityException) {
                null
            } catch (_: Exception) {
                null
            }
            val parsedFromCell = parseRegisteredCellInfo(
                cellList = cellList,
                fallbackGeneration = generationFromType,
                fallbackLabel = labelFromType,
                carrierName = carrierName,
                simSlotIndex = simSlotIndex,
                isRoaming = isRoaming,
            )
            if (parsedFromCell != null) return parsedFromCell
        }

        // 2. Fallback to TelephonyManager.signalStrength (available on API 29+ without location on many OEMs).
        val parsedFromSignalStrength = parseSignalStrengthObject(
            tm = tm,
            fallbackGeneration = generationFromType,
            fallbackLabel = labelFromType,
            carrierName = carrierName,
            simSlotIndex = simSlotIndex,
            isRoaming = isRoaming,
        )
        if (parsedFromSignalStrength != null) return parsedFromSignalStrength

        return if (!hasLocationPermission()) {
            LiveSignalReading(
                status = ReadingStatus.NEEDS_PERMISSION,
                networkGeneration = generationFromType,
                networkLabel = labelFromType,
                carrierName = carrierName,
                simSlotIndex = simSlotIndex,
                isRoaming = isRoaming,
            )
        } else {
            LiveSignalReading(
                status = ReadingStatus.NO_SIGNAL_DATA,
                networkGeneration = generationFromType,
                networkLabel = labelFromType,
                carrierName = carrierName,
                simSlotIndex = simSlotIndex,
                isRoaming = isRoaming,
            )
        }
    }

    /**
     * Requests a fresh modem reading via requestCellInfoUpdate (API 29+) when location permission is granted,
     * falling back immediately to readCurrentSignal() otherwise.
     */
    @SuppressLint("MissingPermission")
    suspend fun requestFreshSignal(selectedSubId: Int?): LiveSignalReading {
        if (isAirplaneModeOn()) return LiveSignalReading(status = ReadingStatus.AIRPLANE_MODE)
        if (!hasTelephonyFeature()) return LiveSignalReading(status = ReadingStatus.NO_TELEPHONY)
        if (!hasLocationPermission()) return readCurrentSignal(selectedSubId)

        val baseTm = context.getSystemService(TelephonyManager::class.java)
            ?: return LiveSignalReading(status = ReadingStatus.NO_TELEPHONY)
        val tm = resolveTelephonyManager(baseTm, selectedSubId)
        val simSlotIndex = resolveSlotIndex(selectedSubId)
        val carrierName = safeCarrierName(tm)
        val isRoaming = try {
            tm.serviceState?.roaming ?: tm.isNetworkRoaming
        } catch (_: Exception) {
            false
        }
        val (gen, label) = mapNetworkType(readNetworkType(tm))

        return suspendCancellableCoroutine { cont ->
            try {
                tm.requestCellInfoUpdate(
                    cellExecutor,
                    object : TelephonyManager.CellInfoCallback() {
                        override fun onCellInfo(cellInfo: MutableList<CellInfo>) {
                            if (!cont.isActive) return
                            val parsed = parseRegisteredCellInfo(
                                cellList = cellInfo,
                                fallbackGeneration = gen,
                                fallbackLabel = label,
                                carrierName = carrierName,
                                simSlotIndex = simSlotIndex,
                                isRoaming = isRoaming,
                            )
                            cont.resume(parsed ?: readCurrentSignal(selectedSubId))
                        }

                        override fun onError(errorCode: Int, detail: Throwable?) {
                            if (!cont.isActive) return
                            cont.resume(readCurrentSignal(selectedSubId))
                        }
                    },
                )
            } catch (_: SecurityException) {
                if (cont.isActive) cont.resume(readCurrentSignal(selectedSubId))
            } catch (_: Exception) {
                if (cont.isActive) cont.resume(readCurrentSignal(selectedSubId))
            }
        }
    }

    private fun resolveTelephonyManager(baseTm: TelephonyManager, selectedSubId: Int?): TelephonyManager {
        return if (selectedSubId != null && selectedSubId >= 0) {
            try {
                baseTm.createForSubscriptionId(selectedSubId)
            } catch (_: Exception) {
                baseTm
            }
        } else {
            val defaultDataSub = SubscriptionManager.getDefaultDataSubscriptionId()
            if (defaultDataSub != SubscriptionManager.INVALID_SUBSCRIPTION_ID) {
                try {
                    baseTm.createForSubscriptionId(defaultDataSub)
                } catch (_: Exception) {
                    baseTm
                }
            } else {
                baseTm
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun resolveSlotIndex(selectedSubId: Int?): Int {
        if (!hasPhoneStatePermission()) return 0
        val subManager = context.getSystemService(SubscriptionManager::class.java) ?: return 0
        return try {
            val info = if (selectedSubId != null && selectedSubId >= 0) {
                subManager.getActiveSubscriptionInfo(selectedSubId)
            } else {
                subManager.activeSubscriptionInfoList?.firstOrNull()
            }
            info?.simSlotIndex ?: 0
        } catch (_: Exception) {
            0
        }
    }

    private fun safeCarrierName(tm: TelephonyManager): String {
        return try {
            tm.networkOperatorName?.trim().orEmpty()
                .ifEmpty { tm.simOperatorName?.trim().orEmpty() }
        } catch (_: Exception) {
            ""
        }
    }

    @SuppressLint("MissingPermission")
    private fun readNetworkType(tm: TelephonyManager): Int {
        if (!hasPhoneStatePermission()) return TelephonyManager.NETWORK_TYPE_UNKNOWN
        return try {
            tm.dataNetworkType
        } catch (_: SecurityException) {
            TelephonyManager.NETWORK_TYPE_UNKNOWN
        } catch (_: Exception) {
            TelephonyManager.NETWORK_TYPE_UNKNOWN
        }
    }

    private fun parseRegisteredCellInfo(
        cellList: List<CellInfo>?,
        fallbackGeneration: NetworkGeneration,
        fallbackLabel: String,
        carrierName: String,
        simSlotIndex: Int,
        isRoaming: Boolean,
    ): LiveSignalReading? {
        val registered = cellList?.filter { it.isRegistered }.orEmpty()
        if (registered.isEmpty()) return null

        // Prefer NR (5G) -> LTE (4G) -> WCDMA (3G) -> GSM (2G)
        val chosen = registered.firstOrNull { it is CellInfoNr }
            ?: registered.firstOrNull { it is CellInfoLte }
            ?: registered.firstOrNull { it is CellInfoWcdma }
            ?: registered.firstOrNull { it is CellInfoGsm }
            ?: return null

        return when (chosen) {
            is CellInfoNr -> {
                val strength = chosen.cellSignalStrength as? CellSignalStrengthNr ?: return null
                val rsrp = validRsrp(strength.ssRsrp)
                val rsrq = validRsrq(strength.ssRsrq)
                val snr = validSnr(strength.ssSinr)
                val level = strength.level.coerceIn(0, 4)
                LiveSignalReading(
                    status = if (rsrp != null) ReadingStatus.OK else ReadingStatus.NO_SIGNAL_DATA,
                    rsrpDbm = rsrp,
                    rsrqDb = rsrq,
                    snrDb = snr,
                    signalLevel = level,
                    networkGeneration = NetworkGeneration.NR_5G,
                    networkLabel = "5G NR",
                    carrierName = carrierName,
                    simSlotIndex = simSlotIndex,
                    isRoaming = isRoaming,
                )
            }
            is CellInfoLte -> {
                val strength = chosen.cellSignalStrength
                val rsrp = validRsrp(strength.rsrp)
                val rsrq = validRsrq(strength.rsrq)
                val snr = validSnr(strength.rssnr)
                val level = strength.level.coerceIn(0, 4)
                val label = if (fallbackGeneration == NetworkGeneration.NR_5G) "5G NSA / LTE" else "4G LTE"
                val gen = if (fallbackGeneration == NetworkGeneration.NR_5G) {
                    NetworkGeneration.NR_5G
                } else {
                    NetworkGeneration.LTE_4G
                }
                LiveSignalReading(
                    status = if (rsrp != null) ReadingStatus.OK else ReadingStatus.NO_SIGNAL_DATA,
                    rsrpDbm = rsrp,
                    rsrqDb = rsrq,
                    snrDb = snr,
                    signalLevel = level,
                    networkGeneration = gen,
                    networkLabel = label,
                    carrierName = carrierName,
                    simSlotIndex = simSlotIndex,
                    isRoaming = isRoaming,
                )
            }
            is CellInfoWcdma -> {
                val strength = chosen.cellSignalStrength
                val dbm = validDbm(strength.dbm)
                val level = strength.level.coerceIn(0, 4)
                LiveSignalReading(
                    status = if (dbm != null) ReadingStatus.OK else ReadingStatus.NO_SIGNAL_DATA,
                    rsrpDbm = dbm,
                    rsrqDb = null,
                    snrDb = null,
                    signalLevel = level,
                    networkGeneration = NetworkGeneration.UMTS_3G,
                    networkLabel = if (fallbackGeneration == NetworkGeneration.UMTS_3G) fallbackLabel else "3G WCDMA",
                    carrierName = carrierName,
                    simSlotIndex = simSlotIndex,
                    isRoaming = isRoaming,
                )
            }
            is CellInfoGsm -> {
                val strength = chosen.cellSignalStrength
                val dbm = validDbm(strength.dbm)
                val level = strength.level.coerceIn(0, 4)
                LiveSignalReading(
                    status = if (dbm != null) ReadingStatus.OK else ReadingStatus.NO_SIGNAL_DATA,
                    rsrpDbm = dbm,
                    rsrqDb = null,
                    snrDb = null,
                    signalLevel = level,
                    networkGeneration = NetworkGeneration.GSM_2G,
                    networkLabel = if (fallbackGeneration == NetworkGeneration.GSM_2G) fallbackLabel else "2G GSM",
                    carrierName = carrierName,
                    simSlotIndex = simSlotIndex,
                    isRoaming = isRoaming,
                )
            }
            else -> null
        }
    }

    private fun parseSignalStrengthObject(
        tm: TelephonyManager,
        fallbackGeneration: NetworkGeneration,
        fallbackLabel: String,
        carrierName: String,
        simSlotIndex: Int,
        isRoaming: Boolean,
    ): LiveSignalReading? {
        val signalStrength = try {
            tm.signalStrength
        } catch (_: Exception) {
            null
        } ?: return null

        val list = signalStrength.cellSignalStrengths
        if (list.isEmpty()) return null

        val nr = list.filterIsInstance<CellSignalStrengthNr>().firstOrNull()
        if (nr != null) {
            val rsrp = validRsrp(nr.ssRsrp)
            if (rsrp != null) {
                return LiveSignalReading(
                    status = ReadingStatus.OK,
                    rsrpDbm = rsrp,
                    rsrqDb = validRsrq(nr.ssRsrq),
                    snrDb = validSnr(nr.ssSinr),
                    signalLevel = nr.level.coerceIn(0, 4),
                    networkGeneration = NetworkGeneration.NR_5G,
                    networkLabel = if (fallbackGeneration == NetworkGeneration.NR_5G) fallbackLabel else "5G NR",
                    carrierName = carrierName,
                    simSlotIndex = simSlotIndex,
                    isRoaming = isRoaming,
                )
            }
        }

        val lte = list.filterIsInstance<CellSignalStrengthLte>().firstOrNull()
        if (lte != null) {
            val rsrp = validRsrp(lte.rsrp)
            if (rsrp != null) {
                return LiveSignalReading(
                    status = ReadingStatus.OK,
                    rsrpDbm = rsrp,
                    rsrqDb = validRsrq(lte.rsrq),
                    snrDb = validSnr(lte.rssnr),
                    signalLevel = lte.level.coerceIn(0, 4),
                    networkGeneration = NetworkGeneration.LTE_4G,
                    networkLabel = if (fallbackGeneration == NetworkGeneration.LTE_4G) fallbackLabel else "4G LTE",
                    carrierName = carrierName,
                    simSlotIndex = simSlotIndex,
                    isRoaming = isRoaming,
                )
            }
        }

        val wcdma = list.filterIsInstance<CellSignalStrengthWcdma>().firstOrNull()
        if (wcdma != null) {
            val dbm = validDbm(wcdma.dbm)
            if (dbm != null) {
                return LiveSignalReading(
                    status = ReadingStatus.OK,
                    rsrpDbm = dbm,
                    rsrqDb = null,
                    snrDb = null,
                    signalLevel = wcdma.level.coerceIn(0, 4),
                    networkGeneration = NetworkGeneration.UMTS_3G,
                    networkLabel = if (fallbackGeneration == NetworkGeneration.UMTS_3G) fallbackLabel else "3G",
                    carrierName = carrierName,
                    simSlotIndex = simSlotIndex,
                    isRoaming = isRoaming,
                )
            }
        }

        val gsm = list.filterIsInstance<CellSignalStrengthGsm>().firstOrNull()
        if (gsm != null) {
            val dbm = validDbm(gsm.dbm)
            if (dbm != null) {
                return LiveSignalReading(
                    status = ReadingStatus.OK,
                    rsrpDbm = dbm,
                    rsrqDb = null,
                    snrDb = null,
                    signalLevel = gsm.level.coerceIn(0, 4),
                    networkGeneration = NetworkGeneration.GSM_2G,
                    networkLabel = if (fallbackGeneration == NetworkGeneration.GSM_2G) fallbackLabel else "2G",
                    carrierName = carrierName,
                    simSlotIndex = simSlotIndex,
                    isRoaming = isRoaming,
                )
            }
        }

        return null
    }

    @Suppress("DEPRECATION")
    private fun mapNetworkType(type: Int): Pair<NetworkGeneration, String> {
        return when (type) {
            TelephonyManager.NETWORK_TYPE_NR -> NetworkGeneration.NR_5G to "5G NR"
            TelephonyManager.NETWORK_TYPE_LTE -> NetworkGeneration.LTE_4G to "4G LTE"
            TelephonyManager.NETWORK_TYPE_HSPAP -> NetworkGeneration.UMTS_3G to "3G H+"
            TelephonyManager.NETWORK_TYPE_HSPA,
            TelephonyManager.NETWORK_TYPE_HSDPA,
            TelephonyManager.NETWORK_TYPE_HSUPA,
            TelephonyManager.NETWORK_TYPE_UMTS,
            TelephonyManager.NETWORK_TYPE_EVDO_0,
            TelephonyManager.NETWORK_TYPE_EVDO_A,
            TelephonyManager.NETWORK_TYPE_EVDO_B,
            TelephonyManager.NETWORK_TYPE_EHRPD,
            TelephonyManager.NETWORK_TYPE_TD_SCDMA -> NetworkGeneration.UMTS_3G to "3G"
            TelephonyManager.NETWORK_TYPE_EDGE -> NetworkGeneration.GSM_2G to "2G EDGE"
            TelephonyManager.NETWORK_TYPE_GPRS -> NetworkGeneration.GSM_2G to "2G GPRS"
            TelephonyManager.NETWORK_TYPE_GSM,
            TelephonyManager.NETWORK_TYPE_CDMA,
            TelephonyManager.NETWORK_TYPE_1xRTT,
            TelephonyManager.NETWORK_TYPE_IDEN -> NetworkGeneration.GSM_2G to "2G"
            else -> NetworkGeneration.UNKNOWN to "غير معروف"
        }
    }

    private fun validRsrp(value: Int): Int? {
        if (value == CellInfo.UNAVAILABLE || value == Int.MAX_VALUE || value == Int.MIN_VALUE) return null
        return value.takeIf { it in -160..-30 }
    }

    private fun validRsrq(value: Int): Int? {
        if (value == CellInfo.UNAVAILABLE || value == Int.MAX_VALUE || value == Int.MIN_VALUE) return null
        return value.takeIf { it in -40..10 }
    }

    private fun validSnr(value: Int): Int? {
        if (value == CellInfo.UNAVAILABLE || value == Int.MAX_VALUE || value == Int.MIN_VALUE) return null
        return value.takeIf { it in -30..45 }
    }

    private fun validDbm(value: Int): Int? {
        if (value == CellInfo.UNAVAILABLE || value == Int.MAX_VALUE || value == Int.MIN_VALUE) return null
        return value.takeIf { it in -145..-35 }
    }

    fun release() {
        cellExecutor.shutdownNow()
    }
}
