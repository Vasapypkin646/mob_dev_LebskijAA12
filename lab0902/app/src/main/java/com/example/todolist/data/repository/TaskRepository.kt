package com.example.todolist.data.repository

import com.example.todolist.data.local.Task
import com.example.todolist.data.local.TaskDao
import com.example.todolist.data.remote.ApiService
import com.example.todolist.data.remote.TaskDTO
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import java.io.IOException

/**
 * Единый репозиторий итогового проекта «Список задач».
 * Объединяет локальный кеш Room и удалённый API Retrofit, обеспечивая
 * кеширование с TTL, RetryPolicy, пагинацию и синхронизацию CRUD-операций.
 *
 * @property taskDao DAO для работы с локальной БД.
 * @property apiService Сервис Retrofit для сетевых запросов.
 *
 * @author Лебский Артём Александрович
 * @since 2026-12-15
 */
class TaskRepository(
    private val taskDao: TaskDao,
    private val apiService: ApiService
) {
    companion object {
        const val CACHE_TTL_MS = 5 * 60 * 1000L
        const val MAX_RETRY_ATTEMPTS = 3

        private val RU_TITLES = mapOf(
            1 to "Подготовить архитектуру MVVM + Clean",
            2 to "Реализовать локальное хранилище Room",
            3 to "Подключить сетевой клиент Retrofit",
            4 to "Настроить многоэкранную навигацию Compose",
            5 to "Реализовать поиск и фильтрацию по категориям",
            6 to "Добавить обработку ошибок сети через Snackbar",
            7 to "Настроить логирование HTTP-запросов",
            8 to "Протестировать пагинацию списка задач",
            9 to "Обновить зависимости и KSP в Gradle",
            10 to "Добавить поддержку Pull-to-Refresh",
            11 to "Проверить работу приложения в офлайн-режиме",
            12 to "Реализовать повторные попытки при сбое сети",
            13 to "Оптимизировать карточки задач в LazyColumn",
            14 to "Добавить индикатор синхронизации с сервером",
            15 to "Написать модульные тесты для ViewModel",
            16 to "Проверить сохранение состояния при повороте",
            17 to "Подготовить отчёт REPORT.md к защите",
            18 to "Подготовить презентацию из 7 слайдов",
            19 to "Сделать демонстрацию на смартфоне",
            20 to "Загрузить итоговый проект на GitHub"
        )

        private val DEFAULT_CATEGORIES = listOf("Учёба", "Работа", "Общие", "Личное")
    }

    private var lastFetchTimestamp: Long = 0L

    private fun localizeTitle(id: Int): String = RU_TITLES[id] ?: "Сетевая задача №$id"

    private fun defaultCategory(id: Int): String = DEFAULT_CATEGORIES[id % DEFAULT_CATEGORIES.size]

    fun getAllTasks(): Flow<List<Task>> = taskDao.getAllTasks()

    fun getTaskById(taskId: Int): Flow<Task?> = taskDao.getTaskById(taskId)

    suspend fun isCacheExpired(): Boolean {
        val count = taskDao.getTaskCount()
        if (count == 0) return true
        return (System.currentTimeMillis() - lastFetchTimestamp) > CACHE_TTL_MS
    }

    suspend fun fetchTasksFromNetwork(
        page: Int = 1,
        limit: Int = 20,
        forceRefresh: Boolean = false
    ): Result<List<Task>> {
        if (!forceRefresh && page == 1 && !isCacheExpired()) {
            return Result.success(emptyList())
        }

        var currentDelay = 500L
        var lastException: Exception? = null

        repeat(MAX_RETRY_ATTEMPTS) { attempt ->
            try {
                val taskDTOs = apiService.getTasks(page = page, limit = limit)
                val baseTime = System.currentTimeMillis()
                val tasks = taskDTOs.mapIndexed { index, dto ->
                    Task(
                        id = dto.id,
                        title = localizeTitle(dto.id),
                        description = "Загружено из удалённого API (JSONPlaceholder, userId=${dto.userId})",
                        category = defaultCategory(dto.id),
                        isCompleted = dto.completed,
                        userId = dto.userId,
                        createdAt = baseTime - (page - 1) * 1000L - index,
                        isSynced = true
                    )
                }

                taskDao.insertAll(tasks)
                lastFetchTimestamp = System.currentTimeMillis()
                return Result.success(tasks)
            } catch (e: IOException) {
                lastException = e
                if (attempt < MAX_RETRY_ATTEMPTS - 1) {
                    delay(currentDelay)
                    currentDelay *= 2
                }
            } catch (e: Exception) {
                return Result.failure(e)
            }
        }

        return Result.failure(lastException ?: IOException("Неизвестная ошибка сети"))
    }

    suspend fun addTask(title: String, description: String = "", category: String = "Общие"): Task {
        val localId = -(System.currentTimeMillis() % Int.MAX_VALUE).toInt().let { if (it == 0) 1 else it }
        val draftTask = Task(
            id = localId,
            title = title.trim(),
            description = description.trim(),
            category = category.ifBlank { "Общие" },
            isCompleted = false,
            userId = 1,
            createdAt = System.currentTimeMillis(),
            isSynced = false
        )
        taskDao.insert(draftTask)

        return try {
            val createdDto = apiService.createTask(
                TaskDTO(title = draftTask.title, completed = false, userId = 1)
            )
            val syncedTask = draftTask.copy(
                id = if (createdDto.id > 0) createdDto.id else draftTask.id,
                isSynced = true
            )
            if (syncedTask.id != draftTask.id) {
                taskDao.delete(draftTask)
            }
            taskDao.insert(syncedTask)
            syncedTask
        } catch (_: Exception) {
            draftTask
        }
    }

    suspend fun updateTask(task: Task) {
        val localUpdated = task.copy(isSynced = false)
        taskDao.update(localUpdated)
        try {
            if (task.id > 0) {
                apiService.updateTask(
                    id = task.id,
                    taskDTO = TaskDTO(
                        id = task.id,
                        userId = task.userId,
                        title = localUpdated.title,
                        completed = localUpdated.isCompleted
                    )
                )
            }
            taskDao.update(localUpdated.copy(isSynced = true))
        } catch (_: Exception) {
            // Остаётся локально с isSynced = false
        }
    }

    suspend fun toggleTaskCompletion(task: Task) {
        updateTask(task.copy(isCompleted = !task.isCompleted))
    }

    suspend fun deleteTask(task: Task) {
        taskDao.delete(task)
        try {
            if (task.id > 0) {
                apiService.deleteTask(task.id)
            }
        } catch (_: Exception) {
            // Локальное удаление выполнено
        }
    }
}
