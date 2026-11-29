package com.hostelcare.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.hostelcare.data.local.db.dao.ComplaintDao
import com.hostelcare.data.local.db.entity.ComplaintEntity

@Database(
    entities = [
        ComplaintEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class HostelCareDatabase : RoomDatabase() {
    abstract fun complaintDao(): ComplaintDao
}
