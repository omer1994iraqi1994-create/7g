package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SettingsCell
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.signal.LiveSignalReading
import com.example.signal.ReadingStatus
import com.example.signal.SignalTrend
import com.example.signal.SimOption
import com.example.ui.FinderState
import com.example.ui.MainUiState
import com.example.ui.components.MetricPill
import com.example.ui.components.PermissionHintCard
import com.example.ui.components.QualityBadge
import com.example.ui.components.SignalBarsIndicator
import com.example.ui.components.signalColorFor
import com.example.ui.theme.SignalFair
import com.example.ui.theme.SignalWeak

@Composable
fun HomeScreen(
    uiState: MainUiState,
    onSelectSim: (Int) -> Unit,
    onLock4GClick: () -> Unit,
    onToggleFinder: () -> Unit,
    onScheduleReminder: () -> Unit,
    onCancelReminder: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onRequestPhonePermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = stringResource(R.string.home_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Text(
                            text = "بدون إعلانات",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }

        // SIM selector row
        item {
            SimSelectorSection(
                sims = uiState.sims,
                selectedSubId = uiState.selectedSubscriptionId,
                hasPhonePermission = uiState.hasPhoneStatePermission,
                onSelectSim = onSelectSim,
                onRequestPhonePermission = onRequestPhonePermission,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
            )
        }

        // Giant 4G Hero Card
        item {
            HeroSignalCard(
                reading = uiState.liveReading,
                finder = uiState.finder,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
            )
        }

        // Permission hint if location isn't granted yet (only needed for accurate cell metrics)
        if (!uiState.hasLocationPermission) {
            item {
                PermissionHintCard(
                    title = stringResource(R.string.perm_location_title),
                    description = stringResource(R.string.perm_location_desc),
                    buttonLabel = stringResource(R.string.perm_grant_btn),
                    onGrantClick = onRequestLocationPermission,
                    testTag = "home_grant_location_btn",
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp),
                )
            }
        }

        // Primary Actions: Lock 4G Only (opens RadioInfo) + Signal Finder (haptics)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onLock4GClick,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .testTag("lock_4g_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SettingsCell,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.size(10.dp))
                    Text(
                        text = stringResource(R.string.btn_lock_4g),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Text(
                    text = stringResource(R.string.btn_lock_4g_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                )

                Spacer(Modifier.height(2.dp))

                if (uiState.finder.isActive) {
                    FinderActivePanel(
                        reading = uiState.liveReading,
                        finder = uiState.finder,
                        onStop = onToggleFinder,
                    )
                } else {
                    OutlinedButton(
                        onClick = onToggleFinder,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.primary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("find_signal_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Vibration,
                            contentDescription = null,
                            modifier = Modifier.size(21.dp),
                        )
                        Spacer(Modifier.size(10.dp))
                        Text(
                            text = stringResource(R.string.btn_find_signal),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        // «ننتظر مكالمة؟» Card
        item {
            CallReminderCard(
                formattedReminderTime = uiState.formattedReminderTime,
                onSchedule = onScheduleReminder,
                onCancel = onCancelReminder,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
            )
        }

        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun SimSelectorSection(
    sims: List<SimOption>,
    selectedSubId: Int?,
    hasPhonePermission: Boolean,
    onSelectSim: (Int) -> Unit,
    onRequestPhonePermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (sims.isNotEmpty()) {
        LazyRow(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(sims, key = { it.subscriptionId }) { sim ->
                val isSelected = selectedSubId == sim.subscriptionId ||
                    (selectedSubId == null && sim == sims.first())
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectSim(sim.subscriptionId) },
                    label = {
                        Text(
                            text = sim.displayLabel,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.SimCard,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                        containerColor = MaterialTheme.colorScheme.surface,
                        labelColor = MaterialTheme.colorScheme.onSurface,
                        iconColor = MaterialTheme.colorScheme.primary,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                        selectedBorderColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("sim_chip_${sim.slotIndex}"),
                )
            }
        }
    } else if (!hasPhonePermission) {
        Surface(
            modifier = modifier,
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SimCard,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "اسمح بقراءة الشرائح للتبديل بينها",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(
                    onClick = onRequestPhonePermission,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("sim_permission_button"),
                ) {
                    Text(
                        text = stringResource(R.string.perm_grant_btn),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroSignalCard(
    reading: LiveSignalReading,
    finder: FinderState,
    modifier: Modifier = Modifier,
) {
    val accent = signalColorFor(reading.quality)
    val primaryColor = MaterialTheme.colorScheme.primary
    val subtleRing = MaterialTheme.colorScheme.primaryContainer

    val pulseTransition = rememberInfiniteTransition(label = "signal_pulse")
    val pulseRadius by pulseTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (finder.isActive) 850 else 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulse_radius",
    )

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (finder.isActive) 2.dp else 1.dp,
            color = if (finder.isActive) primaryColor else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Subtle radio-wave arc decoration behind hero badge
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp),
            ) {
                val center = Offset(size.width * 0.5f, size.height * 0.48f)
                val baseR = size.minDimension * 0.36f
                if (reading.hasRealSignalStrength || finder.isActive) {
                    drawCircle(
                        color = accent.copy(alpha = (1f - pulseRadius) * 0.22f),
                        radius = baseR * 1.45f * pulseRadius,
                        center = center,
                    )
                }
                drawCircle(
                    color = subtleRing.copy(alpha = 0.45f),
                    radius = baseR * 1.15f,
                    center = center,
                    style = Stroke(width = 2.dp.toPx()),
                )
                drawCircle(
                    color = subtleRing.copy(alpha = 0.25f),
                    radius = baseR * 1.55f,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx()),
                )
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.05f),
                            Color.Transparent,
                        ),
                    ),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    QualityBadge(quality = reading.quality)
                    SignalBarsIndicator(
                        level = if (reading.status == ReadingStatus.OK) reading.signalLevel else 0,
                        activeColor = accent,
                    )
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = if (reading.status == ReadingStatus.OK) {
                        reading.networkGeneration.badge
                    } else {
                        "—"
                    },
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 76.sp, lineHeight = 78.sp),
                    color = if (reading.status == ReadingStatus.OK) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                )

                Text(
                    text = when (reading.status) {
                        ReadingStatus.OK -> {
                            buildString {
                                append(reading.networkLabel)
                                if (reading.carrierName.isNotBlank()) {
                                    append("  •  ")
                                    append(reading.carrierName)
                                }
                            }
                        }
                        ReadingStatus.AIRPLANE_MODE -> "وضع الطيران مفعّل"
                        ReadingStatus.NO_TELEPHONY -> "لا يوجد مودم خلوي على الجهاز"
                        ReadingStatus.NEEDS_PERMISSION -> "امنح إذن الموقع لعرض القراءة الحقيقية"
                        ReadingStatus.NO_SIGNAL_DATA -> stringResource(R.string.no_real_reading)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MetricPill(
                        label = "RSRP",
                        value = reading.rsrpDbm?.let { "$it dBm" } ?: "—",
                        modifier = Modifier.weight(1f),
                    )
                    MetricPill(
                        label = "RSRQ",
                        value = reading.rsrqDb?.let { "$it dB" } ?: "—",
                        modifier = Modifier.weight(1f),
                    )
                    MetricPill(
                        label = "SNR",
                        value = reading.snrDb?.let { "$it dB" } ?: "—",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun FinderActivePanel(
    reading: LiveSignalReading,
    finder: FinderState,
    onStop: () -> Unit,
) {
    val trendIcon = when (finder.trend) {
        SignalTrend.STRONGER -> Icons.Rounded.ArrowUpward
        SignalTrend.WEAKER -> Icons.Rounded.ArrowDownward
        SignalTrend.STEADY -> Icons.Rounded.Remove
    }
    val trendColor = when (finder.trend) {
        SignalTrend.STRONGER -> MaterialTheme.colorScheme.primary
        SignalTrend.WEAKER -> SignalWeak
        SignalTrend.STEADY -> SignalFair
    }

    AnimatedVisibility(
        visible = true,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Radar,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = "البحث نشط الآن",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surface,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = trendIcon,
                                contentDescription = null,
                                tint = trendColor,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = finder.trend.arabicLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = trendColor,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                Text(
                    text = if (finder.hasVibrator) {
                        stringResource(R.string.finder_active_hint)
                    } else {
                        stringResource(R.string.finder_no_vibrator)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MetricPill(
                        label = "الحالية",
                        value = reading.rsrpDbm?.let { "$it dBm" } ?: "—",
                        modifier = Modifier.weight(1f),
                    )
                    MetricPill(
                        label = stringResource(R.string.finder_peak_label),
                        value = finder.peakRsrpDbm?.let { "$it dBm" } ?: "—",
                        modifier = Modifier.weight(1f),
                    )
                }

                Button(
                    onClick = onStop,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("stop_finder_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Stop,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(
                        text = stringResource(R.string.btn_stop_finder),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun CallReminderCard(
    formattedReminderTime: String?,
    onSchedule: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isScheduled = formattedReminderTime != null
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isScheduled) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            if (isScheduled) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.secondaryContainer,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isScheduled) {
                            Icons.Rounded.NotificationsActive
                        } else {
                            Icons.Rounded.PhoneInTalk
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.call_reminder_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (isScheduled) {
                            stringResource(R.string.call_reminder_scheduled, formattedReminderTime)
                        } else {
                            "ارجع بسهولة إلى LTE/WCDMA بعد ساعة"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isScheduled) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (!isScheduled) {
                Text(
                    text = stringResource(R.string.call_reminder_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = onSchedule,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("schedule_reminder_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(
                        text = stringResource(R.string.call_reminder_btn),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            } else {
                OutlinedButton(
                    onClick = onCancel,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("cancel_reminder_button"),
                ) {
                    Text(
                        text = stringResource(R.string.call_reminder_cancel),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}
