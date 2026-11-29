package com.hostelcare.presentation.admin.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hostelcare.R
import com.hostelcare.domain.model.CategoryAnalytics
import com.hostelcare.domain.model.MessRatingTrend
import com.hostelcare.domain.model.Priority
import com.hostelcare.domain.model.SlaBreachSummary
import com.hostelcare.presentation.common.components.HcGlassCard
import com.hostelcare.presentation.common.theme.Dimens
import com.hostelcare.presentation.common.theme.PrimaryBlue
import com.hostelcare.presentation.common.theme.SecondaryTeal
import com.hostelcare.presentation.common.theme.StatusEscalated
import com.hostelcare.presentation.common.theme.StatusInProgress
import com.hostelcare.presentation.common.theme.StatusOpen
import com.hostelcare.presentation.common.theme.StatusResolved
import java.util.Locale

/**
 * Animated horizontal stacked bar chart showing complaint volume and resolution speed per category.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryBreakdownChart(
    categories: List<CategoryAnalytics>,
    modifier: Modifier = Modifier
) {
    var animTarget by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(categories) { animTarget = 1f }
    val progress by animateFloatAsState(
        targetValue = animTarget,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "categoryChartProgress"
    )

    val maxTotal = (categories.maxOfOrNull { it.total } ?: 1).coerceAtLeast(1)

    HcGlassCard(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.admin_chart_categories),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(Dimens.SpacingSmall))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingMedium),
            verticalArrangement = Arrangement.spacedBy(Dimens.SpacingExtraSmall)
        ) {
            ChartLegendDot(color = StatusResolved, label = "Resolved")
            ChartLegendDot(color = StatusInProgress, label = "Active")
            ChartLegendDot(color = StatusOpen, label = "Open")
            ChartLegendDot(color = StatusEscalated, label = "Escalated")
        }

        Spacer(modifier = Modifier.height(Dimens.SpacingMedium))

        if (categories.isEmpty()) {
            Text(
                text = "No category analytics recorded yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpacingMedium)) {
                categories.sortedByDescending { it.total }.forEach { cat ->
                    val cdText = "${cat.category}: ${cat.total} total, ${cat.resolved} resolved, " +
                        "${cat.inProgress} in progress, ${cat.open} open, ${cat.escalated} escalated, " +
                        "average ${cat.avgResolutionHours} hours"

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics(mergeDescendants = true) { contentDescription = cdText }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = cat.category.replace("_", " "),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${cat.total} (${cat.avgResolutionHours}h avg)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        val trackColor = MaterialTheme.colorScheme.surfaceVariant
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp)
                                .clip(RoundedCornerShape(6.dp))
                        ) {
                            drawRoundRect(
                                color = trackColor,
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )
                            val totalWidth = size.width * (cat.total.toFloat() / maxTotal) * progress
                            if (cat.total > 0 && totalWidth > 0f) {
                                var offsetX = 0f
                                val segments = listOf(
                                    cat.resolved to StatusResolved,
                                    cat.inProgress to StatusInProgress,
                                    cat.open to StatusOpen,
                                    cat.escalated to StatusEscalated
                                )
                                segments.forEach { (count, color) ->
                                    if (count > 0) {
                                        val segWidth = totalWidth * (count.toFloat() / cat.total)
                                        drawRect(
                                            color = color,
                                            topLeft = Offset(offsetX, 0f),
                                            size = Size(segWidth, size.height)
                                        )
                                        offsetX += segWidth
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Animated circular SLA compliance vs breach ring chart + priority threshold breakdown.
 */
@Composable
fun SlaComplianceDonutChart(
    summary: SlaBreachSummary,
    modifier: Modifier = Modifier
) {
    var animTarget by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(summary) { animTarget = 1f }
    val sweepFactor by animateFloatAsState(
        targetValue = animTarget,
        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
        label = "slaDonutSweep"
    )

    val compliancePct = (100.0 - summary.breachRatePercentage).coerceIn(0.0, 100.0)
    val breachRatio = (summary.breachRatePercentage / 100.0).toFloat().coerceIn(0f, 1f)
    val chartCd = "SLA compliance is ${String.format(Locale.getDefault(), "%.1f", compliancePct)} percent, " +
        "${summary.totalBreaches} breaches out of ${summary.totalComplaints} complaints"

    HcGlassCard(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.admin_chart_sla),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(Dimens.SpacingMedium))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) { contentDescription = chartCd },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(116.dp),
                contentAlignment = Alignment.Center
            ) {
                val trackColor = MaterialTheme.colorScheme.surfaceVariant
                Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                    val stroke = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = stroke
                    )
                    val compliantSweep = 360f * (1f - breachRatio) * sweepFactor
                    val breachSweep = 360f * breachRatio * sweepFactor
                    if (compliantSweep > 0f) {
                        drawArc(
                            color = StatusResolved,
                            startAngle = -90f,
                            sweepAngle = compliantSweep,
                            useCenter = false,
                            style = stroke
                        )
                    }
                    if (breachSweep > 0f) {
                        drawArc(
                            color = StatusEscalated,
                            startAngle = -90f + compliantSweep,
                            sweepAngle = breachSweep,
                            useCenter = false,
                            style = stroke
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${String.format(Locale.getDefault(), "%.0f", compliancePct)}%",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (compliancePct >= 80) StatusResolved else StatusInProgress
                    )
                    Text(
                        text = "On SLA",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.width(Dimens.SpacingMedium))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                summary.breachesByPriority.forEach { stat ->
                    val slaHours = when (stat.priority) {
                        Priority.CRITICAL -> "12h"
                        Priority.HIGH -> "24h"
                        Priority.MEDIUM -> "72h"
                        Priority.LOW -> "120h"
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${stat.priority.displayName} ($slaHours)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "${stat.breached}/${stat.total} breached",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (stat.breached > 0) StatusEscalated else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (stat.breached > 0) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}

/**
 * Animated vertical bar chart comparing mess rating averages across hostel blocks.
 */
@Composable
fun HostelMessComparisonChart(
    trends: List<MessRatingTrend>,
    modifier: Modifier = Modifier
) {
    var animTarget by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(trends) { animTarget = 1f }
    val barProgress by animateFloatAsState(
        targetValue = animTarget,
        animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
        label = "messBarProgress"
    )

    HcGlassCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.admin_chart_mess),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Surface(
                shape = CircleShape,
                color = PrimaryBlue.copy(alpha = 0.12f)
            ) {
                Text(
                    text = "4.0★ Target",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = PrimaryBlue,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(Dimens.SpacingMedium))

        if (trends.isEmpty()) {
            Text(
                text = "No hostel mess ratings collected yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            val chartDesc = trends.joinToString("; ") {
                "${it.hostelCode} ${it.blockName}: ${it.averageRating} stars from ${it.totalRatings} ratings"
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) { contentDescription = chartDesc }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val targetY = size.height * (1f - (4.0f / 5.0f))
                        drawLine(
                            color = Color(0xFFF59E0B).copy(alpha = 0.55f),
                            start = Offset(0f, targetY),
                            end = Offset(size.width, targetY),
                            strokeWidth = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                        )

                        val slotWidth = size.width / trends.size.coerceAtLeast(1)
                        val barWidth = (slotWidth * 0.45f).coerceIn(18.dp.toPx(), 44.dp.toPx())

                        trends.forEachIndexed { idx, trend ->
                            val ratingRatio = (trend.averageRating.toFloat() / 5.0f).coerceIn(0f, 1f)
                            val barHeight = size.height * ratingRatio * barProgress
                            val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                            val top = size.height - barHeight
                            val barColor = when {
                                trend.averageRating >= 4.0 -> SecondaryTeal
                                trend.averageRating >= 3.0 -> PrimaryBlue
                                trend.averageRating > 0.0 -> StatusInProgress
                                else -> Color.Gray.copy(alpha = 0.35f)
                            }
                            drawRoundRect(
                                color = barColor,
                                topLeft = Offset(left, top),
                                size = Size(barWidth, barHeight),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(Dimens.SpacingSmall))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    trends.forEach { trend ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = null,
                                    tint = Color(0xFFF59E0B),
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = String.format(Locale.getDefault(), "%.1f", trend.averageRating),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "${trend.hostelCode}-${trend.blockName}".take(12),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
