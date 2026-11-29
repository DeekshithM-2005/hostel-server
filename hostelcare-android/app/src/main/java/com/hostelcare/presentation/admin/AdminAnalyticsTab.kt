package com.hostelcare.presentation.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hostelcare.R
import com.hostelcare.presentation.admin.components.CategoryBreakdownChart
import com.hostelcare.presentation.admin.components.HostelMessComparisonChart
import com.hostelcare.presentation.admin.components.SlaComplianceDonutChart
import com.hostelcare.presentation.common.components.ErrorState
import com.hostelcare.presentation.common.components.FullScreenLoading
import com.hostelcare.presentation.common.components.HcGlassCard
import com.hostelcare.presentation.common.components.PriorityBadge
import com.hostelcare.presentation.common.theme.Dimens
import com.hostelcare.presentation.common.theme.PrimaryBlue
import com.hostelcare.presentation.common.theme.SecondaryTeal
import com.hostelcare.presentation.common.theme.StatusEscalated
import com.hostelcare.presentation.common.theme.StatusInProgress
import com.hostelcare.presentation.common.theme.StatusOpen
import com.hostelcare.presentation.common.theme.StatusResolved

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminAnalyticsTab(
    uiState: AdminUiState,
    onRefresh: () -> Unit,
    onNavigateToComplaintDetail: (String) -> Unit
) {
    if (uiState.isLoadingAnalytics && uiState.overview.totalComplaints == 0 && uiState.categoryAnalytics.isEmpty()) {
        FullScreenLoading(message = "Loading campus analytics...")
        return
    }

    if (uiState.analyticsError != null && uiState.categoryAnalytics.isEmpty() && uiState.overview.totalComplaints == 0) {
        ErrorState(
            title = "Analytics Unavailable",
            message = uiState.analyticsError,
            onRetry = onRefresh
        )
        return
    }

    PullToRefreshBox(
        isRefreshing = uiState.isLoadingAnalytics,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = Dimens.SpacingMedium),
            verticalArrangement = Arrangement.spacedBy(Dimens.SpacingMedium)
        ) {
            item {
                Spacer(modifier = Modifier.height(Dimens.SpacingSmall))
                Text(
                    text = stringResource(R.string.admin_overview_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(Dimens.SpacingSmall))

                Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpacingSmall)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSmall)
                    ) {
                        AdminKpiTile(
                            label = stringResource(R.string.admin_metric_total),
                            value = uiState.overview.totalComplaints.toString(),
                            color = PrimaryBlue,
                            icon = Icons.Default.ConfirmationNumber,
                            modifier = Modifier.weight(1f)
                        )
                        AdminKpiTile(
                            label = stringResource(R.string.admin_metric_open),
                            value = uiState.overview.open.toString(),
                            color = StatusOpen,
                            icon = Icons.Default.ReportProblem,
                            modifier = Modifier.weight(1f)
                        )
                        AdminKpiTile(
                            label = stringResource(R.string.admin_metric_in_progress),
                            value = uiState.overview.inProgress.toString(),
                            color = StatusInProgress,
                            icon = Icons.Default.HourglassTop,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSmall)
                    ) {
                        AdminKpiTile(
                            label = stringResource(R.string.admin_metric_resolved),
                            value = uiState.overview.resolved.toString(),
                            color = StatusResolved,
                            icon = Icons.Default.CheckCircle,
                            modifier = Modifier.weight(1f)
                        )
                        AdminKpiTile(
                            label = stringResource(R.string.admin_metric_escalated),
                            value = uiState.overview.escalated.toString(),
                            color = StatusEscalated,
                            icon = Icons.Default.Warning,
                            modifier = Modifier.weight(1f)
                        )
                        AdminKpiTile(
                            label = stringResource(R.string.admin_metric_avg_res),
                            value = "${uiState.overview.avgResolutionHours}h",
                            color = SecondaryTeal,
                            icon = Icons.Default.AccessTime,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item {
                SlaComplianceDonutChart(summary = uiState.slaBreaches)
            }

            item {
                CategoryBreakdownChart(categories = uiState.categoryAnalytics)
            }

            item {
                HostelMessComparisonChart(trends = uiState.messTrends)
            }

            if (uiState.slaBreaches.recentBreaches.isNotEmpty()) {
                item {
                    Text(
                        text = "Recent SLA Breaches",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                items(
                    items = uiState.slaBreaches.recentBreaches.take(10),
                    key = { it.id }
                ) { breach ->
                    HcGlassCard(
                        modifier = Modifier.animateItem(),
                        onClick = { onNavigateToComplaintDetail(breach.id) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = breach.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${breach.blockName} • ${breach.hoursElapsed}h / ${breach.slaThresholdHours}h SLA",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StatusEscalated
                                )
                            }
                            Spacer(modifier = Modifier.width(Dimens.SpacingSmall))
                            PriorityBadge(priority = breach.priority)
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(Dimens.SpacingLarge)) }
        }
    }
}

@Composable
private fun AdminKpiTile(
    label: String,
    value: String,
    color: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = "$label: $value"
        },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(Dimens.SpacingSmall),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = color,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
