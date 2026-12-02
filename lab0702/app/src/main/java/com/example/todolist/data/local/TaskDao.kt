package com.example.todolist.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * DAO (Data Access Object) для работы с локальным кешем задач в Room.
 *
 * @author Лебский Артём Александрович
 * @since 2026-12-02
 */
@Dao
interface TaskDao {

    /**
     * Добавить или заменить задачу в локальной базе данных.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: Task): Long

    /**
     * Сохранить список задач в базу данных (пакетная вставка с заменой при конфликте).
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tasks: List<Task>)

    /**
     * Обновить существующую задачу.
     */
    @Update
    suspend fun update(task: Task)

    /**
     * Удалить задачу из базы данных.
     */
    @Delete
    suspend fun delete(task: Task)

    /**
     * Очистить всю таблицу задач.
     */
    @Query("DELETE FROM tasks")
    suspend fun deleteAll()

    /**
     * Получить все задачи в виде реактивного потока [Flow], отсортированные по ID/дате.
     */
    @Query("SELECT * FROM tasks ORDER BY createdAt DESC, id ASC")
    fun getAllTasks(): Flow<List<Task>>

    /**
     * Получить количество задач в локальном кеше.
     */
    @Query("SELECT COUNT(*) FROM tasks")
    suspend fun getTaskCount(): Int

    /**
     * Получить задачи с указанным статусом выполнения.
     */
    @Query("SELECT * FROM tasks WHERE isCompleted = :isCompleted ORDER BY createdAt DESC")
    fun getTasksByStatus(isCompleted: Boolean): Flow<List<Task>>
}
