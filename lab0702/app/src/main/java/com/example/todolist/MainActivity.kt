package com.example.todolist

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.todolist.data.local.AppDatabase
import com.example.todolist.data.remote.RetrofitClient
import com.example.todolist.data.repository.TaskRepository
import com.example.todolist.ui.TaskListScreen
import com.example.todolist.ui.theme.ToDoListTheme
import com.example.todolist.viewmodel.TaskViewModel
import com.example.todolist.viewmodel.TaskViewModelFactory

/**
 * Главная Activity приложения «To-Do List (Сеть)».
 * Инициализирует базу данных Room, сетевой клиент Retrofit и репозиторий.
 *
 * @author Лебский Артём Александрович
 * @version 2.0
 * @since 2026-12-02
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val repository = TaskRepository(
            taskDao = AppDatabase.getInstance(this).taskDao(),
            apiService = RetrofitClient.apiService
        )

        setContent {
            ToDoListTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val viewModel: TaskViewModel = viewModel(
                        factory = TaskViewModelFactory(repository)
                    )
                    TaskListScreen(viewModel = viewModel)
                }
            }
        }
    }
}
