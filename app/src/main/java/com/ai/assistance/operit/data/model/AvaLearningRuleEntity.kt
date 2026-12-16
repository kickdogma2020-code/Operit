package com.ai.assistance.operit.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "ava_learning_rules")
data class AvaLearningRuleEntity(
    @PrimaryKey val id: String,
    val situation: String,
    val correctAction: String,
    val ruleType: String = "correction", // correction | preference | route
    val hitCount: Int = 1,
    val updatedAt: Long = System.currentTimeMillis()
)
