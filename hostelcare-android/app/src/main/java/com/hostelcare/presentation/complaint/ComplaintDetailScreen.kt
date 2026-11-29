package com.hostelcare.presentation.complaint

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Comment
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.hostelcare.data.remote.NetworkResult
import com.hostelcare.domain.model.Attachment
import com.hostelcare.domain.model.Comment
import com.hostelcare.domain.model.Complaint
import com.hostelcare.domain.model.ComplaintStatus
import com.hostelcare.domain.model.StatusHistory
import com.hostelcare.presentation.common.components.ErrorState
import com.hostelcare.presentation.common.components.FullScreenLoading
import com.hostelcare.presentation.common.components.HcButton
import com.hostelcare.presentation.common.components.HcButtonVariant
import com.hostelcare.presentation.common.components.HcGlassCard
import com.hostelcare.presentation.common.components.HcTopAppBar
import com.hostelcare.presentation.common.components.PriorityBadge
import com.hostelcare.presentation.common.components.StatusChip
import com.hostelcare.presentation.common.theme.Dimens
import com.hostelcare.presentation.common.theme.PrimaryBlue
import com.hostelcare.presentation.common.theme.Shapes
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun ComplaintDetailScreen(
    complaintId: String,
    viewModel: ComplaintViewModel,
    onNavigateBack: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val detailState by viewModel.detailState.collectAsStateWithLifecycle()
    val reopenState by viewModel.reopenState.collectAsStateWithLifecycle()
    val commentState by viewModel.commentState.collectAsStateWithLifecycle()

    var showReopenDialog by remember { mutableStateOf(false) }
    var reopenReason by remember { mutableStateOf("") }
    var commentText by remember { mutableStateOf("") }
    var previewImageUrl by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(complaintId) {
        viewModel.loadComplaintDetail(complaintId)
    }

    LaunchedEffect(reopenState) {
        when (val state = reopenState) {
            is NetworkResult.Success -> {
                showReopenDialog = false
                viewModel.resetReopenState()
                snackbarHostState.showSnackbar("Complaint reopened successfully")
            }
            is NetworkResult.Error -> {
                snackbarHostState.showSnackbar(state.message)
            }
            else -> Unit
        }
    }

    Scaffold(
        topBar = {
            HcTopAppBar(
                title = "Ticket Details",
                canNavigateBack = true,
                onNavigateBack = onNavigateBack
            )
        },
        bottomBar = {
            // Add comment input bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = Dimens.SpacingMedium, vertical = Dimens.SpacingSmall)
                    .imePadding(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = commentText,
                    onValueChange = { commentText = it },
                    placeholder = { Text("Add comment or update...") },
                    modifier = Modifier.weight(1f),
                    shape = Shapes.medium,
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryBlue,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    )
                )
                Spacer(modifier = Modifier.width(Dimens.SpacingSmall))
                IconButton(
                    onClick = {
                        if (commentText.isNotBlank()) {
                            viewModel.addComment(complaintId, commentText)
                            commentText = ""
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(PrimaryBlue)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send Comment",
                        tint = Color.White
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        when (val state = detailState) {
            is NetworkResult.Loading -> {
                FullScreenLoading(message = "Loading ticket details...")
            }
            is NetworkResult.Error -> {
                ErrorState(
                    title = "Failed to load ticket",
                    message = state.message,
                    onRetry = { viewModel.loadComplaintDetail(complaintId) }
                )
            }
            is NetworkResult.Success -> {
                val complaint = state.data
                DetailContent(
                    complaint = complaint,
                    modifier = Modifier.padding(paddingValues),
                    onReopenClick = { showReopenDialog = true },
                    onPhotoClick = { url -> previewImageUrl = url }
                )
            }
            null -> Unit
        }
    }

    // Reopen Confirmation Dialog
    if (showReopenDialog) {
        AlertDialog(
            onDismissRequest = { showReopenDialog = false },
            title = { Text("Reopen Complaint") },
            text = {
                Column {
                    Text(
                        text = "Why is this issue still unresolved? Please specify details so staff can re-examine it.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(Dimens.SpacingMedium))
                    OutlinedTextField(
                        value = reopenReason,
                        onValueChange = { reopenReason = it },
                        label = { Text("Reason for Reopening") },
                        placeholder = { Text("e.g. Tap started leaking again after 2 hours") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (reopenReason.isNotBlank()) {
                            viewModel.reopenComplaint(complaintId, reopenReason)
                        }
                    },
                    enabled = reopenReason.isNotBlank() && reopenState !is NetworkResult.Loading
                ) {
                    Text("Reopen Ticket", color = PrimaryBlue, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showReopenDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Fullscreen Image Preview Dialog
    if (previewImageUrl != null) {
        AlertDialog(
            onDismissRequest = { previewImageUrl = null },
            confirmButton = {
                TextButton(onClick = { previewImageUrl = null }) {
                    Text("Close")
                }
            },
            text = {
                AsyncImage(
                    model = previewImageUrl,
                    contentDescription = "Full photo preview",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                        .clip(Shapes.medium),
                    contentScale = ContentScale.Fit
                )
            }
        )
    }
}

@Composable
private fun DetailContent(
    complaint: Complaint,
    modifier: Modifier = Modifier,
    onReopenClick: () -> Unit,
    onPhotoClick: (String) -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("MMM dd, yyyy 'at' hh:mm a", Locale.getDefault()) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(Dimens.SpacingLarge),
        verticalArrangement = Arrangement.spacedBy(Dimens.SpacingMedium)
    ) {
        // Main Ticket Card
        item {
            HcGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${complaint.category.uppercase()} ISSUE",
                        style = MaterialTheme.typography.labelMedium,
                        color = PrimaryBlue,
                        fontWeight = FontWeight.Bold
                    )
                    StatusChip(status = complaint.status)
                }

                Spacer(modifier = Modifier.height(Dimens.SpacingSmall))

                Text(
                    text = complaint.title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(Dimens.SpacingExtraSmall))

                Text(
                    text = "Room ${complaint.roomNumber ?: "Assigned Room"} • Filed ${dateFormat.format(complaint.createdAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(Dimens.SpacingMedium))

                PriorityBadge(priority = complaint.priority)

                Spacer(modifier = Modifier.height(Dimens.SpacingMedium))

                Text(
                    text = "Description",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(Dimens.SpacingExtraSmall))
                Text(
                    text = complaint.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // Reopen Button if allowed (RESOLVED and within 7 days)
        if (complaint.canReopen) {
            item {
                HcGlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Still having this issue?",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "You can reopen this complaint within 7 days of resolution.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(Dimens.SpacingSmall))
                        HcButton(
                            text = "Reopen",
                            onClick = onReopenClick,
                            variant = HcButtonVariant.OUTLINED,
                            modifier = Modifier.width(110.dp)
                        )
                    }
                }
            }
        }

        // Photo Attachments Gallery
        if (complaint.attachments.isNotEmpty()) {
            item {
                Text(
                    text = "Photos (${complaint.attachments.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(Dimens.SpacingSmall))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSmall)) {
                    items(
                        items = complaint.attachments,
                        key = { it.id },
                        contentType = { "attachment" }
                    ) { attachment ->
                        val url = attachment.fileUrl
                        Box(
                            modifier = Modifier
                                .size(110.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { url?.let { onPhotoClick(it) } }
                        ) {
                            AsyncImage(
                                model = url,
                                contentDescription = attachment.originalName,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                }
            }
        }

        // Status Timeline Section
        item {
            Text(
                text = "Status Timeline",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        item {
            HcGlassCard {
                if (complaint.statusHistory.isEmpty()) {
                    StatusTimelineNode(
                        title = "Ticket Created",
                        subtitle = "Awaiting staff assignment",
                        date = complaint.createdAt,
                        isLast = true
                    )
                } else {
                    complaint.statusHistory.forEachIndexed { index, history ->
                        val isLast = index == complaint.statusHistory.size - 1
                        StatusTimelineNode(
                            title = "Status changed to ${history.toStatus.displayName}",
                            subtitle = history.reason ?: (history.changedByName?.let { "Updated by $it" } ?: "System updated"),
                            date = history.createdAt,
                            isLast = isLast
                        )
                    }
                }
            }
        }

        // Comments Section
        item {
            Text(
                text = "Comments (${complaint.comments.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (complaint.comments.isEmpty()) {
            item {
                Text(
                    text = "No comments yet. Send a message below to communicate with your warden or staff.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(
                items = complaint.comments,
                key = { it.id },
                contentType = { "comment" }
            ) { comment ->
                CommentBubble(comment = comment)
            }
        }

        item {
            Spacer(modifier = Modifier.height(56.dp))
        }
    }
}

@Composable
private fun StatusTimelineNode(
    title: String,
    subtitle: String,
    date: java.util.Date,
    isLast: Boolean
) {
    val timeFormat = remember { SimpleDateFormat("MMM dd, hh:mm a", Locale.getDefault()) }

    Row(modifier = Modifier.fillMaxWidth()) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(PrimaryBlue)
            )
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(36.dp)
                        .background(PrimaryBlue.copy(alpha = 0.3f))
                )
            }
        }

        Spacer(modifier = Modifier.width(Dimens.SpacingMedium))

        Column(modifier = Modifier.padding(bottom = if (!isLast) Dimens.SpacingMedium else 0.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = timeFormat.format(date),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
private fun CommentBubble(comment: Comment) {
    val timeFormat = remember { SimpleDateFormat("MMM dd, hh:mm a", Locale.getDefault()) }

    HcGlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(PrimaryBlue.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = (comment.userName ?: "U").take(1).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryBlue
                    )
                }
                Spacer(modifier = Modifier.width(Dimens.SpacingSmall))
                Text(
                    text = comment.userName ?: "User",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                if (comment.userRole != null) {
                    Spacer(modifier = Modifier.width(Dimens.SpacingSmall))
                    Text(
                        text = "(${comment.userRole})",
                        style = MaterialTheme.typography.labelSmall,
                        color = PrimaryBlue
                    )
                }
            }

            Text(
                text = timeFormat.format(comment.createdAt),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(Dimens.SpacingSmall))

        Text(
            text = comment.comment,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
