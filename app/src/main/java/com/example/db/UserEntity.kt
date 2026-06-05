package com.example.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String,
    val username: String,
    val name: String,
    val email: String,
    val phone: String,
    val passwordHash: String,
    val avatarUrl: String, 
    val jwtToken: String, 
    val createdAt: Long
)
