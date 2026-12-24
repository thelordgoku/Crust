package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM task_history ORDER BY createdAtMs DESC LIMIT 100")
    fun observeAll(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM task_history ORDER BY createdAtMs DESC LIMIT 3")
    fun observeRecent(): Flow<List<TaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: TaskEntity)

    @Query("DELETE FROM task_history WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM task_history")
    suspend fun clearAll()
}
