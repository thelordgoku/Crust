package com.example.data

import kotlinx.coroutines.flow.Flow

class TaskRepository(private val taskDao: TaskDao) {
    val allTasks: Flow<List<TaskEntity>> = taskDao.observeAll()
    val recentTasks: Flow<List<TaskEntity>> = taskDao.observeRecent()

    suspend fun recordTask(task: TaskEntity) = taskDao.insert(task)

    suspend fun deleteTask(id: String) = taskDao.deleteById(id)

    suspend fun clearHistory() = taskDao.clearAll()
}
