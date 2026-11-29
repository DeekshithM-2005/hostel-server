package com.hostelcare.domain.model

data class User(
    val id: String,
    val email: String,
    val name: String,
    val role: Role,
    val hostelId: String? = null,
    val blockId: String? = null,
    val roomNumber: String? = null,
    val phone: String? = null,
    val isVerified: Boolean = false
)
