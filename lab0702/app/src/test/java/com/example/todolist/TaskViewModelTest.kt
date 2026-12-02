package com.example.todolist

import com.example.todolist.data.local.Task
import com.example.todolist.data.local.TaskDao
import com.example.todolist.data.remote.ApiService
import com.example.todolist.data.remote.TaskDTO
import com.example.todolist.data.repository.TaskRepository
import com.example.todolist.viewmodel.TaskViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.io.IOException

class FakeTaskDao : TaskDao {
    private val tasks = mutableListOf<Task>()
    private val flow = MutableStateFlow<List<Task>>(emptyList())

    private fun emit() {
        flow.value = tasks.toList()
    }

    override suspend fun insert(task: Task): Long {
        tasks.removeAll { it.id == task.id }
        tasks.add(task)
        emit()
        return task.id.toLong()
    }

    override suspend fun insertAll(tasks: List<Task>) {
        tasks.forEach { newTask ->
            this.tasks.removeAll { it.id == newTask.id }
            this.tasks.add(newTask)
        }
        emit()
    }

    override suspend fun update(task: Task) {
        val index = tasks.indexOfFirst { it.id == task.id }
        if (index != -1) {
            tasks[index] = task
            emit()
        }
    }

    override suspend fun delete(task: Task) {
        tasks.removeAll { it.id == task.id }
        emit()
    }

    override suspend fun deleteAll() {
        tasks.clear()
        emit()
    }

    override fun getAllTasks(): Flow<List<Task>> = flow

    override suspend fun getTaskCount(): Int = tasks.size

    override fun getTasksByStatus(isCompleted: Boolean): Flow<List<Task>> {
        return MutableStateFlow(tasks.filter { it.isCompleted == isCompleted })
    }
}

class FakeApiService(var shouldFail: Boolean = false) : ApiService {
    var remoteTasks = listOf(
        TaskDTO(id = 1, userId = 1, title = "Task 1 from API", completed = false),
        TaskDTO(id = 2, userId = 1, title = "Task 2 from API", completed = true)
    )

    override suspend fun getTasks(page: Int, limit: Int): List<TaskDTO> {
        if (shouldFail) throw IOException("Network unavailable")
        return if (page == 1) remoteTasks else listOf(
            TaskDTO(id = 3, userId = 2, title = "Page 2 Task", completed = false)
        )
    }

    override suspend fun createTask(taskDTO: TaskDTO): TaskDTO {
        if (shouldFail) throw IOException("Network unavailable")
        return taskDTO.copy(id = 201)
    }

    override suspend fun updateTask(id: Int, taskDTO: TaskDTO): TaskDTO {
        if (shouldFail) throw IOException("Network unavailable")
        return taskDTO
    }

    override suspend fun deleteTask(id: Int): Response<Unit> {
        if (shouldFail) throw IOException("Network unavailable")
        return Response.success(Unit)
    }
}

/**
 * Модульные тесты для проверки работы [TaskViewModel] с сетью (Retrofit) и кешем (Room).
 *
 * @author Лебский Артём Александрович
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TaskViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeDao: FakeTaskDao
    private lateinit var fakeApi: FakeApiService
    private lateinit var repository: TaskRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeDao = FakeTaskDao()
        fakeApi = FakeApiService()
        repository = TaskRepository(fakeDao, fakeApi)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testLoadTasksCachesFromNetwork() = runTest {
        val viewModel = TaskViewModel(repository)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(2, viewModel.tasks.value.size)
        assertEquals("Выбрать тему и подготовить план проекта", viewModel.tasks.value[0].title)
        assertNull(viewModel.errorMessage.value)
    }

    @Test
    fun testNetworkErrorSetsErrorMessage() = runTest {
        fakeApi.shouldFail = true
        val viewModel = TaskViewModel(repository)
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.tasks.value.isEmpty())
        assertNotNull(viewModel.errorMessage.value)
    }

    @Test
    fun testPaginationLoadMore() = runTest {
        val viewModel = TaskViewModel(repository)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(2, viewModel.tasks.value.size)

        viewModel.loadMore()
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(3, viewModel.tasks.value.size)
        assertTrue(viewModel.tasks.value.any { it.id == 3 && it.title == "Настроить модели данных и DTO" })
    }

    @Test
    fun testAddAndToggleTask() = runTest {
        val viewModel = TaskViewModel(repository)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.addTask("New Synced Task")
        testDispatcher.scheduler.advanceUntilIdle()

        val added = viewModel.tasks.value.first { it.title == "New Synced Task" }
        assertTrue(added.isSynced)

        viewModel.toggleTaskCompletion(added)
        testDispatcher.scheduler.advanceUntilIdle()

        val toggled = viewModel.tasks.value.first { it.id == added.id }
        assertTrue(toggled.isCompleted)
    }
}
