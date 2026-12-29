package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.RoomMeasurementEntity
import com.example.signal.LiveSignalReading
import com.example.signal.NetworkGeneration
import com.example.ui.MainUiState
import com.example.ui.RoomMeasureState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PermissionHintCard
import com.example.ui.components.QualityBadge
import com.example.ui.components.SignalBarsIndicator
import com.example.ui.components.signalColorFor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private val QUICK_ROOM_NAMES = listOf(
    "الصالة",
    "غرفة النوم",
    "المكتب",
    "المطبخ",
    "الشرفة",
    "السطح",
)

@Composable
fun PlacesScreen(
    uiState: MainUiState,
    onStartMeasure: (String, Long?) -> Unit,
    onUpdateRoomName: (String) -> Unit,
    onSaveMeasure: () -> Unit,
    onCancelMeasure: () -> Unit,
    onDeleteRoom: (Long) -> Unit,
    onRequestLocationPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showMeasureDialog by remember { mutableStateOf(false) }

    val startMeasurementAndOpen: (String, Long?) -> Unit = { name, id ->
        if (!uiState.hasLocationPermission) {
            onRequestLocationPermission()
        } else {
            onStartMeasure(name, id)
            showMeasureDialog = true
        }
    }

    if (showMeasureDialog && (uiState.roomMeasure.isMeasuring || uiState.roomMeasure.progress > 0f)) {
        MeasureRoomDialog(
            state = uiState.roomMeasure,
            onNameChange = onUpdateRoomName,
            onRetry = { onStartMeasure(uiState.roomMeasure.roomName, uiState.roomMeasure.editingRoomId) },
            onSave = {
                onSaveMeasure()
                if (uiState.roomMeasure.errorMessage == null && uiState.roomMeasure.roomName.isNotBlank()) {
                    showMeasureDialog = false
                }
            },
            onDismiss = {
                showMeasureDialog = false
                onCancelMeasure()
            },
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = stringResource(R.string.places_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = stringResource(R.string.places_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (!uiState.hasLocationPermission) {
            item {
                PermissionHintCard(
                    title = stringResource(R.string.perm_location_title),
                    description = stringResource(R.string.perm_location_desc),
                    buttonLabel = stringResource(R.string.perm_grant_btn),
                    onGrantClick = onRequestLocationPermission,
                    testTag = "places_grant_location_btn",
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp),
                )
            }
        }

        item {
            Button(
                onClick = { startMeasurementAndOpen("", null) },
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .height(54.dp)
                    .testTag("measure_new_room_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.size(8.dp))
                Text(
                    text = stringResource(R.string.places_measure_btn),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        if (uiState.rooms.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.LocationOn,
                    title = stringResource(R.string.places_empty_title),
                    description = stringResource(R.string.places_empty_desc),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp),
                )
            }
        } else {
            itemsIndexed(
                items = uiState.rooms,
                key = { _, room -> room.id },
            ) { index, room ->
                RoomRankCard(
                    rank = index + 1,
                    room = room,
                    isStrongest = index == 0,
                    onRemeasure = { startMeasurementAndOpen(room.name, room.id) },
                    onDelete = { onDeleteRoom(room.id) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp),
                )
            }
        }

        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun RoomRankCard(
    rank: Int,
    room: RoomMeasurementEntity,
    isStrongest: Boolean,
    onRemeasure: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val generation = remember(room.networkLabel) {
        when {
            room.networkLabel.contains("5G") -> NetworkGeneration.NR_5G
            room.networkLabel.contains("4G") || room.networkLabel.contains("LTE") -> NetworkGeneration.LTE_4G
            room.networkLabel.contains("3G") -> NetworkGeneration.UMTS_3G
            room.networkLabel.contains("2G") -> NetworkGeneration.GSM_2G
            else -> NetworkGeneration.UNKNOWN
        }
    }
    val quality = LiveSignalReading.classifyRsrp(room.avgRsrpDbm, generation)
    val accent = signalColorFor(quality)
    val timeText = remember(room.timestampMillis) {
        SimpleDateFormat("MM/dd • HH:mm", Locale.US).format(Date(room.timestampMillis))
    }

    Surface(
        modifier = modifier.testTag("room_card_$rank"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isStrongest) 1.5.dp else 1.dp,
            color = if (isStrongest) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                if (isStrongest) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.secondaryContainer,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "$rank",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isStrongest) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = room.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (isStrongest) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Star,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(12.dp),
                                        )
                                        Text(
                                            text = stringResource(R.string.places_best_badge),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = "${room.networkLabel} • $timeText • ${room.sampleCount} عينات",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                SignalBarsIndicator(
                    level = room.signalLevel,
                    activeColor = accent,
                    barWidth = 5.dp,
                    maxBarHeight = 22.dp,
                    spacing = 3.dp,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "${room.avgRsrpDbm} dBm",
                        style = MaterialTheme.typography.titleLarge,
                        color = accent,
                    )
                    QualityBadge(quality = quality)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onRemeasure,
                        modifier = Modifier.testTag("remeasure_room_$rank"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.places_remeasure),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_room_$rank"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.places_delete),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MeasureRoomDialog(
    state: RoomMeasureState,
    onNameChange: (String) -> Unit,
    onRetry: () -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    val avgRsrp = remember(state.collectedSamples) {
        val values = state.collectedSamples.mapNotNull { it.rsrpDbm }
        if (values.isNotEmpty()) values.average().roundToInt() else null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = if (state.isMeasuring) "جاري قياس الإشارة..." else "حفظ قياس الغرفة",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (state.isMeasuring) {
                    Text(
                        text = "ابقَ ثابتاً في مكانك لجمع عدة قراءات حقيقية (${state.collectedSamples.size} تم التقاطها).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LinearProgressIndicator(
                        progress = { state.progress },
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50)),
                    )
                }

                if (avgRsrp != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = "المتوسط الحقيقي (${state.collectedSamples.size} قراءات)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(
                                text = "$avgRsrp dBm",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = state.roomName,
                    onValueChange = onNameChange,
                    label = { Text(stringResource(R.string.places_room_name_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("room_name_input"),
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(QUICK_ROOM_NAMES) { preset ->
                        SuggestionChip(
                            onClick = { onNameChange(preset) },
                            label = { Text(preset, style = MaterialTheme.typography.labelMedium) },
                            modifier = Modifier.height(48.dp),
                        )
                    }
                }

                if (state.errorMessage != null) {
                    Text(
                        text = state.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            if (!state.isMeasuring && state.collectedSamples.isEmpty()) {
                Button(
                    onClick = onRetry,
                    modifier = Modifier.testTag("retry_measure_button"),
                ) {
                    Text("إعادة القياس")
                }
            } else {
                Button(
                    onClick = onSave,
                    enabled = !state.isMeasuring && state.collectedSamples.isNotEmpty() && state.roomName.isNotBlank(),
                    modifier = Modifier.testTag("save_room_button"),
                ) {
                    Text(stringResource(R.string.places_save))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.places_cancel))
            }
        },
    )
}
