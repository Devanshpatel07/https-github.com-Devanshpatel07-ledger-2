package com.example.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "scan_history")
data class ScanHistoryEntity(
    @PrimaryKey val id: String,
    val filePath: String, // local path to file or URI
    val timestamp: Long,
    val status: String, // "Success", "Failed", "Offline Pending"
    val title: String, // e.g. "Starbucks Bill", "Page 1 of Book"
    @ColumnInfo(name = "extracted_data") val extractedDataJson: String, // json representing extracted entries
    val isNotebook: Boolean = false,
    val language: String = "en"
)
