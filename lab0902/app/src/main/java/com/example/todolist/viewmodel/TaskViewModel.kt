package com.example.todolist.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.todolist.data.local.Task
import com.example.todolist.data.repository.TaskRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/**
 * ViewModel итогового проекта «Список задач».
 * Объединяет локальный кеш Room, сетевую загрузку Retrofit, поиск,
 * фильтрацию по категориям, пагинацию и редактирование задач.
 *
 * @property repository Репозиторий задач.
 *
 * @author Лебский Артём Александрович
 * @since 2026-12-15
 */
class TaskViewModel(
    private val repository: TaskRepository
) : ViewModel() {

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _isLoadingMore = MutableStateFlow(false)
    val isLoadingMore: StateFlow<Boolean> = _isLoadingMore.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("Все")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _allTasks = repository.getAllTasks()

    val tasks: StateFlow<List<Task>> = combine(
        _allTasks,
        _searchQuery,
        _selectedCategory
    ) { all, query, category ->
        all.filter { task ->
            (category == "Все" || task.category.equals(category, ignoreCase = true)) &&
                    (query.isBlank() || task.title.contains(query, ignoreCase = true))
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private var currentPage = 1
    private val pageSize = 20
    private var hasMorePages = true

    init {
        loadTasks()
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setCategory(category: String) {
        _selectedCategory.value = category
    }

    fun getTaskById(taskId: Int): Flow<Task?> = repository.getTaskById(taskId)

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
                _errorMessage.value = "Не удалось загрузить задачи из сети: ${error.localizedMessage ?: "ошибка сети"}"
            }
            _isLoading.value = false
        }
    }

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
                if (loaded.isEmpty()) hasMorePages = false else currentPage = nextPage
            }.onFailure { error ->
                _errorMessage.value = "Ошибка подгрузки: ${error.localizedMessage ?: "ошибка сети"}"
            }
            _isLoadingMore.value = false
        }
    }

    fun addTask(title: String, description: String = "", category: String = "Общие") {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addTask(title, description, category)
        }
    }

    fun updateTask(task: Task) {
        viewModelScope.launch {
            repository.updateTask(task)
        }
    }

    fun toggleTaskCompletion(task: Task) {
        viewModelScope.launch {
            repository.toggleTaskCompletion(task)
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            repository.deleteTask(task)
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }
}
