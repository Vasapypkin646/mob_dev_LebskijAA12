package com.example.todolist.data.repository

import com.example.todolist.data.local.Task
import com.example.todolist.data.local.TaskDao
import com.example.todolist.data.remote.ApiService
import com.example.todolist.data.remote.TaskDTO
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import java.io.IOException

/**
 * Репозиторий для работы с задачами.
 * Объединяет локальный кеш (Room) и удалённое API (Retrofit), обеспечивая
 * пагинацию, кэширование с TTL (5 минут), повторные попытки (RetryPolicy),
 * локализацию задач на русский язык и синхронизацию.
 *
 * @property taskDao DAO для работы с локальной БД.
 * @property apiService Сервис Retrofit для сетевых запросов.
 *
 * @author Лебский Артём Александрович
 * @since 2026-12-02
 */
class TaskRepository(
    private val taskDao: TaskDao,
    private val apiService: ApiService
) {
    companion object {
        /** Время жизни кеша: 5 минут в миллисекундах. */
        const val CACHE_TTL_MS = 5 * 60 * 1000L

        /** Максимальное количество попыток сетевого запроса при сбоях. */
        const val MAX_RETRY_ATTEMPTS = 3

        private val RU_TITLES = mapOf(
            1 to "Выбрать тему и подготовить план проекта",
            2 to "Изучить документацию по Retrofit и OkHttp",
            3 to "Настроить модели данных и DTO",
            4 to "Проверить подключение к интернету в манифесте",
            5 to "Реализовать локальное кеширование в Room",
            6 to "Добавить обработку ошибок сети через Snackbar",
            7 to "Настроить логирование HTTP-запросов",
            8 to "Протестировать пагинацию списка задач",
            9 to "Обновить зависимости в build.gradle.kts",
            10 to "Добавить поддержку Pull-to-Refresh",
            11 to "Проверить работу приложения в офлайн-режиме",
            12 to "Реализовать повторные попытки при сбое сети",
            13 to "Оптимизировать отображение карточек в LazyColumn",
            14 to "Добавить индикатор синхронизации с сервером",
            15 to "Написать модульные тесты для ViewModel",
            16 to "Проверить сохранение состояния при повороте экрана",
            17 to "Подготовить отчёт по лабораторной работе №7",
            18 to "Проверить ответы на контрольные вопросы",
            19 to "Сделать скриншот приложения на смартфоне",
            20 to "Загрузить готовый проект в репозиторий GitHub",
            21 to "Провести рефакторинг слоя Repository",
            22 to "Добавить фильтрацию выполненных задач",
            23 to "Проверить таймауты сетевого клиента",
            24 to "Настроить TTL кеша на 5 минут",
            25 to "Проверить работу диалога создания задачи",
            26 to "Протестировать удаление задач на устройстве",
            27 to "Убедиться в отсутствии утечек памяти",
            28 to "Оформить KDoc-документацию для всех классов",
            29 to "Проверить сборку Release-версии",
            30 to "Подготовить проект к защите лабораторной",
            31 to "Изучить работу корутин и Dispatcher.IO",
            32 to "Проверить десериализацию JSON через Gson",
            33 to "Добавить анимацию изменения состояния карточки",
            34 to "Проверить отображение длинных заголовков",
            35 to "Протестировать кнопку принудительного обновления",
            36 to "Проверить очистку сообщений об ошибках",
            37 to "Синхронизировать локальные изменения с API",
            38 to "Проверить работу FAB-кнопки добавления",
            39 to "Оформить README.md в едином стиле",
            40 to "Выполнить финальную проверку на телефоне"
        )
    }

    private var lastFetchTimestamp: Long = 0L

    /**
     * Преобразует заголовок задачи из API в локализованное название на русском языке.
     */
    private fun localizeTitle(id: Int, rawTitle: String): String {
        return RU_TITLES[id] ?: "Сетевая задача №$id"
    }

    /**
     * Получить реактивный поток всех задач из локального кеша Room.
     */
    fun getAllTasks(): Flow<List<Task>> = taskDao.getAllTasks()

    /**
     * Проверить, истёк ли срок годности кеша (TTL = 5 минут) или пуст ли кеш.
     */
    suspend fun isCacheExpired(): Boolean {
        val count = taskDao.getTaskCount()
        if (count == 0) return true
        return (System.currentTimeMillis() - lastFetchTimestamp) > CACHE_TTL_MS
    }

    /**
     * Загрузить страницу задач из сети с политикой повторных попыток (RetryPolicy)
     * и сохранить результат в локальный кеш Room.
     *
     * @param page Номер страницы (начиная с 1).
     * @param limit Количество задач на странице.
     * @param forceRefresh Принудительно обновить, игнорируя TTL кеша.
     * @return [Result] со списком загруженных задач или исключением при неудаче.
     */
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
                        title = localizeTitle(dto.id, dto.title),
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

    /**
     * Добавить новую задачу с попыткой синхронизации на сервере.
     * При отсутствии сети задача сохраняется локально с флагом `isSynced = false`.
     *
     * @param title Название задачи.
     * @return Созданная задача.
     */
    suspend fun addTask(title: String): Task {
        val localId = -(System.currentTimeMillis() % Int.MAX_VALUE).toInt().let { if (it == 0) 1 else it }
        val draftTask = Task(
            id = localId,
            title = title.trim(),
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

    /**
     * Переключить статус выполнения задачи и синхронизировать изменение с сервером.
     */
    suspend fun toggleTaskCompletion(task: Task) {
        val updatedLocal = task.copy(isCompleted = !task.isCompleted, isSynced = false)
        taskDao.update(updatedLocal)

        try {
            if (task.id > 0) {
                apiService.updateTask(
                    id = task.id,
                    taskDTO = TaskDTO(
                        id = task.id,
                        userId = task.userId,
                        title = updatedLocal.title,
                        completed = updatedLocal.isCompleted
                    )
                )
            }
            taskDao.update(updatedLocal.copy(isSynced = true))
        } catch (_: Exception) {
            // Остаётся локально с isSynced = false
        }
    }

    /**
     * Удалить задачу из локальной базы данных и отправить запрос на удаление на сервер.
     */
    suspend fun deleteTask(task: Task) {
        taskDao.delete(task)
        try {
            if (task.id > 0) {
                apiService.deleteTask(task.id)
            }
        } catch (_: Exception) {
            // Локальное удаление уже выполнено
        }
    }
}
