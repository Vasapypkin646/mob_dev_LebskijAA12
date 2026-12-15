package com.example.todolist.data.remote

/**
 * DTO (Data Transfer Object) для задачи, получаемой или отправляемой через удалённый API.
 *
 * @property id Уникальный идентификатор задачи на сервере.
 * @property userId Идентификатор пользователя-владельца задачи.
 * @property title Название задачи.
 * @property completed Статус выполнения задачи.
 *
 * @author Лебский Артём Александрович
 * @since 2026-12-02
 */
data class TaskDTO(
    val id: Int = 0,
    val userId: Int = 1,
    val title: String,
    val completed: Boolean = false
)
