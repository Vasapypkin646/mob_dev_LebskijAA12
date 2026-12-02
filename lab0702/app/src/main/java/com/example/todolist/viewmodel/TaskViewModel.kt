package com.example.todolist.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.todolist.data.local.Task
import com.example.todolist.data.repository.TaskRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel для экрана списка задач с поддержкой загрузки из сети,
 * локального кеширования (Room), пагинации, обработки ошибок и синхронизации.
 *
 * @property repository Репозиторий для работы с локальными и удалёнными данными.
 *
 * @author Лебский Артём Александрович
 * @since 2026-12-02
 */
class TaskViewModel(
    private val repository: TaskRepository
) : ViewModel() {

    private val _tasks = MutableStateFlow<List<Task>>(emptyList())
    val tasks: StateFlow<List<Task>> = _tasks.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _isLoadingMore = MutableStateFlow(false)
    val isLoadingMore: StateFlow<Boolean> = _isLoadingMore.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private var currentPage = 1
    private val pageSize = 20
    private var hasMorePages = true

    init {
        // Реактивная подписка на локальный кеш Room
        viewModelScope.launch {
            repository.getAllTasks().collect { taskList ->
                _tasks.value = taskList
            }
        }
        loadTasks()
    }

    /**
     * Загрузить задачи: мгновенно показывает кеш из Room и при необходимости
     * обновляет данные из сети.
     */
    fun loadTasks() {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            currentPage = 1
            hasMorePages = true

            val result = repository.fetchTasksFromNetwork(
                page = currentPage,
                limit = pageSize,
                forceRefresh = false
            )
            result.onFailure { error ->
                _errorMessage.value = "Не удалось загрузить задачи из сети: ${error.localizedMessage ?: "проверьте подключение"}"
            }
            _isLoading.value = false
        }
    }

    /**
     * Принудительно обновить задачи из удалённого API (Pull-to-Refresh или кнопка «Обновить»).
     */
    fun refresh() {
        viewModelScope.launch {
            _isRefreshing.value = true
            _errorMessage.value = null
            currentPage = 1
            hasMorePages = true

            val result = repository.fetchTasksFromNetwork(
                page = 1,
                limit = pageSize,
                forceRefresh = true
            )
            result.onFailure { error ->
                _errorMessage.value = "Ошибка обновления: ${error.localizedMessage ?: "нет связи с сервером"}"
            }
            _isRefreshing.value = false
        }
    }

    /**
     * Загрузить следующую страницу задач (пагинация).
     */
    fun loadMore() {
        if (_isLoadingMore.value || _isLoading.value || !hasMorePages) return

        viewModelScope.launch {
            _isLoadingMore.value = true
            val nextPage = currentPage + 1
            val result = repository.fetchTasksFromNetwork(
                page = nextPage,
                limit = pageSize,
                forceRefresh = true
            )
            result.onSuccess { loaded ->
                if (loaded.isEmpty()) {
                    hasMorePages = false
                } else {
                    currentPage = nextPage
                }
            }.onFailure { error ->
                _errorMessage.value = "Ошибка подгрузки страницы: ${error.localizedMessage ?: "ошибка сети"}"
            }
            _isLoadingMore.value = false
        }
    }

    /**
     * Добавить новую задачу локально и синхронизировать её с сервером.
     *
     * @param title Название задачи.
     */
    fun addTask(title: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addTask(title)
        }
    }

    /**
     * Переключить статус выполнения задачи и синхронизировать с сервером.
     *
     * @param task Задача для обновления.
     */
    fun toggleTaskCompletion(task: Task) {
        viewModelScope.launch {
            repository.toggleTaskCompletion(task)
        }
    }

    /**
     * Удалить задачу локально и с сервера.
     *
     * @param task Задача для удаления.
     */
    fun deleteTask(task: Task) {
        viewModelScope.launch {
            repository.deleteTask(task)
        }
    }

    /**
     * Сбросить текущее сообщение об ошибке после отображения Snackbar.
     */
    fun clearError() {
        _errorMessage.value = null
    }
}
