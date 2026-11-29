package com.hostelcare.data.repository

import com.hostelcare.data.remote.NetworkResult
import com.hostelcare.data.remote.api.UserApi
import com.hostelcare.data.remote.dto.UpdateProfileRequest
import com.hostelcare.domain.model.StaffMember
import com.hostelcare.domain.model.UserProfile
import com.hostelcare.domain.repository.UserRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserRepositoryImpl @Inject constructor(
    private val api: UserApi
) : UserRepository {

    override suspend fun getProfile(): NetworkResult<UserProfile> {
        return try {
            val response = api.getProfile()
            if (response.isSuccessful && response.body()?.data != null) {
                NetworkResult.Success(response.body()!!.data!!.toDomain())
            } else {
                NetworkResult.Error(response.body()?.message ?: "Failed to load user profile")
            }
        } catch (e: Exception) {
            NetworkResult.Error(e.localizedMessage ?: "Failed to load user profile", cause = e)
        }
    }

    override suspend fun updateProfile(
        firstName: String?,
        lastName: String?,
        phone: String?
    ): NetworkResult<UserProfile> {
        return try {
            val request = UpdateProfileRequest(
                firstName = firstName,
                lastName = lastName,
                phone = phone
            )
            val response = api.updateProfile(request)
            if (response.isSuccessful && response.body()?.data != null) {
                NetworkResult.Success(response.body()!!.data!!.toDomain())
            } else {
                NetworkResult.Error(response.body()?.message ?: "Failed to update profile")
            }
        } catch (e: Exception) {
            NetworkResult.Error(e.localizedMessage ?: "Failed to update profile", cause = e)
        }
    }

    override suspend fun getStaff(): NetworkResult<List<StaffMember>> {
        return try {
            val response = api.getStaff()
            if (response.isSuccessful && response.body()?.data != null) {
                val staff = response.body()!!.data!!.map { it.toDomain() }
                NetworkResult.Success(staff)
            } else {
                NetworkResult.Error(response.body()?.message ?: "Failed to load staff list")
            }
        } catch (e: Exception) {
            NetworkResult.Error(e.localizedMessage ?: "Failed to load staff list", cause = e)
        }
    }
}
