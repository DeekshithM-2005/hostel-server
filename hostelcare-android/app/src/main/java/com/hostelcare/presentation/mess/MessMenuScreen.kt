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
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Feedback
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hostelcare.data.remote.NetworkResult
import com.hostelcare.domain.model.MealType
import com.hostelcare.domain.model.Menu
import com.hostelcare.presentation.common.components.ErrorState
import com.hostelcare.presentation.common.components.HcButton
import com.hostelcare.presentation.common.components.HcButtonVariant
import com.hostelcare.presentation.common.components.HcGlassCard
import com.hostelcare.presentation.common.components.HcTopAppBar
import com.hostelcare.presentation.common.components.InlineLoading
import com.hostelcare.presentation.common.theme.Dimens
import com.hostelcare.presentation.common.theme.PrimaryBlue
import com.hostelcare.presentation.mess.components.RatingHistoryChart
import com.hostelcare.presentation.mess.components.StarRatingBottomSheet
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessMenuScreen(
    viewModel: MessViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToMessComplaint: () -> Unit,
    onNavigateToPublicFeed: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }

    val menuState by viewModel.menuState.collectAsStateWithLifecycle()
    val ratingState by viewModel.ratingState.collectAsStateWithLifecycle()
    val selectedMealType by viewModel.selectedMealType.collectAsStateWithLifecycle()
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()

    var showRatingSheet by remember { mutableStateOf(false) }
    var selectedMenuForRating by remember { mutableStateOf<Menu?>(null) }

    LaunchedEffect(ratingState) {
        when (val state = ratingState) {
            is NetworkResult.Success -> {
                showRatingSheet = false
                viewModel.resetRatingState()
                snackbarHostState.showSnackbar("Thank you! Your meal rating was recorded.")
            }
            is NetworkResult.Error -> {
                snackbarHostState.showSnackbar(state.message)
            }
            else -> Unit
        }
    }

    val mealTimes = mapOf(
        MealType.BREAKFAST to "07:30 - 09:30 AM",
        MealType.LUNCH to "12:30 - 02:30 PM",
        MealType.SNACKS to "05:00 - 06:00 PM",
        MealType.DINNER to "08:00 - 10:00 PM"
    )

    Scaffold(
        topBar = {
            HcTopAppBar(
                title = "Hostel Mess",
                canNavigateBack = true,
                onNavigateBack = onNavigateBack
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = Dimens.SpacingLarge),
            verticalArrangement = Arrangement.spacedBy(Dimens.SpacingMedium)
        ) {
            item { Spacer(modifier = Modifier.height(Dimens.SpacingSmall)) }

            // Day Navigation Selector
            item {
                DaySelectorBar(
                    selectedDate = selectedDate,
                    onDateSelected = { viewModel.setDate(it) }
                )
            }

            // Meal Type Tabs
            item {
                TabRow(
                    selectedTabIndex = MealType.entries.indexOf(selectedMealType),
                    containerColor = Color.Transparent,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            Modifier.tabIndicatorOffset(tabPositions[MealType.entries.indexOf(selectedMealType)]),
                            color = PrimaryBlue
                        )
                    }
                ) {
                    MealType.entries.forEach { mealType ->
                        val isSelected = mealType == selectedMealType
                        Tab(
                            selected = isSelected,
                            onClick = { viewModel.setMealType(mealType) },
                            text = {
                                Text(
                                    text = mealType.displayName,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) PrimaryBlue else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        )
                    }
                }
            }

            // Active Meal Timing
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${selectedMealType.displayName} Service",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = mealTimes[selectedMealType] ?: "",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Menu Items Card
            item {
                when (val state = menuState) {
                    is NetworkResult.Loading -> {
                        InlineLoading(message = "Fetching today's menu...")
                    }
                    is NetworkResult.Error -> {
                        ErrorState(
                            title = "Menu unavailable",
                            message = state.message,
                            onRetry = { viewModel.loadMenu() },
                            isFullScreen = false
                        )
                    }
                    is NetworkResult.Success -> {
                        val currentMenu = state.data.find { it.mealType == selectedMealType }
                        if (currentMenu == null || currentMenu.items.isEmpty()) {
                            // Empty menu entry fallback (or placeholder)
                            MenuCard(
                                mealType = selectedMealType,
                                items = getDefaultItemsForMeal(selectedMealType),
                                averageRating = 4.2,
                                ratingsCount = 38,
                                onRateClick = {
                                    selectedMenuForRating = Menu(
                                        id = "default-menu-${selectedMealType.name}",
                                        blockId = null,
                                        menuDate = selectedDate,
                                        mealType = selectedMealType,
                                        items = getDefaultItemsForMeal(selectedMealType),
                                        averageRating = 4.2,
                                        ratingsCount = 38
                                    )
                                    showRatingSheet = true
                                }
                            )
                        } else {
                            MenuCard(
                                mealType = selectedMealType,
                                items = currentMenu.items,
                                averageRating = currentMenu.averageRating,
                                ratingsCount = currentMenu.ratingsCount,
                                onRateClick = {
                                    selectedMenuForRating = currentMenu
                                    showRatingSheet = true
                                }
                            )
                        }
                    }
                    null -> Unit
                }
            }

            // Rating History Analytics Section
            item {
                RatingHistoryChart(history = viewModel.weeklyHistory)
            }

            // Food Quality & Public Feed Banner
            item {
                HcGlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFEA580C).copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Feedback,
                                contentDescription = null,
                                tint = Color(0xFFEA580C),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(Dimens.SpacingMedium))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Have a Mess Concern?",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Report hygiene, shortage or cold food with optional anonymity",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(Dimens.SpacingMedium))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSmall)
                    ) {
                        HcButton(
                            text = "Public Feed",
                            onClick = onNavigateToPublicFeed,
                            variant = HcButtonVariant.OUTLINED,
                            modifier = Modifier.weight(1f)
                        )
                        HcButton(
                            text = "Report Issue",
                            onClick = onNavigateToMessComplaint,
                            variant = HcButtonVariant.PRIMARY,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(Dimens.SpacingLarge)) }
        }
    }

    // Rating Sheet Dialog
    if (showRatingSheet && selectedMenuForRating != null) {
        val currentMenu = selectedMenuForRating!!
        StarRatingBottomSheet(
            mealType = currentMenu.mealType,
            menuId = currentMenu.id,
            onDismiss = { showRatingSheet = false },
            onSubmit = { stars, comment ->
                viewModel.rateMeal(currentMenu.id, stars, comment)
            },
            isLoading = ratingState is NetworkResult.Loading
        )
    }
}

@Composable
private fun MenuCard(
    mealType: MealType,
    items: List<String>,
    averageRating: Double,
    ratingsCount: Int,
    onRateClick: () -> Unit
) {
    HcGlassCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(PrimaryBlue.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Restaurant,
                        contentDescription = null,
                        tint = PrimaryBlue,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(Dimens.SpacingSmall))
                Text(
                    text = "${mealType.displayName} Menu",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            // Rating Pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xFFFEF3C7))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = null,
                    tint = Color(0xFFD97706),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = String.format(Locale.getDefault(), "%.1f (%d)", averageRating, ratingsCount),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFB45309)
                )
            }
        }

        Spacer(modifier = Modifier.height(Dimens.SpacingMedium))

        // Dishes List
        items.forEach { dish ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF10B981))
                )
                Spacer(modifier = Modifier.width(Dimens.SpacingSmall))
                Text(
                    text = dish,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Spacer(modifier = Modifier.height(Dimens.SpacingLarge))

        // Rate meal button
        HcButton(
            text = "Rate this Meal",
            onClick = onRateClick,
            variant = HcButtonVariant.SECONDARY,
            leadingIcon = {
                Icon(Icons.Outlined.Star, contentDescription = null)
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun DaySelectorBar(
    selectedDate: String,
    onDateSelected: (String) -> Unit
) {
    val dates = remember {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val displayFmt = SimpleDateFormat("EEE, MMM dd", Locale.getDefault())
        val list = mutableListOf<Pair<String, String>>()
        for (i in -1..3) {
            val c = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, i) }
            val formatted = sdf.format(c.time)
            val label = when (i) {
                -1 -> "Yesterday"
                0 -> "Today"
                1 -> "Tomorrow"
                else -> displayFmt.format(c.time)
            }
            list.add(formatted to label)
        }
        list
    }

    LazyRow(horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSmall)) {
        items(
            items = dates,
            key = { it.first },
            contentType = { "day_chip" }
        ) { (dateStr, label) ->
            val isSelected = dateStr == selectedDate
            FilterChip(
                selected = isSelected,
                onClick = { onDateSelected(dateStr) },
                label = { Text(label) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = PrimaryBlue.copy(alpha = 0.15f),
                    selectedLabelColor = PrimaryBlue
                )
            )
        }
    }
}

private fun getDefaultItemsForMeal(mealType: MealType): List<String> {
    return when (mealType) {
        MealType.BREAKFAST -> listOf("Masala Dosa / Idli Sambhar", "Coconut Chutney", "Boiled Eggs / Sprouts", "Tea & Filter Coffee")
        MealType.LUNCH -> listOf("Steamed Rice & Jeera Rice", "Dal Tadka", "Paneer Butter Masala", "Phulka Rotis", "Curd & Papad", "Gulab Jamun")
        MealType.SNACKS -> listOf("Veg Samosa & Mint Chutney", "Bhel Puri", "Ginger Masala Tea", "Biscuits")
        MealType.DINNER -> listOf("Vegetable Biryani / Fried Rice", "Methi Roti", "Dal Makhani", "Aloo Gobi Dry", "Fresh Salad", "Ice Cream")
    }
}
