# Отчёт по лабораторной работе №9 (Итоговый проект)

## «Итоговое занятие. Защита проекта»

## Сведения о студенте

- **ФИО:** Лебский Артём Александрович
- **Группа:** Пин-б-о-24-1
- **Курс:** 3
- **Семестр:** 1
- **Дата выполнения:** 15.12.2026
- **Дисциплина:** Программирование мобильных устройств
- **ОС разработки:** Windows 11
- **Целевое устройство тестирования:** Xiaomi Redmi Note 9 Pro (Android)

---

## 1. ЦЕЛЬ РАБОТЫ

1. Систематизировать знания по всем изученным технологиям мобильной разработки на Android.
2. Объединить в одном итоговом проекте **Jetpack Compose**, **Navigation Compose**, **MVVM + StateFlow**, **Room**, **Retrofit** и **Coroutines**.
3. Подготовить презентацию ([`PRESENTATION.md`](PRESENTATION.md)) и рефлексивный отчёт ([`REPORT.md`](REPORT.md)) для защиты проекта.
4. Проверить работу итогового приложения на реальном смартфоне.

---

## 2. ВЫБРАННЫЙ ВАРИАНТ И ФУНКЦИОНАЛЬНОСТЬ

Выбран **Вариант 1:** Приложение «Список задач» (To-Do List) с локальной базой данных, сетью и многоэкранной навигацией:
1. **Главный экран (`TaskListScreen`):**
   - Загрузка задач из удалённого API (JSONPlaceholder) через Retrofit и локальное кеширование в Room.
   - Поиск по названию задач и фильтрация по категориям (`Все`, `Общие`, `Учёба`, `Работа`, `Личное`).
   - Жест Pull-to-Refresh (`PullToRefreshBox`), кнопка принудительного обновления и пагинация.
   - Индикатор синхронизации (`CloudDone` / `CloudOff`) и уведомления об ошибках через `Snackbar`.
2. **Детальный экран (`TaskDetailScreen`):**
   - Переход с передачей `taskId` через `Navigation Compose` (`NavHost`, `navArgument`).
   - Редактирование названия, описания, категории и статуса выполнения задачи с сохранением в Room и синхронизацией с сервером.
   - Удаление задачи и возврат назад (`popBackStack()`).

---

## 3. АРХИТЕКТУРА И СТЕК ТЕХНОЛОГИЙ

- **Язык:** Kotlin
- **UI:** Jetpack Compose + Material 3
- **Навигация:** Navigation Compose (`AppNavGraph`)
- **Архитектура:** MVVM + Repository (`StateFlow`)
- **База данных:** Room Persistence Library (KSP)
- **Сеть:** Retrofit 2.11 + OkHttp + Gson
- **Асинхронность:** Kotlin Coroutines + Flow

---

## 4. СТРУКТУРА ПРОЕКТА

```
lab0902/
├── app/src/main/java/com/example/todolist/
│   ├── MainActivity.kt               # Точка входа
│   ├── navigation/
│   │   └── NavGraph.kt               # Маршруты task_list и task_detail/{taskId}
│   ├── data/
│   │   ├── local/                    # Task, TaskDao, AppDatabase
│   │   ├── remote/                   # TaskDTO, ApiService, RetrofitClient
│   │   └── repository/               # TaskRepository (Room + Retrofit + TTL + Retry)
│   ├── viewmodel/                    # TaskViewModel, TaskViewModelFactory
│   └── ui/
│       ├── TaskListScreen.kt         # Список, поиск, категории, Pull-to-Refresh
│       ├── TaskDetailScreen.kt       # Детальный просмотр и редактирование
│       ├── components/TaskItem.kt    # Карточка задачи
│       └── theme/                    # Material 3 тема
├── img/img.jpg                       # Скриншот итогового приложения с телефона
├── PRESENTATION.md                   # Презентация из 7 слайдов к защите
├── REPORT.md                         # Рефлексивный отчёт к защите
└── 0902_lab.md                       # Методическое задание
```

---

## 5. РЕЗУЛЬТАТЫ ТЕСТИРОВАНИЯ НА УСТРОЙСТВЕ

Итоговое приложение `com.example.todolist.final` успешно собрано, прошло модульные тесты (`TaskViewModelTest`) и запущено на смартфоне **Xiaomi Redmi Note 9 Pro**:

![Скриншот итогового приложения](img/img.jpg)

---

## 6. ВЫВОДЫ

В ходе итоговой работы все технологии курса были объединены в единое стабильное Android-приложение с чистой архитектурой, реактивным состоянием, многоэкранной навигацией, локальной БД и сетевым взаимодействием.
