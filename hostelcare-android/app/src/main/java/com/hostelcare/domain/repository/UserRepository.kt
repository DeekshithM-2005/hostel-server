package com.hostelcare.domain.repository

import com.hostelcare.data.remote.NetworkResult
import com.hostelcare.domain.model.StaffMember
import com.hostelcare.domain.model.UserProfile

interface UserRepository {
    suspend fun getProfile(): NetworkResult<UserProfile>
    suspend fun updateProfile(
        firstName: String? = null,
        lastName: String? = null,
        phone: String? = null
    ): NetworkResult<UserProfile>
    suspend fun getStaff(): NetworkResult<List<StaffMember>>
}
