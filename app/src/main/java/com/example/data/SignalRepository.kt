package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.shabakatiDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "shabakati_prefs",
)

class SignalRepository(
    private val dao: SignalDao,
    private val context: Context,
) {
    private object Keys {
        val REMINDER_TRIGGER_AT = longPreferencesKey("reminder_trigger_at_millis")
        val SELECTED_SUB_ID = intPreferencesKey("selected_subscription_id")
    }

    val roomsSortedByStrength: Flow<List<RoomMeasurementEntity>> =
        dao.observeRoomsSortedByStrength()

    val allSamples: Flow<List<SignalSampleEntity>> = dao.observeAllSamples()

    val reminderTriggerAtMillis: Flow<Long?> = context.shabakatiDataStore.data.map { prefs ->
        prefs[Keys.REMINDER_TRIGGER_AT]?.takeIf { it > 0L }
    }

    val selectedSubscriptionId: Flow<Int?> = context.shabakatiDataStore.data.map { prefs ->
        prefs[Keys.SELECTED_SUB_ID]?.takeIf { it >= 0 }
    }

    suspend fun saveRoom(room: RoomMeasurementEntity) = dao.insertRoom(room)

    suspend fun deleteRoom(id: Long) = dao.deleteRoomById(id)

    suspend fun recordSample(sample: SignalSampleEntity) {
        dao.insertSample(sample)
        // Keep last 14 days of local readings to stay lightweight.
        val fourteenDaysAgo = System.currentTimeMillis() - (14L * 24L * 60L * 60L * 1000L)
        dao.pruneSamplesOlderThan(fourteenDaysAgo)
    }

    suspend fun clearSamples() = dao.clearAllSamples()

    suspend fun setReminderTriggerAt(triggerAtMillis: Long?) {
        context.shabakatiDataStore.edit { prefs ->
            if (triggerAtMillis == null || triggerAtMillis <= 0L) {
                prefs.remove(Keys.REMINDER_TRIGGER_AT)
            } else {
                prefs[Keys.REMINDER_TRIGGER_AT] = triggerAtMillis
            }
        }
    }

    suspend fun setSelectedSubscriptionId(subscriptionId: Int?) {
        context.shabakatiDataStore.edit { prefs ->
            if (subscriptionId == null || subscriptionId < 0) {
                prefs.remove(Keys.SELECTED_SUB_ID)
            } else {
                prefs[Keys.SELECTED_SUB_ID] = subscriptionId
            }
        }
    }
}
