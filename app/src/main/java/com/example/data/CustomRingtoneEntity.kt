package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "custom_ringtones")
data class CustomRingtoneEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val displayName: String,
    val localFilePath: String,
    val durationMs: Long = 0L,
    val addedAt: Long = System.currentTimeMillis()
)
