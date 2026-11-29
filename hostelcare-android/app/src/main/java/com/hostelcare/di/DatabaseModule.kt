package com.hostelcare.di

import android.content.Context
import androidx.room.Room
import com.hostelcare.data.local.db.HostelCareDatabase
import com.hostelcare.data.local.db.dao.ComplaintDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideHostelCareDatabase(
        @ApplicationContext context: Context
    ): HostelCareDatabase {
        return Room.databaseBuilder(
            context,
            HostelCareDatabase::class.java,
            "hostelcare_local.db"
        )
            .fallbackToDestructiveMigration()
            .build()
    }

    @Provides
    @Singleton
    fun provideComplaintDao(database: HostelCareDatabase): ComplaintDao {
        return database.complaintDao()
    }
}
