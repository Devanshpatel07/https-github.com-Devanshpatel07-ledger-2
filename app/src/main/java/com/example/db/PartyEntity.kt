package com.example.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "parties")
data class PartyEntity(
    @PrimaryKey val id: String,
    val name: String,
    val mobileNumber: String,
    val address: String,
    val notes: String,
    val createdAt: Long,
    val updatedAt: Long
)
