package com.hostelcare.presentation.complaint

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.hostelcare.domain.model.Complaint
import com.hostelcare.domain.model.ComplaintStatus
import com.hostelcare.presentation.common.components.EmptyState
import com.hostelcare.presentation.common.components.ErrorState
import com.hostelcare.presentation.common.components.HcTopAppBar
import com.hostelcare.presentation.common.components.InlineLoading
import com.hostelcare.presentation.common.theme.Dimens
import com.hostelcare.presentation.common.theme.PrimaryBlue
import com.hostelcare.presentation.common.theme.Shapes
import com.hostelcare.presentation.home.ComplaintSummaryCard
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComplaintListScreen(
    viewModel: ComplaintViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToDetail: (String) -> Unit,
    onNavigateToCreate: () -> Unit
) {
    val pagingItems = viewModel.complaintsPagingFlow.collectAsLazyPagingItems()
    val offlineComplaints by viewModel.offlineComplaints.collectAsStateWithLifecycle()
    val selectedStatus by viewModel.selectedStatus.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()

    var isSearchExpanded by remember { mutableStateOf(false) }
    var isRefreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val isOfflineMode = pagingItems.loadState.refresh is LoadState.Error && offlineComplaints.isNotEmpty()

    Scaffold(
        topBar = {
            HcTopAppBar(
                title = "My Tickets",
                canNavigateBack = true,
                onNavigateBack = onNavigateBack,
                actions = {
                    IconButton(onClick = { isSearchExpanded = !isSearchExpanded }) {
                        Icon(
                            imageVector = if (isSearchExpanded) Icons.Default.Close else Icons.Default.Search,
                            contentDescription = "Search",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNavigateToCreate,
                containerColor = PrimaryBlue,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Create Ticket")
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Search Input if expanded
            AnimatedVisibility(visible = isSearchExpanded) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.setSearchQuery(it) },
                    placeholder = { Text("Search by title, description or category...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Dimens.SpacingMedium, vertical = Dimens.SpacingSmall),
                    shape = Shapes.medium,
                    singleLine = true,
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null, tint = PrimaryBlue)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryBlue,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    )
                )
            }

            // Offline Mode Banner
            if (isOfflineMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                        .padding(horizontal = Dimens.SpacingMedium, vertical = Dimens.SpacingSmall),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CloudOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(Dimens.SpacingSmall))
                    Text(
                        text = "Offline Mode • Showing cached tickets",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            // Filter Chips Bar
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Dimens.SpacingMedium, vertical = Dimens.SpacingSmall),
                horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSmall)
            ) {
                item {
                    FilterChip(
                        selected = selectedStatus == null,
                        onClick = { viewModel.setStatusFilter(null) },
                        label = { Text("All") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PrimaryBlue.copy(alpha = 0.15f),
                            selectedLabelColor = PrimaryBlue
                        )
                    )
                }
                items(ComplaintStatus.entries) { status ->
                    FilterChip(
                        selected = selectedStatus == status,
                        onClick = {
                            viewModel.setStatusFilter(if (selectedStatus == status) null else status)
                        },
                        label = { Text(status.displayName) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PrimaryBlue.copy(alpha = 0.15f),
                            selectedLabelColor = PrimaryBlue
                        )
                    )
                }
            }

            // Pull to refresh & List content
            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = {
                    scope.launch {
                        isRefreshing = true
                        viewModel.refresh()
                        pagingItems.refresh()
                        delay(600L)
                        isRefreshing = false
                    }
                },
                modifier = Modifier.fillMaxSize()
            ) {
                if (isOfflineMode) {
                    // Render Room cached complaints
                    val filteredOffline = if (selectedStatus != null) {
                        offlineComplaints.filter { it.status == selectedStatus }
                    } else {
                        offlineComplaints
                    }

                    if (filteredOffline.isEmpty()) {
                        EmptyState(
                            title = "No cached tickets",
                            description = "You don't have any cached complaints under this filter.",
                            actionText = "Raise New Issue",
                            onActionClick = onNavigateToCreate
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = Dimens.SpacingMedium),
                            verticalArrangement = Arrangement.spacedBy(Dimens.SpacingSmall)
                        ) {
                            items(filteredOffline, key = { it.id }) { complaint ->
                                ComplaintSummaryCard(
                                    complaint = complaint,
                                    onClick = { onNavigateToDetail(complaint.id) }
                                )
                            }
                            item { Spacer(modifier = Modifier.height(72.dp)) }
                        }
                    }
                } else {
                    // Paging 3 items from network
                    when (val refreshState = pagingItems.loadState.refresh) {
                        is LoadState.Loading -> {
                            InlineLoading(message = "Loading your complaints...")
                        }
                        is LoadState.Error -> {
                            ErrorState(
                                title = "Could not load complaints",
                                message = refreshState.error.localizedMessage ?: "Network error",
                                onRetry = { pagingItems.retry() }
                            )
                        }
                        is LoadState.NotLoading -> {
                            if (pagingItems.itemCount == 0) {
                                EmptyState(
                                    title = "No complaints found",
                                    description = if (selectedStatus != null) {
                                        "No complaints found with status '${selectedStatus?.displayName}'"
                                    } else {
                                        "You have not submitted any room maintenance requests yet."
                                    },
                                    actionText = "Raise Room Issue",
                                    onActionClick = onNavigateToCreate
                                )
                            } else {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = Dimens.SpacingMedium),
                                    verticalArrangement = Arrangement.spacedBy(Dimens.SpacingSmall)
                                ) {
                                    items(
                                        count = pagingItems.itemCount,
                                        key = pagingItems.itemKey { it.id }
                                    ) { index ->
                                        val complaint = pagingItems[index]
                                        if (complaint != null) {
                                            ComplaintSummaryCard(
                                                complaint = complaint,
                                                onClick = { onNavigateToDetail(complaint.id) }
                                            )
                                        }
                                    }

                                    // Append loading or error state
                                    when (val appendState = pagingItems.loadState.append) {
                                        is LoadState.Loading -> {
                                            item { InlineLoading(message = "Loading more...") }
                                        }
                                        is LoadState.Error -> {
                                            item {
                                                ErrorState(
                                                    title = "Failed to load more",
                                                    message = appendState.error.localizedMessage ?: "",
                                                    onRetry = { pagingItems.retry() },
                                                    isFullScreen = false
                                                )
                                            }
                                        }
                                        else -> Unit
                                    }

                                    item { Spacer(modifier = Modifier.height(72.dp)) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
