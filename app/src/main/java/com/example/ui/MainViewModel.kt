package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.RoomMeasurementEntity
import com.example.data.SignalRepository
import com.example.data.SignalSampleEntity
import com.example.reminder.CallReminderScheduler
import com.example.reminder.SignalHaptics
import com.example.signal.CellularSignalMonitor
import com.example.signal.DiagnosisResult
import com.example.signal.LiveSignalReading
import com.example.signal.NetworkGeneration
import com.example.signal.ReadingStatus
import com.example.signal.SignalDiagnosisEngine
import com.example.signal.SignalTrend
import com.example.signal.SimOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

enum class AppTab(val route: String) {
    HOME("home"),
    PLACES("places"),
    CAUSE("cause"),
    GUIDE("guide"),
}

enum class HistoryRange(val arabicLabel: String, val durationMillis: Long?) {
    HOUR_1("ساعة", 60L * 60L * 1000L),
    HOURS_24("24 ساعة", 24L * 60L * 60L * 1000L),
    ALL("الكل", null),
}

data class FinderState(
    val isActive: Boolean = false,
    val peakRsrpDbm: Int? = null,
    val previousRsrpDbm: Int? = null,
    val trend: SignalTrend = SignalTrend.STEADY,
    val hasVibrator: Boolean = true,
)

data class RoomMeasureState(
    val isMeasuring: Boolean = false,
    val roomName: String = "",
    val editingRoomId: Long? = null,
    val progress: Float = 0f,
    val collectedSamples: List<LiveSignalReading> = emptyList(),
    val errorMessage: String? = null,
)

data class MainUiState(
    val currentTab: AppTab = AppTab.HOME,
    val sims: List<SimOption> = emptyList(),
    val selectedSubscriptionId: Int? = null,
    val liveReading: LiveSignalReading = LiveSignalReading(status = ReadingStatus.NO_SIGNAL_DATA),
    val hasLocationPermission: Boolean = false,
    val hasPhoneStatePermission: Boolean = false,
    val finder: FinderState = FinderState(),
    val roomMeasure: RoomMeasureState = RoomMeasureState(),
    val rooms: List<RoomMeasurementEntity> = emptyList(),
    val allSamples: List<SignalSampleEntity> = emptyList(),
    val selectedHistoryRange: HistoryRange = HistoryRange.HOURS_24,
    val reminderTriggerAtMillis: Long? = null,
    val showRadioInfoFallbackDialog: Boolean = false,
) {
    val filteredSamples: List<SignalSampleEntity>
        get() {
            val cutoff = selectedHistoryRange.durationMillis?.let { System.currentTimeMillis() - it }
                ?: return allSamples
            return allSamples.filter { it.timestampMillis >= cutoff }
        }

    val diagnosis: DiagnosisResult
        get() = SignalDiagnosisEngine.diagnose(
            reading = liveReading,
            recentSamples = allSamples,
            hasLocationPermission = hasLocationPermission,
            hasPhoneStatePermission = hasPhoneStatePermission,
        )

    val formattedReminderTime: String?
        get() = reminderTriggerAtMillis?.takeIf { it > System.currentTimeMillis() }?.let { millis ->
            SimpleDateFormat("HH:mm", Locale.US).format(Date(millis))
        }
}

class MainViewModel(
    application: Application,
    private val repository: SignalRepository,
    private val monitor: CellularSignalMonitor,
    private val haptics: SignalHaptics,
) : AndroidViewModel(application) {

    private val _currentTab = MutableStateFlow(AppTab.HOME)
    private val _sims = MutableStateFlow<List<SimOption>>(emptyList())
    private val _liveReading = MutableStateFlow(LiveSignalReading(status = ReadingStatus.NO_SIGNAL_DATA))
    private val _hasLocationPerm = MutableStateFlow(monitor.hasLocationPermission())
    private val _hasPhonePerm = MutableStateFlow(monitor.hasPhoneStatePermission())
    private val _finder = MutableStateFlow(FinderState(hasVibrator = haptics.hasVibrator))
    private val _roomMeasure = MutableStateFlow(RoomMeasureState())
    private val _historyRange = MutableStateFlow(HistoryRange.HOURS_24)
    private val _showRadioInfoFallback = MutableStateFlow(false)

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    private var pollingJob: Job? = null
    private var finderHapticsJob: Job? = null
    private var roomMeasureJob: Job? = null
    private var lastAutoSampleTime = 0L

    private val baseState = combine(
        _currentTab,
        _sims,
        repository.selectedSubscriptionId,
        _liveReading,
        _hasLocationPerm,
    ) { tab, sims, selectedSub, reading, hasLoc ->
        BaseSlice(tab, sims, selectedSub, reading, hasLoc)
    }

    private val secondaryState = combine(
        _hasPhonePerm,
        _finder,
        _roomMeasure,
        repository.roomsSortedByStrength,
        repository.allSamples,
    ) { hasPhone, finder, measure, rooms, samples ->
        SecondarySlice(hasPhone, finder, measure, rooms, samples)
    }

    val uiState: StateFlow<MainUiState> = combine(
        baseState,
        secondaryState,
        _historyRange,
        repository.reminderTriggerAtMillis,
        _showRadioInfoFallback,
    ) { base, sec, range, reminderAt, fallbackDialog ->
        val validReminder = reminderAt?.takeIf { it > System.currentTimeMillis() }
        MainUiState(
            currentTab = base.tab,
            sims = base.sims,
            selectedSubscriptionId = base.selectedSub,
            liveReading = base.reading,
            hasLocationPermission = base.hasLoc,
            hasPhoneStatePermission = sec.hasPhone,
            finder = sec.finder,
            roomMeasure = sec.measure,
            rooms = sec.rooms,
            allSamples = sec.samples,
            selectedHistoryRange = range,
            reminderTriggerAtMillis = validReminder,
            showRadioInfoFallbackDialog = fallbackDialog,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState(
            hasLocationPermission = monitor.hasLocationPermission(),
            hasPhoneStatePermission = monitor.hasPhoneStatePermission(),
            finder = FinderState(hasVibrator = haptics.hasVibrator),
        ),
    )

    init {
        refreshPermissionsAndSims()
    }

    fun selectTab(tab: AppTab) {
        _currentTab.value = tab
        if (tab != AppTab.HOME && _finder.value.isActive) {
            stopFinder()
        }
    }

    fun refreshPermissionsAndSims() {
        val hasLoc = monitor.hasLocationPermission()
        val hasPhone = monitor.hasPhoneStatePermission()
        _hasLocationPerm.value = hasLoc
        _hasPhonePerm.value = hasPhone
        _sims.value = monitor.getActiveSims()

        viewModelScope.launch {
            val selected = uiState.value.selectedSubscriptionId
            val fresh = withContext(Dispatchers.IO) {
                monitor.requestFreshSignal(selected)
            }
            applyReading(fresh, allowAutoRecord = true)
        }
    }

    fun startForegroundMonitoring() {
        if (pollingJob?.isActive == true) return
        pollingJob = viewModelScope.launch {
            while (isActive) {
                val intervalMs = if (_finder.value.isActive) 850L else 4000L
                val selectedSub = uiState.value.selectedSubscriptionId
                val fresh = withContext(Dispatchers.IO) {
                    monitor.requestFreshSignal(selectedSub)
                }
                applyReading(fresh, allowAutoRecord = true)
                delay(intervalMs)
            }
        }
    }

    fun stopForegroundMonitoring() {
        pollingJob?.cancel()
        pollingJob = null
        stopFinder()
    }

    fun selectSim(subscriptionId: Int) {
        viewModelScope.launch {
            repository.setSelectedSubscriptionId(subscriptionId)
            val fresh = withContext(Dispatchers.IO) {
                monitor.requestFreshSignal(subscriptionId)
            }
            applyReading(fresh, allowAutoRecord = false)
        }
    }

    fun selectHistoryRange(range: HistoryRange) {
        _historyRange.value = range
    }

    fun toggleFinder() {
        if (_finder.value.isActive) {
            stopFinder()
        } else {
            startFinder()
        }
    }

    private fun startFinder() {
        val initialRsrp = _liveReading.value.rsrpDbm
        _finder.value = FinderState(
            isActive = true,
            peakRsrpDbm = initialRsrp,
            previousRsrpDbm = initialRsrp,
            trend = SignalTrend.STEADY,
            hasVibrator = haptics.hasVibrator,
        )
        // Restart polling at higher cadence immediately
        pollingJob?.cancel()
        pollingJob = null
        startForegroundMonitoring()

        finderHapticsJob?.cancel()
        finderHapticsJob = viewModelScope.launch {
            while (isActive && _finder.value.isActive) {
                val rsrp = _liveReading.value.rsrpDbm
                if (rsrp != null && _liveReading.value.status == ReadingStatus.OK) {
                    haptics.pulseForRsrp(rsrp)
                    delay(haptics.intervalForRsrp(rsrp))
                } else {
                    delay(500L)
                }
            }
        }
    }

    fun stopFinder() {
        finderHapticsJob?.cancel()
        finderHapticsJob = null
        haptics.cancel()
        _finder.update { it.copy(isActive = false) }
        // Slow polling back down if still active
        if (pollingJob?.isActive == true) {
            pollingJob?.cancel()
            pollingJob = null
            startForegroundMonitoring()
        }
    }

    fun recordCurrentSampleNow() {
        viewModelScope.launch {
            val fresh = withContext(Dispatchers.IO) {
                monitor.requestFreshSignal(uiState.value.selectedSubscriptionId)
            }
            applyReading(fresh, allowAutoRecord = false)
            val rsrp = fresh.rsrpDbm
            if (fresh.status == ReadingStatus.OK && rsrp != null) {
                repository.recordSample(
                    SignalSampleEntity(
                        rsrpDbm = rsrp,
                        rsrqDb = fresh.rsrqDb,
                        snrDb = fresh.snrDb,
                        signalLevel = fresh.signalLevel,
                        networkLabel = fresh.networkLabel,
                        simSlotIndex = fresh.simSlotIndex,
                        carrierName = fresh.carrierName,
                        isRoaming = fresh.isRoaming,
                        timestampMillis = System.currentTimeMillis(),
                    ),
                )
                lastAutoSampleTime = System.currentTimeMillis()
                _toastMessage.tryEmit("تم تسجيل قراءة حقيقية ($rsrp dBm)")
            } else {
                _toastMessage.tryEmit("لا تتوفر قراءة حقيقية لتسجيلها الآن")
            }
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearSamples()
            _toastMessage.tryEmit("تم مسح سجل القياسات")
        }
    }

    fun startRoomMeasurement(initialName: String = "", editingRoomId: Long? = null) {
        roomMeasureJob?.cancel()
        _roomMeasure.value = RoomMeasureState(
            isMeasuring = true,
            roomName = initialName,
            editingRoomId = editingRoomId,
            progress = 0f,
            collectedSamples = emptyList(),
            errorMessage = null,
        )

        roomMeasureJob = viewModelScope.launch {
            val totalSteps = 6
            val gathered = mutableListOf<LiveSignalReading>()
            for (step in 1..totalSteps) {
                val sample = withContext(Dispatchers.IO) {
                    monitor.requestFreshSignal(uiState.value.selectedSubscriptionId)
                }
                if (sample.status == ReadingStatus.OK && sample.rsrpDbm != null) {
                    gathered.add(sample)
                }
                _roomMeasure.update {
                    it.copy(
                        progress = step.toFloat() / totalSteps.toFloat(),
                        collectedSamples = gathered.toList(),
                    )
                }
                if (step < totalSteps) delay(750L)
            }
            _roomMeasure.update {
                it.copy(
                    isMeasuring = false,
                    progress = 1f,
                    errorMessage = if (gathered.isEmpty()) {
                        "لم يتم التقاط قراءة خلوية حقيقية. تأكد من منح إذن الموقع ووجود إشارة ثم أعد المحاولة."
                    } else {
                        null
                    },
                )
            }
        }
    }

    fun updateRoomName(name: String) {
        _roomMeasure.update { it.copy(roomName = name) }
    }

    fun cancelRoomMeasurement() {
        roomMeasureJob?.cancel()
        roomMeasureJob = null
        _roomMeasure.value = RoomMeasureState()
    }

    fun saveMeasuredRoom() {
        val state = _roomMeasure.value
        val validSamples = state.collectedSamples.filter { it.rsrpDbm != null }
        if (validSamples.isEmpty()) {
            _roomMeasure.update { it.copy(errorMessage = "لا يمكن الحفظ بدون قراءة حقيقية") }
            return
        }
        val cleanName = state.roomName.trim()
        if (cleanName.isEmpty()) {
            _roomMeasure.update { it.copy(errorMessage = "اكتب اسم الغرفة أولاً") }
            return
        }

        val avgRsrp = validSamples.mapNotNull { it.rsrpDbm }.average().roundToInt()
        val rsrqValues = validSamples.mapNotNull { it.rsrqDb }
        val avgRsrq = if (rsrqValues.isNotEmpty()) rsrqValues.average().roundToInt() else null
        val snrValues = validSamples.mapNotNull { it.snrDb }
        val avgSnr = if (snrValues.isNotEmpty()) snrValues.average().roundToInt() else null
        val avgLevel = validSamples.map { it.signalLevel }.average().roundToInt().coerceIn(0, 4)
        val latest = validSamples.last()

        viewModelScope.launch {
            repository.saveRoom(
                RoomMeasurementEntity(
                    id = state.editingRoomId ?: 0L,
                    name = cleanName,
                    avgRsrpDbm = avgRsrp,
                    avgRsrqDb = avgRsrq,
                    avgSnrDb = avgSnr,
                    signalLevel = avgLevel,
                    networkLabel = latest.networkLabel,
                    simSlotIndex = latest.simSlotIndex,
                    carrierName = latest.carrierName,
                    sampleCount = validSamples.size,
                    timestampMillis = System.currentTimeMillis(),
                ),
            )
            _roomMeasure.value = RoomMeasureState()
            _toastMessage.tryEmit("تم حفظ «$cleanName» ($avgRsrp dBm)")
        }
    }

    fun deleteRoom(id: Long) {
        viewModelScope.launch {
            repository.deleteRoom(id)
            _toastMessage.tryEmit("تم حذف الغرفة")
        }
    }

    fun scheduleOneHourReminder() {
        val triggerAt = CallReminderScheduler.scheduleOneHourReminder(getApplication())
        viewModelScope.launch {
            repository.setReminderTriggerAt(triggerAt)
            val timeStr = SimpleDateFormat("HH:mm", Locale.US).format(Date(triggerAt))
            _toastMessage.tryEmit("تم ضبط التذكير عند $timeStr")
        }
    }

    fun cancelOneHourReminder() {
        CallReminderScheduler.cancelReminder(getApplication())
        viewModelScope.launch {
            repository.setReminderTriggerAt(null)
            _toastMessage.tryEmit("تم إلغاء التذكير")
        }
    }

    fun setShowRadioInfoFallbackDialog(show: Boolean) {
        _showRadioInfoFallback.value = show
    }

    fun notifyMessage(message: String) {
        _toastMessage.tryEmit(message)
    }

    private suspend fun applyReading(reading: LiveSignalReading, allowAutoRecord: Boolean) {
        val previous = _liveReading.value.rsrpDbm
        _liveReading.value = reading

        if (_finder.value.isActive && reading.status == ReadingStatus.OK && reading.rsrpDbm != null) {
            val newRsrp = reading.rsrpDbm
            _finder.update { current ->
                val prev = current.previousRsrpDbm ?: newRsrp
                val trend = when {
                    newRsrp >= prev + 2 -> SignalTrend.STRONGER
                    newRsrp <= prev - 2 -> SignalTrend.WEAKER
                    else -> SignalTrend.STEADY
                }
                val newPeak = if (current.peakRsrpDbm == null || newRsrp > current.peakRsrpDbm) {
                    newRsrp
                } else {
                    current.peakRsrpDbm
                }
                current.copy(
                    peakRsrpDbm = newPeak,
                    previousRsrpDbm = newRsrp,
                    trend = trend,
                )
            }
        }

        // Auto-save real history samples while app is open (every 25s or on significant delta >= 4 dB)
        if (allowAutoRecord && reading.status == ReadingStatus.OK && reading.rsrpDbm != null) {
            val now = System.currentTimeMillis()
            val delta = if (previous != null) kotlin.math.abs(reading.rsrpDbm - previous) else 99
            if (now - lastAutoSampleTime >= 25_000L || (delta >= 4 && now - lastAutoSampleTime >= 8_000L)) {
                lastAutoSampleTime = now
                repository.recordSample(
                    SignalSampleEntity(
                        rsrpDbm = reading.rsrpDbm,
                        rsrqDb = reading.rsrqDb,
                        snrDb = reading.snrDb,
                        signalLevel = reading.signalLevel,
                        networkLabel = reading.networkLabel,
                        simSlotIndex = reading.simSlotIndex,
                        carrierName = reading.carrierName,
                        isRoaming = reading.isRoaming,
                        timestampMillis = now,
                    ),
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopForegroundMonitoring()
        monitor.release()
    }

    private data class BaseSlice(
        val tab: AppTab,
        val sims: List<SimOption>,
        val selectedSub: Int?,
        val reading: LiveSignalReading,
        val hasLoc: Boolean,
    )

    private data class SecondarySlice(
        val hasPhone: Boolean,
        val finder: FinderState,
        val measure: RoomMeasureState,
        val rooms: List<RoomMeasurementEntity>,
        val samples: List<SignalSampleEntity>,
    )

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val app = context.applicationContext as Application
            val db = AppDatabase.getInstance(app)
            val repo = SignalRepository(db.signalDao(), app)
            val monitor = CellularSignalMonitor(app)
            val haptics = SignalHaptics(app)
            return MainViewModel(app, repo, monitor, haptics) as T
        }
    }
}

fun formatGenerationLabel(gen: NetworkGeneration): String = gen.badge
