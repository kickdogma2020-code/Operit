package com.ai.assistance.operit.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.ai.assistance.operit.data.model.AvaLearningRuleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AvaLearningRuleDao {
    @Query("SELECT * FROM ava_learning_rules ORDER BY hitCount DESC, updatedAt DESC")
    fun getAllRules(): Flow<List<AvaLearningRuleEntity>>

    @Query("SELECT * FROM ava_learning_rules ORDER BY hitCount DESC, updatedAt DESC LIMIT :limit")
    suspend fun getTopRules(limit: Int = 20): List<AvaLearningRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRule(rule: AvaLearningRuleEntity)

    @Query("UPDATE ava_learning_rules SET hitCount = hitCount + 1, updatedAt = :now WHERE id = :id")
    suspend fun incrementHit(id: String, now: Long = System.currentTimeMillis())

    @Query("DELETE FROM ava_learning_rules WHERE id = :id")
    suspend fun deleteRule(id: String)
}
