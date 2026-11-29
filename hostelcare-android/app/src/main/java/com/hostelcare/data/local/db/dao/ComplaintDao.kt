package com.hostelcare.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.hostelcare.data.local.db.entity.ComplaintEntity
import com.hostelcare.domain.model.ComplaintStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface ComplaintDao {

    @Query("SELECT * FROM complaints ORDER BY createdAt DESC")
    fun getAllComplaints(): Flow<List<ComplaintEntity>>

    @Query("SELECT * FROM complaints WHERE status = :status ORDER BY createdAt DESC")
    fun getComplaintsByStatus(status: ComplaintStatus): Flow<List<ComplaintEntity>>

    @Query("SELECT * FROM complaints WHERE id = :id")
    fun getComplaintById(id: String): Flow<ComplaintEntity?>

    @Query("SELECT * FROM complaints WHERE id = :id")
    suspend fun getComplaintByIdSync(id: String): ComplaintEntity?

    @Query("SELECT * FROM complaints WHERE studentId = :studentId ORDER BY createdAt DESC")
    fun getComplaintsByStudent(studentId: String): Flow<List<ComplaintEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComplaints(complaints: List<ComplaintEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComplaint(complaint: ComplaintEntity)

    @Update
    suspend fun updateComplaint(complaint: ComplaintEntity)

    @Query("DELETE FROM complaints WHERE id = :id")
    suspend fun deleteComplaintById(id: String)

    @Query("DELETE FROM complaints")
    suspend fun clearAll()
}
