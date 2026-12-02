# Отчёт по лабораторной работе №7

## «Асинхронность и работа с сетью. Retrofit»

## Сведения о студенте

- **ФИО:** Лебский Артём Александрович
- **Группа:** Пин-б-о-24-1
- **Курс:** 3
- **Семестр:** 1
- **Дата выполнения:** 02.12.2026
- **Дисциплина:** Программирование мобильных устройств
- **ОС разработки:** Windows 11
- **Целевое устройство тестирования:** Xiaomi Redmi Note 9 Pro (Android)

---

## 1. ЦЕЛЬ РАБОТЫ

1. Изучить библиотеку **Retrofit** для выполнения HTTP-запросов и взаимодействия с REST API.
2. Освоить десериализацию JSON в объекты Kotlin (DTO) с помощью конвертера Gson.
3. Научиться выполнять асинхронные сетевые запросы с использованием **корутин** (`suspend`) и обрабатывать ошибки сети.
4. Реализовать кеширование данных: комбинацию удалённого API (Retrofit) и локальной базы данных (Room).
5. Создать полноценное приложение «Список задач» с загрузкой данных из удалённого API, пагинацией и синхронизацией.

---

## 2. ЗАДАЧИ РАБОТЫ

Выполнены все базовые требования и блок дополнительных заданий на оценку **«Отлично»**:

1. Подключены зависимости `retrofit`, `converter-gson`, `okhttp3:logging-interceptor` в `app/build.gradle.kts`.
2. Добавлены разрешения `INTERNET` и `ACCESS_NETWORK_STATE` в `AndroidManifest.xml`.
3. Создан DTO-класс `TaskDTO` и интерфейс `ApiService` с методами `getTasks` (пагинация `_page`, `_limit`), `createTask`, `updateTask`, `deleteTask`.
4. Настроен клиент `RetrofitClient` с логированием HTTP-запросов (`HttpLoggingInterceptor.Level.BODY`) и таймаутами 30 секунд.
5. Дополнена локальная сущность `Task` полями `userId` и `isSynced`, а также интерфейс `TaskDao` методами `insertAll`, `deleteAll`, `getTaskCount`.
6. Реализован `TaskRepository` с локализацией задач из API на русский язык, проверкой срока жизни кеша (TTL = 5 минут), политикой повторных попыток при сбое сети (`RetryPolicy` — до 3 попыток) и синхронизацией CRUD-операций.
7. Реализован `TaskViewModel` с состояниями `isLoading`, `isRefreshing`, `isLoadingMore`, `errorMessage` и реактивным потоком `tasks`.
8. Реализован интерфейс `TaskListScreen` на Jetpack Compose с поддержкой жеста Pull-to-Refresh (`PullToRefreshBox`), кнопкой «Обновить», пагинацией («Загрузить ещё») и отображением ошибок через `Snackbar`.
9. Все классы и публичные методы документированы в формате **KDoc**.
10. Написаны модульные тесты `TaskViewModelTest` для проверки загрузки из сети, обработки ошибок, пагинации и синхронизации.
11. Выполнена сборка, установка и проверка приложения на реальном смартфоне Xiaomi Redmi Note 9 Pro.

---

## 3. АРХИТЕКТУРА ПРИЛОЖЕНИЯ

В проекте реализована архитектура **MVVM + Repository**, объединяющая локальный кеш (Room) как единый источник истины и удалённое API (Retrofit):

```
┌─────────────────────────────────────────────────────────────────┐
│                    TaskListScreen (Compose UI)                  │
│  - PullToRefreshBox, LazyColumn, SnackbarHost                   │
│  - Отображает кеш мгновенно, показывает ошибки сети             │
└───────────────────────────────┬──────────────▲──────────────────┘
                                │              │ StateFlow<List<Task>>
                                ▼              │
┌───────────────────────────────┴──────────────┴──────────────────┐
│                          TaskViewModel                          │
│  - loadTasks(), refresh(), loadMore(), addTask(), deleteTask()  │
└───────────────────────────────┬──────────────▲──────────────────┘
                                │              │ Flow<List<Task>>
                                ▼              │
┌───────────────────────────────┴──────────────┴──────────────────┐
│                          TaskRepository                         │
│  - Проверяет TTL кеша (5 мин)                                   │
│  - RetryPolicy (3 попытки при IOException)                      │
│  - Маппинг TaskDTO -> Task (с переводом на русский) в Room      │
└──────────┬────────────────────────────────────────┬─────────────┘
           │                                        │
           ▼                                        ▼
┌──────────────────────┐                 ┌────────────────────────┐
│   AppDatabase (Room) │                 │  RetrofitClient (API)  │
│   Локальный кеш      │                 │  JSONPlaceholder       │
└──────────────────────┘                 └────────────────────────┘
```

---

## 4. СТРУКТУРА ПРОЕКТА

```
lab0702/
├── app/
│   ├── build.gradle.kts
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   └── java/com/example/todolist/
│       │       ├── MainActivity.kt               # Точка входа в приложение
│       │       ├── data/
│       │       │   ├── local/
│       │       │   │   ├── Task.kt               # Entity задачи (Room)
│       │       │   │   ├── TaskDao.kt            # DAO доступа к кешу
│       │       │   │   └── AppDatabase.kt        # Синглтон RoomDatabase
│       │       │   ├── remote/
│       │       │   │   ├── TaskDTO.kt            # DTO ответа API
│       │       │   │   ├── ApiService.kt         # Интерфейс Retrofit
│       │       │   │   └── RetrofitClient.kt     # Настройка OkHttp + Retrofit
│       │       │   └── repository/
│       │       │       └── TaskRepository.kt     # Репозиторий с кешированием и Retry
│       │       ├── viewmodel/
│       │       │   ├── TaskViewModel.kt          # ViewModel с StateFlow
│       │       │   └── TaskViewModelFactory.kt   # Фабрика ViewModel
│       │       └── ui/
│       │           ├── TaskListScreen.kt         # Главный экран Compose
│       │           ├── components/
│       │           │   └── TaskItem.kt           # Карточка задачи со статусом
│       │           └── theme/                    # Material 3 тема
│       └── test/
│           └── java/com/example/todolist/
│               └── TaskViewModelTest.kt          # Модульные тесты
├── img/
│   └── img.jpg                                   # Скриншот работы на смартфоне
├── 0702_lab.md                                   # Задание лабораторной работы
├── REPORT.md                                     # Дополнительный отчёт
├── build.gradle.kts
└── settings.gradle.kts
```

---

## 5. ИСХОДНЫЙ КОД КЛЮЧЕВЫХ КОМПОНЕНТОВ

### 5.1. DTO и Retrofit API (`TaskDTO.kt`, `ApiService.kt`, `RetrofitClient.kt`)

```kotlin
package com.example.todolist.data.remote

data class TaskDTO(
    val id: Int = 0,
    val userId: Int = 1,
    val title: String,
    val completed: Boolean = false
)

interface ApiService {
    @GET("todos")
    suspend fun getTasks(
        @Query("_page") page: Int = 1,
        @Query("_limit") limit: Int = 20
    ): List<TaskDTO>

    @POST("todos")
    suspend fun createTask(@Body taskDTO: TaskDTO): TaskDTO

    @PATCH("todos/{id}")
    suspend fun updateTask(@Path("id") id: Int, @Body taskDTO: TaskDTO): TaskDTO

    @DELETE("todos/{id}")
    suspend fun deleteTask(@Path("id") id: Int): Response<Unit>
}
```

```kotlin
object RetrofitClient {
    private const val BASE_URL = "https://jsonplaceholder.typicode.com/"

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor(HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BODY
            })
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    val apiService: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}
```

### 5.2. Репозиторий с кешированием и повторными попытками (`TaskRepository.kt`)

```kotlin
suspend fun fetchTasksFromNetwork(
    page: Int = 1,
    limit: Int = 20,
    forceRefresh: Boolean = false
): Result<List<Task>> {
    if (!forceRefresh && page == 1 && !isCacheExpired()) {
        return Result.success(emptyList())
    }

    var currentDelay = 500L
    var lastException: Exception? = null

    repeat(MAX_RETRY_ATTEMPTS) { attempt ->
        try {
            val taskDTOs = apiService.getTasks(page = page, limit = limit)
            val baseTime = System.currentTimeMillis()
            val tasks = taskDTOs.mapIndexed { index, dto ->
                Task(
                    id = dto.id,
                    title = localizeTitle(dto.id, dto.title),
                    isCompleted = dto.completed,
                    userId = dto.userId,
                    createdAt = baseTime - (page - 1) * 1000L - index,
                    isSynced = true
                )
            }
            taskDao.insertAll(tasks)
            lastFetchTimestamp = System.currentTimeMillis()
            return Result.success(tasks)
        } catch (e: IOException) {
            lastException = e
            if (attempt < MAX_RETRY_ATTEMPTS - 1) {
                delay(currentDelay)
                currentDelay *= 2
            }
        } catch (e: Exception) {
            return Result.failure(e)
        }
    }
    return Result.failure(lastException ?: IOException("Неизвестная ошибка сети"))
}
```

---

## 6. РЕЗУЛЬТАТЫ ТЕСТИРОВАНИЯ НА УСТРОЙСТВЕ

Приложение успешно собрано, установлено и протестировано на физическом устройстве **Xiaomi Redmi Note 9 Pro**:
- **Установка APK:** `adb install -r app-debug.apk` — завершена со статусом `Success`.
- **Загрузка из сети:** При старте загружается первая страница из 20 задач с `jsonplaceholder.typicode.com/todos` с отображением названий на русском языке.
- **Кеширование:** При отсутствии подключения к интернету сохранённые задачи мгновенно загружаются из Room.
- **Пагинация и обновление:** Кнопка «Загрузить ещё (пагинация)» подгружает следующие страницы, а жест Pull-to-Refresh и кнопка в шапке принудительно обновляют данные.
- **Обработка ошибок:** При сбое сети отображается информативный `Snackbar`.

![Скриншот экрана приложения](img/img.jpg)

---

## 7. ОТВЕТЫ НА КОНТРОЛЬНЫЕ ВОПРОСЫ

### 1. Что такое Retrofit и для чего он используется?
**Ответ:** Retrofit — это типобезопасная библиотека-клиент HTTP для Android и JVM от компании Square. Она позволяет описывать REST API в виде интерфейсов Kotlin с аннотациями (`@GET`, `@POST`, `@PATCH`, `@DELETE`) и автоматически преобразует HTTP-ответы (JSON) в объекты языка Kotlin.

### 2. Как создать интерфейс API в Retrofit?
**Ответ:** Создаётся интерфейс с методами, помеченными HTTP-аннотациями, параметрами пути/запроса и модификатором `suspend` для работы в корутинах:
```kotlin
interface ApiService {
    @GET("todos")
    suspend fun getTasks(@Query("_page") page: Int, @Query("_limit") limit: Int): List<TaskDTO>
}
```

### 3. Что такое DTO и зачем он нужен?
**Ответ:** DTO (Data Transfer Object) — объект переноса данных, точно отражающий структуру JSON-ответа сервера (`TaskDTO`). Он отделяет сетевую модель от внутренней модели базы данных (`Task` Entity в Room), позволяя независимо изменять формат API и локальное хранилище.

### 4. Как выполнить асинхронный сетевой запрос с корутинами?
**Ответ:** Метод в `ApiService` объявляется с ключевым словом `suspend`, а его вызов выполняется внутри `viewModelScope.launch { ... }` во ViewModel или в `suspend`-функции репозитория. Retrofit автоматически выполняет сетевую операцию в фоновом потоке, не блокируя UI.

### 5. Как обработать ошибки сети в Retrofit?
**Ответ:** Сетевые вызовы оборачиваются в `try { ... } catch (e: IOException) { ... } catch (e: Exception) { ... }` или возвращают `Result<T>`. При `IOException` в репозитории срабатывает политика повторных попыток (RetryPolicy), а при окончательном сбое сообщение передаётся в `StateFlow<String?>`, что вызывает отображение `Snackbar` в UI.

### 6. Что такое кеширование данных и как его реализовать?
**Ответ:** Кеширование — сохранение загруженных из сети данных в локальную БД (Room) для мгновенного отображения и работы без интернета. UI всегда подписан на `Flow` из Room, а сетевой запрос обновляет записи в БД. Дополнительно контролируется срок жизни кеша (TTL = 5 минут).

### 7. В чём преимущество комбинации Room + Retrofit?
**Ответ:**
1. Мгновенный запуск за счёт чтения локального кеша без ожидания сети.
2. Полноценный офлайн-доступ к ранее загруженным задачам.
3. Реактивное обновление UI через `Flow` при обновлении данных из API.
4. Возможность отложенной синхронизации локальных изменений с сервером.

### 8. Как настроить OkHttp Interceptor для логирования?
**Ответ:** К `OkHttpClient.Builder()` добавляется `HttpLoggingInterceptor` с уровнем `Level.BODY`:
```kotlin
val logging = HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BODY }
OkHttpClient.Builder().addInterceptor(logging).build()
```

### 9. Как реализовать принудительное обновление данных (pull-to-refresh)?
**Ответ:** В Material 3 (Compose) используется контейнер `PullToRefreshBox(isRefreshing = isRefreshing, onRefresh = { viewModel.refresh() })`, который оборачивает `LazyColumn` и при свайпе вниз запускает принудительную загрузку данных из сети (`forceRefresh = true`).

### 10. Как отобразить индикатор загрузки при выполнении сетевого запроса?
**Ответ:** Во ViewModel используется состояние `StateFlow<Boolean>` (`isLoading` / `isRefreshing` / `isLoadingMore`). В Compose при `isLoading == true` отображается `CircularProgressIndicator`, а после завершения запроса флаг сбрасывается в `false`.

---

## 8. ВЫВОДЫ

В ходе выполнения лабораторной работы №7:
1. Освоена настройка и работа с библиотеками **Retrofit** и **OkHttp** для взаимодействия с удалённым REST API.
2. Реализована связка **Retrofit + Room** с кешированием по TTL (5 минут), пагинацией, политикой повторных попыток (`RetryPolicy`) и локализацией задач на русский язык.
3. Настроена обработка ошибок сети с уведомлением пользователя через `Snackbar` и обновление списка через Pull-to-Refresh.
4. Написаны модульные тесты и выполнена проверка работы приложения на смартфоне Xiaomi Redmi Note 9 Pro.
