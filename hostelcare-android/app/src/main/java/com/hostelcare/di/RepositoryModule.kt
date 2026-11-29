package com.hostelcare.di

import com.hostelcare.data.repository.AuthRepositoryImpl
import com.hostelcare.data.repository.ComplaintRepositoryImpl
import com.hostelcare.data.repository.MessRepositoryImpl
import com.hostelcare.domain.repository.AuthRepository
import com.hostelcare.domain.repository.ComplaintRepository
import com.hostelcare.domain.repository.MessRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(
        authRepositoryImpl: AuthRepositoryImpl
    ): AuthRepository

    @Binds
    @Singleton
    abstract fun bindComplaintRepository(
        complaintRepositoryImpl: ComplaintRepositoryImpl
    ): ComplaintRepository

    @Binds
    @Singleton
    abstract fun bindMessRepository(
        messRepositoryImpl: MessRepositoryImpl
    ): MessRepository

    @Binds
    @Singleton
    abstract fun bindNotificationRepository(
        notificationRepositoryImpl: com.hostelcare.data.repository.NotificationRepositoryImpl
    ): com.hostelcare.domain.repository.NotificationRepository

    @Binds
    @Singleton
    abstract fun bindUserRepository(
        userRepositoryImpl: com.hostelcare.data.repository.UserRepositoryImpl
    ): com.hostelcare.domain.repository.UserRepository

    @Binds
    @Singleton
    abstract fun bindAdminRepository(
        adminRepositoryImpl: com.hostelcare.data.repository.AdminRepositoryImpl
    ): com.hostelcare.domain.repository.AdminRepository

    @Binds
    @Singleton
    abstract fun bindHostelRepository(
        hostelRepositoryImpl: com.hostelcare.data.repository.HostelRepositoryImpl
    ): com.hostelcare.domain.repository.HostelRepository
}
