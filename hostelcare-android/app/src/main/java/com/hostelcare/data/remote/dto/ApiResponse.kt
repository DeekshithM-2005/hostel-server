package com.hostelcare.data.remote.dto

import com.google.gson.annotations.SerializedName

data class ApiResponse<T>(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String? = null,
    @SerializedName("data") val data: T? = null,
    @SerializedName("meta") val meta: ApiMetaDto? = null,
    @SerializedName("error") val error: String? = null,
    @SerializedName("errors") val errors: List<ApiValidationError>? = null
)

data class ApiMetaDto(
    @SerializedName("page") val page: Int = 1,
    @SerializedName("limit") val limit: Int = 20,
    @SerializedName("total") val total: Int = 0,
    @SerializedName("totalPages") val totalPages: Int = 1,
    @SerializedName("unreadCount") val unreadCount: Int? = null
)

data class ApiValidationError(
    @SerializedName("field") val field: String?,
    @SerializedName("message") val message: String
)
