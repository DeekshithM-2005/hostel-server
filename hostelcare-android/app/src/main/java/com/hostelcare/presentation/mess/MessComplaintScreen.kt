package com.hostelcare.presentation.mess

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import com.hostelcare.domain.model.Priority
import com.hostelcare.presentation.common.components.HcButton
import com.hostelcare.presentation.common.components.HcGlassCard
import com.hostelcare.presentation.common.components.HcTextField
import com.hostelcare.presentation.common.components.HcTopAppBar
import com.hostelcare.presentation.common.components.PriorityBadge
import com.hostelcare.presentation.common.theme.Dimens
import com.hostelcare.presentation.common.theme.PrimaryBlue

val MessCategories = listOf(
    "HYGIENE" to "Hygiene & Cleanliness",
    "FOOD_QUALITY" to "Food Quality & Taste",
    "FOOD_QUANTITY" to "Food Shortage / Refill",
    "LATE_SERVICE" to "Late Service / Timings",
    "STAFF_BEHAVIOR" to "Staff Behavior",
    "FOREIGN_OBJECT" to "Foreign Object Found"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MessComplaintScreen(
    viewModel: MessViewModel,
    onNavigateBack: () -> Unit,
    onComplaintSubmitted: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val complaintState by viewModel.complaintState.collectAsStateWithLifecycle()

    var selectedCategoryKey by remember { mutableStateOf(MessCategories.first().first) }
    var selectedPriority by remember { mutableStateOf(Priority.MEDIUM) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var isAnonymous by remember { mutableStateOf(false) }
    var selectedImageUris by remember { mutableStateOf<List<Uri>>(emptyList()) }

    var titleError by remember { mutableStateOf<String?>(null) }
    var descriptionError by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(3)
    ) { uris ->
        if (uris.isNotEmpty()) {
            selectedImageUris = (selectedImageUris + uris).take(3)
        }
    }

    LaunchedEffect(complaintState) {
        when (val state = complaintState) {
            is NetworkResult.Success -> {
                viewModel.resetComplaintState()
                onComplaintSubmitted()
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
                title = "File Mess Complaint",
                canNavigateBack = true,
                onNavigateBack = onNavigateBack
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(Dimens.SpacingLarge)
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(Dimens.SpacingMedium)
        ) {
            // Anonymous Submission Card
            HcGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (isAnonymous) Color(0xFF6366F1).copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.VisibilityOff,
                                contentDescription = null,
                                tint = if (isAnonymous) Color(0xFF6366F1) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(Dimens.SpacingSmall))
                        Column {
                            Text(
                                text = "Submit Anonymously",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Hide your name and room number on public feed",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = isAnonymous,
                        onCheckedChange = { isAnonymous = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = PrimaryBlue)
                    )
                }
            }

            // Category Selection
            Text(
                text = "Issue Category",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSmall),
                verticalArrangement = Arrangement.spacedBy(Dimens.SpacingSmall)
            ) {
                MessCategories.forEach { (key, label) ->
                    val isSelected = key == selectedCategoryKey
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedCategoryKey = key },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PrimaryBlue.copy(alpha = 0.15f),
                            selectedLabelColor = PrimaryBlue
                        )
                    )
                }
            }

            // Priority Selection
            Text(
                text = "Priority Level",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSmall)
            ) {
                Priority.entries.forEach { priority ->
                    val isSelected = priority == selectedPriority
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedPriority = priority },
                        label = { PriorityBadge(priority = priority) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Title input
            HcTextField(
                value = title,
                onValueChange = {
                    title = it
                    if (titleError != null) titleError = null
                },
                label = "Complaint Title",
                placeholder = "e.g. Insects found in rice or cold food served",
                errorMessage = titleError
            )

            // Description input
            HcTextField(
                value = description,
                onValueChange = {
                    if (it.length <= 2000) {
                        description = it
                        if (descriptionError != null) descriptionError = null
                    }
                },
                label = "Detailed Description",
                placeholder = "Describe what meal was affected, date/time, and details for the Mess Committee...",
                singleLine = false,
                minLines = 4,
                maxLines = 7,
                errorMessage = descriptionError,
                helperText = "${description.length}/2000 characters (min 10)"
            )

            // Photos
            Text(
                text = "Evidence Photos (${selectedImageUris.size}/3)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSmall)) {
                if (selectedImageUris.size < 3) {
                    item {
                        Box(
                            modifier = Modifier
                                .size(88.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, PrimaryBlue.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                .background(PrimaryBlue.copy(alpha = 0.05f))
                                .clickable {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.AddAPhoto,
                                    contentDescription = null,
                                    tint = PrimaryBlue,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Add Photo",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PrimaryBlue
                                )
                            }
                        }
                    }
                }

                items(selectedImageUris) { uri ->
                    Box(
                        modifier = Modifier
                            .size(88.dp)
                            .clip(RoundedCornerShape(12.dp))
                    ) {
                        AsyncImage(
                            model = uri,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        IconButton(
                            onClick = { selectedImageUris = selectedImageUris.filter { it != uri } },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(2.dp)
                                .size(24.dp)
                                .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Remove",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(Dimens.SpacingMedium))

            // Submit Button
            HcButton(
                text = "Submit to Mess Committee",
                onClick = {
                    val t = title.trim()
                    val d = description.trim()
                    if (t.length < 3) {
                        titleError = "Title must be at least 3 characters"
                        return@HcButton
                    }
                    if (d.length < 10) {
                        descriptionError = "Description must be at least 10 characters"
                        return@HcButton
                    }

                    viewModel.createMessComplaint(
                        category = selectedCategoryKey,
                        title = t,
                        description = d,
                        isAnonymous = isAnonymous,
                        priority = selectedPriority
                    )
                },
                isLoading = complaintState is NetworkResult.Loading,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(Dimens.SpacingLarge))
        }
    }
}
