package com.hostelcare.data.remote.dto

import com.google.gson.annotations.SerializedName
import java.util.Date

data class MenuDto(
    @SerializedName("id") val id: String,
    @SerializedName("blockId") val blockId: String? = null,
    @SerializedName("menuDate") val menuDate: String,
    @SerializedName("mealType") val mealType: String,
    @SerializedName("items") val items: List<String>,
    @SerializedName("averageRating") val averageRating: Double = 0.0,
    @SerializedName("ratingsCount") val ratingsCount: Int = 0,
    @SerializedName("userRating") val userRating: Int? = null
)

data class RateMealRequest(
    @SerializedName("rating") val rating: Int,
    @SerializedName("comment") val comment: String? = null
)

data class CreateMessComplaintRequest(
    @SerializedName("category") val category: String,
    @SerializedName("title") val title: String,
    @SerializedName("description") val description: String,
    @SerializedName("isAnonymous") val isAnonymous: Boolean = false,
    @SerializedName("priority") val priority: String = "MEDIUM",
    @SerializedName("subcategory") val subcategory: String? = null
)

data class AggregatedRatingsDto(
    @SerializedName("menuId") val menuId: String,
    @SerializedName("averageRating") val averageRating: Double,
    @SerializedName("totalRatings") val totalRatings: Int,
    @SerializedName("distribution") val distribution: Map<String, Int>? = null,
    @SerializedName("recentRatings") val recentRatings: List<RecentRatingDto>? = null
)

data class RecentRatingDto(
    @SerializedName("id") val id: String,
    @SerializedName("rating") val rating: Int,
    @SerializedName("comment") val comment: String?,
    @SerializedName("createdAt") val createdAt: Date
)

data class UpvoteResponseDto(
    @SerializedName("complaintId") val complaintId: String,
    @SerializedName("upvotesCount") val upvotesCount: Int,
    @SerializedName("upvoted") val upvoted: Boolean
)

data class CreateMenuRequest(
    @SerializedName("menuDate") val menuDate: String,
    @SerializedName("mealType") val mealType: String,
    @SerializedName("items") val items: List<String>,
    @SerializedName("blockId") val blockId: String? = null
)

data class UpdateMenuRequest(
    @SerializedName("items") val items: List<String>
)
