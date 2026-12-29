package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.signal.SignalQuality
import com.example.ui.theme.SignalExcellent
import com.example.ui.theme.SignalFair
import com.example.ui.theme.SignalFairContainer
import com.example.ui.theme.SignalGood
import com.example.ui.theme.SignalNeutral
import com.example.ui.theme.SignalNeutralContainer
import com.example.ui.theme.SignalWeak
import com.example.ui.theme.SignalWeakContainer

@Composable
fun signalColorFor(quality: SignalQuality): Color = when (quality) {
    SignalQuality.EXCELLENT -> SignalExcellent
    SignalQuality.GOOD -> SignalGood
    SignalQuality.FAIR -> SignalFair
    SignalQuality.WEAK, SignalQuality.VERY_WEAK -> SignalWeak
    SignalQuality.UNAVAILABLE -> SignalNeutral
}

@Composable
fun signalContainerFor(quality: SignalQuality): Color = when (quality) {
    SignalQuality.EXCELLENT, SignalQuality.GOOD -> MaterialTheme.colorScheme.primaryContainer
    SignalQuality.FAIR -> SignalFairContainer
    SignalQuality.WEAK, SignalQuality.VERY_WEAK -> SignalWeakContainer
    SignalQuality.UNAVAILABLE -> SignalNeutralContainer
}

@Composable
fun SignalBarsIndicator(
    level: Int,
    activeColor: Color,
    modifier: Modifier = Modifier,
    barWidth: Dp = 6.dp,
    maxBarHeight: Dp = 28.dp,
    spacing: Dp = 4.dp,
) {
    val description = "${stringResource(R.string.cd_signal_bars)}: $level / 4"
    val inactiveColor = activeColor.copy(alpha = 0.18f)
    val clamped = level.coerceIn(0, 4)

    Canvas(
        modifier = modifier
            .width(barWidth * 4 + spacing * 3)
            .height(maxBarHeight)
            .semantics { contentDescription = description },
    ) {
        val bw = barWidth.toPx()
        val gap = spacing.toPx()
        val radius = CornerRadius(bw / 2f, bw / 2f)
        val ratios = listOf(0.32f, 0.54f, 0.77f, 1.0f)

        // Draw RTL-friendly: shortest on right or left? Keep classic ascending visually left-to-right
        ratios.forEachIndexed { index, ratio ->
            val bh = size.height * ratio
            val x = index * (bw + gap)
            val y = size.height - bh
            drawRoundRect(
                color = if (index < clamped) activeColor else inactiveColor,
                topLeft = Offset(x, y),
                size = Size(bw, bh),
                cornerRadius = radius,
            )
        }
    }
}

@Composable
fun QualityBadge(
    quality: SignalQuality,
    modifier: Modifier = Modifier,
) {
    val bg by animateColorAsState(
        targetValue = signalContainerFor(quality),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "badge_bg",
    )
    val fg by animateColorAsState(
        targetValue = signalColorFor(quality),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "badge_fg",
    )
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bg,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(fg),
            )
            Text(
                text = quality.arabicLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = fg,
            )
        }
    }
}

@Composable
fun MetricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
fun PermissionHintCard(
    title: String,
    description: String,
    buttonLabel: String,
    onGrantClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "grant_permission_button",
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LockOpen,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(20.dp),
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onGrantClick,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag(testTag),
            ) {
                Text(text = buttonLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(16.dp)
                        .size(30.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (action != null) {
                Spacer(Modifier.height(4.dp))
                action()
            }
        }
    }
}
