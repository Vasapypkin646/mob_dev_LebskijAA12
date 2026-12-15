package com.example.todolist.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Интерфейс Retrofit для взаимодействия с удалённым REST API (JSONPlaceholder).
 *
 * @author Лебский Артём Александрович
 * @since 2026-12-02
 */
interface ApiService {

    /**
     * Получить список задач с поддержкой постраничной пагинации.
     *
     * @param page Номер запрашиваемой страницы (начиная с 1).
     * @param limit Количество элементов на странице.
     * @return Список задач в формате [TaskDTO].
     */
    @GET("todos")
    suspend fun getTasks(
        @Query("_page") page: Int = 1,
        @Query("_limit") limit: Int = 20
    ): List<TaskDTO>

    /**
     * Отправить новую задачу на сервер (синхронизация создания).
     *
     * @param taskDTO Данные создаваемой задачи.
     * @return Созданная задача с присвоенным сервером ID.
     */
    @POST("todos")
    suspend fun createTask(@Body taskDTO: TaskDTO): TaskDTO

    /**
     * Обновить существующую задачу на сервере (синхронизация статуса/названия).
     *
     * @param id Идентификатор задачи.
     * @param taskDTO Обновлённые данные задачи.
     * @return Обновлённая задача.
     */
    @PATCH("todos/{id}")
    suspend fun updateTask(
        @Path("id") id: Int,
        @Body taskDTO: TaskDTO
    ): TaskDTO

    /**
     * Удалить задачу на сервере (синхронизация удаления).
     *
     * @param id Идентификатор удаляемой задачи.
     * @return HTTP-ответ сервера.
     */
    @DELETE("todos/{id}")
    suspend fun deleteTask(@Path("id") id: Int): Response<Unit>
}
