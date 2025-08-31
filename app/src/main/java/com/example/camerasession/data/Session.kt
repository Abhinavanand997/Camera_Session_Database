package com.example.camerasession.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sessions")
data class Session(
    @PrimaryKey
    val sessionId: String,
    val name: String,
    val age: Int,
    val imageCount: Int,
    val timestamp: Long
)
