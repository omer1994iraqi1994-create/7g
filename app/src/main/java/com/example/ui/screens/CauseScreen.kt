package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SignalSampleEntity
import com.example.signal.DiagnosisActionTarget
import com.example.signal.DiagnosisResult
import com.example.signal.DiagnosisSeverity
import com.example.ui.HistoryRange
import com.example.ui.MainUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MetricPill
import com.example.ui.theme.SignalFair
import com.example.ui.theme.SignalFairContainer
import com.example.ui.theme.SignalWeak
import com.example.ui.theme.SignalWeakContainer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun CauseScreen(
    uiState: MainUiState,
    onSelectHistoryRange: (HistoryRange) -> Unit,
    onRecordNow: () -> Unit,
    onClearHistory: () -> Unit,
    onDiagnosisAction: (DiagnosisActionTarget) -> Unit,
    modifier: Modifier = Modifier,
) {
    var confirmClear by remember { mutableStateOf(false) }
    val samples = uiState.filteredSamples

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            shape = MaterialTheme.shapes.large,
            title = { Text("مسح سجل القياسات؟") },
            text = { Text("سيتم حذف جميع القراءات الزمنية المحفوظة محلياً على جهازك. الغرف المحفوظة لن تتأثر.") },
            confirmButton = {
                Button(
                    onClick = {
                        onClearHistory()
                        confirmClear = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text("مسح")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text(stringResource(R.string.places_cancel))
                }
            },
        )
    }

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
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(R.string.cause_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = stringResource(R.string.cause_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Real Diagnosis Card
        item {
            DiagnosisCard(
                diagnosis = uiState.diagnosis,
                onAction = onDiagnosisAction,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
            )
        }

        // Next Step Action Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lightbulb,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = stringResource(R.string.cause_action_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Text(
                        text = uiState.diagnosis.nextStep,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val actionLabel = uiState.diagnosis.actionLabel
                    if (actionLabel != null && uiState.diagnosis.actionTarget != DiagnosisActionTarget.NONE) {
                        Button(
                            onClick = { onDiagnosisAction(uiState.diagnosis.actionTarget) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("diagnosis_action_button"),
                        ) {
                            Text(text = actionLabel, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Time-series Chart Section Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.cause_chart_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                if (uiState.allSamples.isNotEmpty()) {
                    IconButton(
                        onClick = { confirmClear = true },
                        modifier = Modifier.testTag("clear_history_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = stringResource(R.string.cause_clear_history),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Time filter chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HistoryRange.entries.forEach { range ->
                    val selected = uiState.selectedHistoryRange == range
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectHistoryRange(range) },
                        label = { Text(range.arabicLabel, style = MaterialTheme.typography.labelLarge) },
                        shape = RoundedCornerShape(14.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            containerColor = MaterialTheme.colorScheme.surface,
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("history_range_${range.name.lowercase()}"),
                    )
                }
            }
        }

        // Chart Card or Honest Empty State
        item {
            if (samples.size < 2) {
                EmptyStateCard(
                    icon = Icons.Rounded.ShowChart,
                    title = "لا تكفي القراءات لرسم المنحنى بعد",
                    description = stringResource(R.string.cause_chart_empty),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp),
                    action = {
                        OutlinedButton(
                            onClick = onRecordNow,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("record_sample_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddCircleOutline,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.size(8.dp))
                            Text(
                                text = stringResource(R.string.cause_record_now),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    },
                )
            } else {
                RealSignalChartCard(
                    samples = samples,
                    onRecordNow = onRecordNow,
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
private fun DiagnosisCard(
    diagnosis: DiagnosisResult,
    onAction: (DiagnosisActionTarget) -> Unit,
    modifier: Modifier = Modifier,
) {
    val (bg, fg, icon) = when (diagnosis.severity) {
        DiagnosisSeverity.GOOD -> Triple(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.primary,
            Icons.Rounded.CheckCircle,
        )
        DiagnosisSeverity.CAUTION -> Triple(
            SignalFairContainer,
            SignalFair,
            Icons.Rounded.Warning,
        )
        DiagnosisSeverity.WARNING -> Triple(
            SignalWeakContainer,
            SignalWeak,
            Icons.Rounded.Warning,
        )
        DiagnosisSeverity.INFO -> Triple(
            MaterialTheme.colorScheme.surface,
            MaterialTheme.colorScheme.primary,
            Icons.Rounded.Info,
        )
    }

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.25f)),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(shape = CircleShape, color = fg.copy(alpha = 0.14f)) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(22.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = diagnosis.headline,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (diagnosis.supportingMetric != null) {
                        Text(
                            text = diagnosis.supportingMetric,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = fg,
                        )
                    }
                }
            }
            Text(
                text = diagnosis.reason,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun RealSignalChartCard(
    samples: List<SignalSampleEntity>,
    onRecordNow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val values = remember(samples) { samples.map { it.rsrpDbm } }
    val minVal = remember(values) { values.minOrNull() ?: -120 }
    val maxVal = remember(values) { values.maxOrNull() ?: -60 }
    val avgVal = remember(values) { values.average().roundToInt() }

    val chartMin = (minVal - 5).coerceAtMost(-120)
    val chartMax = (maxVal + 5).coerceAtLeast(-70)
    val span = (chartMax - chartMin).coerceAtLeast(10)

    val startTime = remember(samples) {
        SimpleDateFormat("HH:mm", Locale.US).format(Date(samples.first().timestampMillis))
    }
    val endTime = remember(samples) {
        SimpleDateFormat("HH:mm", Locale.US).format(Date(samples.last().timestampMillis))
    }

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${samples.size} قراءة حقيقية",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                TextButton(
                    onClick = onRecordNow,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("record_sample_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddCircleOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.size(4.dp))
                    Text(stringResource(R.string.cause_record_now))
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val padH = 12.dp.toPx()
                    val padV = 14.dp.toPx()
                    val plotW = size.width - padH * 2
                    val plotH = size.height - padV * 2

                    // Horizontal reference grid lines
                    for (i in 0..3) {
                        val y = padV + plotH * (i / 3f)
                        drawLine(
                            color = gridColor,
                            start = Offset(padH, y),
                            end = Offset(size.width - padH, y),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }

                    val points = samples.mapIndexed { idx, sample ->
                        val xFraction = if (samples.size == 1) 0.5f else idx.toFloat() / (samples.size - 1).toFloat()
                        val yFraction = ((sample.rsrpDbm - chartMin).toFloat() / span.toFloat()).coerceIn(0f, 1f)
                        Offset(
                            x = padH + xFraction * plotW,
                            y = padV + (1f - yFraction) * plotH,
                        )
                    }

                    val linePath = Path().apply {
                        moveTo(points.first().x, points.first().y)
                        for (i in 1 until points.size) {
                            val prev = points[i - 1]
                            val cur = points[i]
                            val cx = (prev.x + cur.x) / 2f
                            cubicTo(cx, prev.y, cx, cur.y, cur.x, cur.y)
                        }
                    }

                    val fillPath = Path().apply {
                        addPath(linePath)
                        lineTo(points.last().x, padV + plotH)
                        lineTo(points.first().x, padV + plotH)
                        close()
                    }

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                lineColor.copy(alpha = 0.24f),
                                Color.Transparent,
                            ),
                            startY = padV,
                            endY = padV + plotH,
                        ),
                    )

                    drawPath(
                        path = linePath,
                        color = lineColor,
                        style = Stroke(
                            width = 3.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                    )

                    points.forEachIndexed { idx, pt ->
                        if (samples.size <= 24 || idx == points.lastIndex || idx == 0) {
                            drawCircle(
                                color = lineColor,
                                radius = if (idx == points.lastIndex) 5.dp.toPx() else 3.dp.toPx(),
                                center = pt,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = startTime,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "النطاق: $chartMin إلى $chartMax dBm",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = endTime,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MetricPill(label = "الأقوى", value = "$maxVal dBm", modifier = Modifier.weight(1f))
                MetricPill(label = "المتوسط", value = "$avgVal dBm", modifier = Modifier.weight(1f))
                MetricPill(label = "الأضعف", value = "$minVal dBm", modifier = Modifier.weight(1f))
            }
        }
    }
}
