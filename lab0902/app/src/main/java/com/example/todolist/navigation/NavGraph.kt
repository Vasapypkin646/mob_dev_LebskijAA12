package com.example.todolist.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.todolist.ui.TaskDetailScreen
import com.example.todolist.ui.TaskListScreen
import com.example.todolist.viewmodel.TaskViewModel

/**
 * Маршруты навигации итогового приложения «Список задач».
 */
sealed class Screen(val route: String) {
    data object TaskList : Screen("task_list")
    data object TaskDetail : Screen("task_detail/{taskId}") {
        fun createRoute(taskId: Int) = "task_detail/$taskId"
    }
}

/**
 * Навигационный граф приложения (Navigation Compose).
 * Связывает главный экран списка задач и экран детального просмотра/редактирования.
 *
 * @param viewModel Экземпляр [TaskViewModel], разделяемый между экранами.
 *
 * @author Лебский Артём Александрович
 * @since 2026-12-15
 */
@Composable
fun AppNavGraph(viewModel: TaskViewModel) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Screen.TaskList.route
    ) {
        composable(Screen.TaskList.route) {
            TaskListScreen(
                viewModel = viewModel,
                onTaskClick = { taskId ->
                    navController.navigate(Screen.TaskDetail.createRoute(taskId))
                }
            )
        }

        composable(
            route = Screen.TaskDetail.route,
            arguments = listOf(navArgument("taskId") { type = NavType.IntType })
        ) { backStackEntry ->
            val taskId = backStackEntry.arguments?.getInt("taskId") ?: 0
            TaskDetailScreen(
                taskId = taskId,
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
