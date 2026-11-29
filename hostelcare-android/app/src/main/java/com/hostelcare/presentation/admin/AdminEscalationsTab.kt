package com.hostelcare.presentation.admin

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hostelcare.R
import com.hostelcare.domain.model.EscalatedComplaint
import com.hostelcare.presentation.common.components.EmptyState
import com.hostelcare.presentation.common.components.HcButton
import com.hostelcare.presentation.common.components.HcButtonVariant
import com.hostelcare.presentation.common.components.HcGlassCard
import com.hostelcare.presentation.common.components.PriorityBadge
import com.hostelcare.presentation.common.theme.Dimens
import com.hostelcare.presentation.common.theme.PrimaryBlue
import com.hostelcare.presentation.common.theme.StatusEscalated
import com.hostelcare.presentation.common.theme.StatusResolved

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminEscalationsTab(
    uiState: AdminUiState,
    onRefresh: () -> Unit,
    onTriggerSlaCheck: () -> Unit,
    onRevealIdentity: (String) -> Unit,
    onDismissRevealedIdentity: () -> Unit,
    onNavigateToComplaintDetail: (String) -> Unit
) {
    var pendingRevealComplaint by remember { mutableStateOf<EscalatedComplaint?>(null) }

    PullToRefreshBox(
        isRefreshing = uiState.isLoadingEscalations,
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
                HcGlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = StatusEscalated,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(Dimens.SpacingSmall))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "SLA Escalation Engine",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Evaluate open tickets against CRITICAL (12h), HIGH (24h), MEDIUM (72h), LOW (120h) SLAs.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(Dimens.SpacingMedium))

                    HcButton(
                        text = stringResource(R.string.admin_escalations_trigger),
                        onClick = onTriggerSlaCheck,
                        isLoading = uiState.isActionLoading,
                        leadingIcon = {
                            Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        height = 44.dp
                    )

                    AnimatedVisibility(visible = uiState.lastTriggerResult != null) {
                        uiState.lastTriggerResult?.let { res ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = StatusResolved.copy(alpha = 0.12f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = Dimens.SpacingSmall)
                            ) {
                                Text(
                                    text = "Last run: ${res.totalChecked} checked • ${res.escalatedCount} escalated • ${res.warnedCount} SLA warnings",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = StatusResolved,
                                    modifier = Modifier.padding(Dimens.SpacingSmall)
                                )
                            }
                        }
                    }
                }
            }

            if (uiState.escalatedComplaints.isEmpty() && !uiState.isLoadingEscalations) {
                item {
                    EmptyState(
                        title = "All Clear",
                        description = stringResource(R.string.admin_escalations_empty),
                        isFullScreen = false,
                        modifier = Modifier.padding(vertical = Dimens.SpacingExtraLarge)
                    )
                }
            } else {
                items(uiState.escalatedComplaints, key = { it.id }) { complaint ->
                    EscalatedComplaintCard(
                        complaint = complaint,
                        onOpenDetail = { onNavigateToComplaintDetail(complaint.id) },
                        onRevealClick = { pendingRevealComplaint = complaint }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(Dimens.SpacingLarge)) }
        }
    }

    // Confirmation before audit-logged reveal
    pendingRevealComplaint?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingRevealComplaint = null },
            title = { Text(stringResource(R.string.admin_reveal_confirm_title), fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(R.string.admin_reveal_confirm_msg)) },
            confirmButton = {
                HcButton(
                    text = stringResource(R.string.action_confirm),
                    onClick = {
                        onRevealIdentity(target.id)
                        pendingRevealComplaint = null
                    },
                    variant = HcButtonVariant.DANGER,
                    height = 38.dp
                )
            },
            dismissButton = {
                TextButton(onClick = { pendingRevealComplaint = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    // Revealed Identity Modal
    uiState.revealedIdentity?.let { identity ->
        AlertDialog(
            onDismissRequest = onDismissRevealedIdentity,
            title = { Text("Revealed Complainant Identity", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Name: ${identity.fullName}", fontWeight = FontWeight.SemiBold)
                    Text("Email: ${identity.email}")
                    Text("Phone: ${identity.phone ?: "Not on file"}")
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Notice: This access was recorded in the compliance audit log.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusEscalated
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = onDismissRevealedIdentity) {
                    Text(stringResource(R.string.action_close))
                }
            }
        )
    }
}

@Composable
private fun EscalatedComplaintCard(
    complaint: EscalatedComplaint,
    onOpenDetail: () -> Unit,
    onRevealClick: () -> Unit
) {
    HcGlassCard(onClick = onOpenDetail) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = StatusEscalated.copy(alpha = 0.14f)
            ) {
                Text(
                    text = "${complaint.type.name} • ${complaint.category}",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = StatusEscalated,
                    fontWeight = FontWeight.Bold
                )
            }
            PriorityBadge(priority = complaint.priority)
        }

        Spacer(modifier = Modifier.height(Dimens.SpacingSmall))

        Text(
            text = complaint.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = complaint.description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(Dimens.SpacingSmall))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                .padding(Dimens.SpacingSmall),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Block: ${complaint.blockName ?: "Unassigned"}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "By: ${complaint.studentName ?: "Unknown"} • Staff: ${complaint.assigneeName ?: "None"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (complaint.isAnonymous) {
            Spacer(modifier = Modifier.height(Dimens.SpacingSmall))
            HcButton(
                text = stringResource(R.string.admin_reveal_identity),
                onClick = onRevealClick,
                variant = HcButtonVariant.OUTLINED,
                leadingIcon = {
                    Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                height = 38.dp
            )
        }
    }
}
