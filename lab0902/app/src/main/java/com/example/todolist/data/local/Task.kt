package com.example.todolist.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entity, представляющий задачу в локальной базе данных Room.
 *
 * @property id Уникальный идентификатор задачи.
 * @property title Название задачи.
 * @property description Подробное описание или заметки к задаче.
 * @property category Категория задачи ("Общие", "Учёба", "Работа", "Личное").
 * @property isCompleted Статус выполнения задачи.
 * @property userId Идентификатор пользователя из API.
 * @property createdAt Временная метка создания в миллисекундах.
 * @property isSynced Флаг синхронизации с удалённым сервером.
 *
 * @author Лебский Артём Александрович
 * @since 2026-12-15
 */
@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = false)
    val id: Int,
    val title: String,
    val description: String = "",
    val category: String = "Общие",
    val isCompleted: Boolean = false,
    val userId: Int = 1,
    val createdAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = true
)
