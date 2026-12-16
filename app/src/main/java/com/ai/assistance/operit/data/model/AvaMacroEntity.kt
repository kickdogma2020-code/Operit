package com.ai.assistance.operit.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "ava_macros")
data class AvaMacroEntity(
    @PrimaryKey val id: String,
    val name: String,
    val voiceTrigger: String,
    val stepsJson: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val usageCount: Int = 0
)
