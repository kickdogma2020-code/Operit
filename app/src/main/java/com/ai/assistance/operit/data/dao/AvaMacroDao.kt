package com.ai.assistance.operit.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.ai.assistance.operit.data.model.AvaMacroEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AvaMacroDao {
    @Query("SELECT * FROM ava_macros ORDER BY updatedAt DESC")
    fun getAllMacros(): Flow<List<AvaMacroEntity>>

    @Query("SELECT * FROM ava_macros ORDER BY updatedAt DESC")
    suspend fun getAllMacrosOnce(): List<AvaMacroEntity>

    @Query("SELECT * FROM ava_macros WHERE id = :id LIMIT 1")
    suspend fun getMacroById(id: String): AvaMacroEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMacro(macro: AvaMacroEntity)

    @Query("DELETE FROM ava_macros WHERE id = :id")
    suspend fun deleteMacro(id: String)

    @Query("UPDATE ava_macros SET usageCount = usageCount + 1, updatedAt = :now WHERE id = :id")
    suspend fun incrementUsage(id: String, now: Long = System.currentTimeMillis())
}
