package edu.iau.cshj.csc402.lab8

import kotlinx.coroutines.flow.Flow

class TaskRepository(
    private val taskDao: TaskDao
) {

    fun getAllTasks(): Flow<List<TaskEntity>> {
        return taskDao.getAllTasks()
    }

    suspend fun insertTask(task: TaskEntity) {
        taskDao.insertTask(task)
    }

    suspend fun updateTask(task: TaskEntity) {
        taskDao.updateTask(task)
    }

    suspend fun deleteTask(taskId: Int) {
        taskDao.deleteTask(taskId)
    }

    suspend fun addInitialTasksIfEmpty() {
        if (taskDao.getTaskCount() == 0) {
            taskDao.insertTask(
                TaskEntity(title = "Read Chapter 11", course = "Mobile Apps")
            )
            taskDao.insertTask(
                TaskEntity(title = "Lab 8 report", course = "Mobile Apps")
            )
            taskDao.insertTask(
                TaskEntity(title = "Revise SQL joins", course = "Databases")
            )
        }
    }
}