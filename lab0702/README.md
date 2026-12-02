# To-Do List с сетью — приложение с синхронизацией данных

## Описание проекта
Мобильное Android-приложение для ведения списка задач с автоматической загрузкой данных из удалённого REST API (JSONPlaceholder), локальным кешированием в базе данных Room, пагинацией, поддержкой Pull-to-Refresh, политикой повторных попыток при сбоях сети (RetryPolicy) и синхронизацией изменений.

## Технологии
- **Язык:** Kotlin
- **UI:** Jetpack Compose + Material 3 (PullToRefreshBox, SnackbarHost)
- **Архитектура:** MVVM + Repository
- **Сеть:** Retrofit 2.11 + OkHttp Logging Interceptor + Gson
- **База данных (кеш):** Room Persistence Library (KSP)
- **Асинхронность:** Kotlin Coroutines + Flow / StateFlow

## Функциональность
- Загрузка задач из `https://jsonplaceholder.typicode.com/todos` с постраничной пагинацией (`_page`, `_limit`).
- Локальное кеширование в Room с временем жизни кеша (TTL = 5 минут) и мгновенным отображением при отсутствии интернета.
- Политика повторных попыток (RetryPolicy — до 3 попыток с экспоненциальной задержкой).
- Принудительное обновление списка (жест Pull-to-Refresh и кнопка «Обновить» в панели действий).
- Добавление, переключение статуса и удаление задач с синхронизацией на сервере и индикатором статуса (`CloudDone` / `CloudOff`).
- Обработка сетевых ошибок с отображением уведомлений через `Snackbar`.

## Структура проекта
- `data/local/` — Entity (`Task`), `TaskDao`, `AppDatabase`.
- `data/remote/` — DTO (`TaskDTO`), `ApiService`, `RetrofitClient`.
- `data/repository/` — `TaskRepository` (объединение сети и локального кеша).
- `viewmodel/` — `TaskViewModel`, `TaskViewModelFactory`.
- `ui/` — `TaskListScreen`, `components/TaskItem`, тема Material 3.

## Автор
**Лебский Артём Александрович** — студент группы Пин-б-о-24-1, курс 3.
