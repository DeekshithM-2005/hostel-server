package com.hostelcare.presentation.mess

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.outlined.ElectricBolt
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import coil.compose.AsyncImage
import com.hostelcare.domain.model.Complaint
import com.hostelcare.domain.model.ComplaintStatus
import com.hostelcare.presentation.common.components.EmptyState
import com.hostelcare.presentation.common.components.ErrorState
import com.hostelcare.presentation.common.components.HcGlassCard
import com.hostelcare.presentation.common.components.HcTopAppBar
import com.hostelcare.presentation.common.components.InlineLoading
import com.hostelcare.presentation.common.components.PriorityBadge
import com.hostelcare.presentation.common.components.StatusChip
import com.hostelcare.presentation.common.theme.Dimens
import com.hostelcare.presentation.common.theme.PrimaryBlue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublicMessFeedScreen(
    viewModel: MessViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToCreateComplaint: () -> Unit,
    onNavigateToDetail: (String) -> Unit
) {
    val feedItems = viewModel.publicFeedFlow.collectAsLazyPagingItems()
    var isRefreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            HcTopAppBar(
                title = "Public Mess Feed",
                canNavigateBack = true,
                onNavigateBack = onNavigateBack
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNavigateToCreateComplaint,
                containerColor = PrimaryBlue,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "File Issue")
            }
        }
    ) { paddingValues ->
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = {
                scope.launch {
                    isRefreshing = true
                    feedItems.refresh()
                    delay(500L)
                    isRefreshing = false
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (val refreshState = feedItems.loadState.refresh) {
                is LoadState.Loading -> {
                    InlineLoading(message = "Loading mess complaints feed...")
                }
                is LoadState.Error -> {
                    ErrorState(
                        title = "Could not load feed",
                        message = refreshState.error.localizedMessage ?: "Network error",
                        onRetry = { feedItems.retry() }
                    )
                }
                is LoadState.NotLoading -> {
                    if (feedItems.itemCount == 0) {
                        EmptyState(
                            title = "No mess complaints",
                            description = "Everything looks good! No public complaints reported for the mess.",
                            actionText = "Report an Issue",
                            onActionClick = onNavigateToCreateComplaint
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = Dimens.SpacingMedium, vertical = Dimens.SpacingSmall),
                            verticalArrangement = Arrangement.spacedBy(Dimens.SpacingSmall)
                        ) {
                            items(
                                count = feedItems.itemCount,
                                key = feedItems.itemKey { it.id },
                                contentType = { "mess_complaint" }
                            ) { index ->
                                val complaint = feedItems[index]
                                if (complaint != null) {
                                    val isUpvoted = viewModel.upvotedMap[complaint.id] ?: false
                                    val upvoteCount = viewModel.upvoteCounts[complaint.id] ?: complaint.upvotesCount

                                    MessFeedCard(
                                        complaint = complaint,
                                        isUpvoted = isUpvoted,
                                        upvoteCount = upvoteCount,
                                        onUpvoteClick = {
                                            viewModel.toggleUpvote(complaint.id, complaint.upvotesCount)
                                        },
                                        onClick = { onNavigateToDetail(complaint.id) }
                                    )
                                }
                            }

                            item { Spacer(modifier = Modifier.height(72.dp)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MessFeedCard(
    complaint: Complaint,
    isUpvoted: Boolean,
    upvoteCount: Int,
    onUpvoteClick: () -> Unit,
    onClick: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()) }

    HcGlassCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        // Author & Status Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (complaint.isAnonymous) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF6366F1).copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.VisibilityOff,
                            contentDescription = null,
                            tint = Color(0xFF6366F1),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(Dimens.SpacingSmall))
                    Text(
                        text = "Anonymous Student",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF6366F1)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(PrimaryBlue.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "S",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryBlue
                        )
                    }
                    Spacer(modifier = Modifier.width(Dimens.SpacingSmall))
                    Text(
                        text = "Student • ${complaint.roomNumber ?: "Room"}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            StatusChip(status = complaint.status)
        }

        Spacer(modifier = Modifier.height(Dimens.SpacingSmall))

        // Title & Description
        Text(
            text = complaint.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = complaint.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 3
        )

        // Photo thumbnails
        if (complaint.attachments.isNotEmpty()) {
            Spacer(modifier = Modifier.height(Dimens.SpacingSmall))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(
                    items = complaint.attachments,
                    key = { it.id },
                    contentType = { "attachment" }
                ) { attachment ->
                    AsyncImage(
                        model = attachment.fileUrl,
                        contentDescription = null,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(Dimens.SpacingMedium))

        // Footer Row with Priority, Date, Escalation, and Upvote Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PriorityBadge(priority = complaint.priority)

                if (complaint.status == ComplaintStatus.ESCALATED) {
                    Spacer(modifier = Modifier.width(Dimens.SpacingSmall))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFFEF4444).copy(alpha = 0.12f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ElectricBolt,
                            contentDescription = null,
                            tint = Color(0xFFDC2626),
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = "48h SLA Escalated",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFDC2626),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Upvote Pill Button
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        if (isUpvoted) PrimaryBlue.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                    .border(
                        width = 1.dp,
                        color = if (isUpvoted) PrimaryBlue else Color.Transparent,
                        shape = RoundedCornerShape(20.dp)
                    )
                    .clickable(onClick = onUpvoteClick)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowUpward,
                    contentDescription = "Upvote",
                    tint = if (isUpvoted) PrimaryBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "$upvoteCount",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isUpvoted) PrimaryBlue else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
