package com.example.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ScanHistoryDao {

    @Query("SELECT * FROM scan_history ORDER BY timestamp DESC")
    fun getAllScanHistoryFlow(): Flow<List<ScanHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScanHistory(scanHistory: ScanHistoryEntity)

    @Delete
    suspend fun deleteScanHistory(scanHistory: ScanHistoryEntity)

    @Query("DELETE FROM scan_history WHERE id = :id")
    suspend fun deleteScanHistoryById(id: String)

    @Query("DELETE FROM scan_history")
    suspend fun clearAllScanHistory()

    @Query("SELECT * FROM scan_history WHERE status = 'Offline Pending'")
    suspend fun getPendingOfflineScans(): List<ScanHistoryEntity>
}
