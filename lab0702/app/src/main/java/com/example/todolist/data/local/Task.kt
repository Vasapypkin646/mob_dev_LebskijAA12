package com.example.todolist.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entity, представляющий задачу в локальной базе данных Room (кеше).
 *
 * @property id Уникальный идентификатор задачи (синхронизируется с API или генерируется отрицательный для локальных).
 * @property title Название задачи.
 * @property isCompleted Статус выполнения задачи.
 * @property userId Идентификатор пользователя из API.
 * @property createdAt Временная метка создания задачи в миллисекундах.
 * @property isSynced Флаг успешной синхронизации задачи с удалённым сервером.
 *
 * @author Лебский Артём Александрович
 * @since 2026-12-02
 */
@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = false)
    val id: Int,
    val title: String,
    val isCompleted: Boolean = false,
    val userId: Int = 1,
    val createdAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = true
)
