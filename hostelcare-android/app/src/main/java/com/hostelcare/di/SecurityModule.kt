package com.hostelcare.di

import android.content.Context
import com.hostelcare.data.local.preferences.SecureTokenStore
import com.hostelcare.data.local.preferences.TokenStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object SecurityModule {

    @Provides
    @Singleton
    fun provideTokenStore(
        @ApplicationContext context: Context
    ): TokenStore {
        return SecureTokenStore(context)
    }
}
