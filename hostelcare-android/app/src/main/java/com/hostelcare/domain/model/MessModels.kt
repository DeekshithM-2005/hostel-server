package com.hostelcare.domain.model

import java.util.Date

data class Menu(
    val id: String,
    val blockId: String?,
    val menuDate: String, // YYYY-MM-DD
    val mealType: MealType,
    val items: List<String>,
    val averageRating: Double = 0.0,
    val ratingsCount: Int = 0,
    val userRating: Int? = null
)

data class MealRating(
    val id: String,
    val menuId: String,
    val userId: String,
    val rating: Int,
    val comment: String?,
    val createdAt: Date = Date()
)

data class AggregatedRatings(
    val menuId: String,
    val averageRating: Double,
    val totalRatings: Int,
    val starDistribution: Map<Int, Int>, // 1..5 -> count
    val recentComments: List<MealRatingComment> = emptyList()
)

data class MealRatingComment(
    val id: String,
    val rating: Int,
    val comment: String,
    val createdAt: Date
)

data class DailyRatingHistory(
    val date: String, // e.g. "Mon", "Tue" or "2026-11-20"
    val averageRating: Float,
    val breakfastRating: Float = 0f,
    val lunchRating: Float = 0f,
    val snacksRating: Float = 0f,
    val dinnerRating: Float = 0f
)
