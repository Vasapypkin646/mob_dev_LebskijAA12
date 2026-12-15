/**
 * Приложение «Список задач» (PWA + Capacitor)
 *
 * @author Лебский Артём Александрович
 * @since 2026-12-15
 */

const STORAGE_KEY = 'tasks_pwa_v1';
const DB_NAME = 'PwaTodoDatabase';
const STORE_NAME = 'tasks';

// ============ ХРАНИЛИЩЕ IndexedDB (синхронизация) ============

class IndexedDbStorage {
    open() {
        return new Promise((resolve, reject) => {
            if (!('indexedDB' in window)) {
                reject(new Error('IndexedDB не поддерживается'));
                return;
            }
            const request = indexedDB.open(DB_NAME, 1);
            request.onupgradeneeded = (event) => {
                const db = event.target.result;
                if (!db.objectStoreNames.contains(STORE_NAME)) {
                    db.createObjectStore(STORE_NAME, { keyPath: 'id' });
                }
            };
            request.onsuccess = () => resolve(request.result);
            request.onerror = () => reject(request.error);
        });
    }

    async saveAll(tasks) {
        try {
            const db = await this.open();
            const tx = db.transaction(STORE_NAME, 'readwrite');
            const store = tx.objectStore(STORE_NAME);
            store.clear();
            tasks.forEach(task => store.put(task));
        } catch (err) {
            console.warn('IndexedDB save warning:', err);
        }
    }
}

// ============ МОДЕЛЬ (Model) ============

class TaskModel {
    constructor() {
        this.idb = new IndexedDbStorage();
        this.tasks = this.loadTasks();
        if (this.tasks.length === 0) {
            this.tasks = [
                { id: 1, title: 'Изучить концепцию Progressive Web Apps', completed: true, createdAt: Date.now() - 300000 },
                { id: 2, title: 'Настроить Service Worker и manifest.json', completed: true, createdAt: Date.now() - 200000 },
                { id: 3, title: 'Собрать гибридное приложение через Capacitor', completed: false, createdAt: Date.now() - 100000 },
                { id: 4, title: 'Протестировать работу в офлайн-режиме', completed: false, createdAt: Date.now() }
            ];
            this.saveTasks();
        }
        this.nextId = this.tasks.length > 0
            ? Math.max(...this.tasks.map(t => t.id)) + 1
            : 1;
    }

    /**
     * Загрузить задачи из localStorage.
     */
    loadTasks() {
        try {
            const data = localStorage.getItem(STORAGE_KEY);
            return data ? JSON.parse(data) : [];
        } catch {
            return [];
        }
    }

    /**
     * Сохранить задачи в localStorage и IndexedDB.
     */
    saveTasks() {
        localStorage.setItem(STORAGE_KEY, JSON.stringify(this.tasks));
        this.idb.saveAll(this.tasks);
    }

    /**
     * Добавить новую задачу.
     */
    add(title) {
        const task = {
            id: this.nextId++,
            title: title.trim(),
            completed: false,
            createdAt: Date.now()
        };
        this.tasks.unshift(task);
        this.saveTasks();
        return task;
    }

    /**
     * Переключить статус задачи.
     */
    toggle(id) {
        const task = this.tasks.find(t => t.id === id);
        if (task) {
            task.completed = !task.completed;
            this.saveTasks();
            return task;
        }
        return null;
    }

    /**
     * Удалить задачу.
     */
    delete(id) {
        this.tasks = this.tasks.filter(t => t.id !== id);
        this.saveTasks();
    }

    /**
     * Получить задачи по выбранному фильтру.
     */
    getFiltered(filter) {
        switch (filter) {
            case 'active': return this.tasks.filter(t => !t.completed);
            case 'completed': return this.tasks.filter(t => t.completed);
            default: return [...this.tasks];
        }
    }

    /**
     * Получить количество активных задач.
     */
    getActiveCount() {
        return this.tasks.filter(t => !t.completed).length;
    }
}

// ============ ПРЕДСТАВЛЕНИЕ (View) ============

class TaskView {
    constructor() {
        this.taskList = document.getElementById('taskList');
        this.taskInput = document.getElementById('taskInput');
        this.addButton = document.getElementById('addButton');
        this.taskCount = document.getElementById('taskCount');
        this.filterButtons = document.querySelectorAll('.filter-btn');
        this.onlineStatus = document.getElementById('onlineStatus');
        this.notifyBtn = document.getElementById('notifyBtn');
        this.syncBtn = document.getElementById('syncBtn');
        this.toastEl = document.getElementById('toast');
        this._onToggle = () => {};
        this._onDelete = () => {};
    }

    /**
     * Отобразить список задач в DOM.
     */
    render(tasks, filter) {
        this.taskList.innerHTML = '';

        if (tasks.length === 0) {
            this.taskList.innerHTML = `
                <div style="text-align: center; padding: 40px 20px; color: #95a5a6;">
                    <div style="font-size: 44px; margin-bottom: 10px;">📭</div>
                    <p>Список задач пуст</p>
                    <p style="font-size: 13px; margin-top: 4px;">
                        ${filter === 'all' ? 'Добавьте новую задачу!' :
                          filter === 'active' ? 'Все задачи выполнены! 🎉' :
                          'Нет выполненных задач'}
                    </p>
                </div>
            `;
            return;
        }

        tasks.forEach(task => {
            const li = document.createElement('li');
            li.className = `task-item${task.completed ? ' completed' : ''}`;
            li.dataset.id = task.id;

            const checkbox = document.createElement('div');
            checkbox.className = 'checkbox';
            checkbox.addEventListener('click', () => this._onToggle(task.id));

            const title = document.createElement('span');
            title.className = 'task-title';
            title.textContent = task.title;
            title.addEventListener('click', () => this._onToggle(task.id));

            const deleteBtn = document.createElement('button');
            deleteBtn.className = 'task-delete';
            deleteBtn.textContent = '×';
            deleteBtn.ariaLabel = 'Удалить';
            deleteBtn.addEventListener('click', () => this._onDelete(task.id));

            li.appendChild(checkbox);
            li.appendChild(title);
            li.appendChild(deleteBtn);
            this.taskList.appendChild(li);
        });
    }

    /**
     * Обновить счётчик активных задач.
     */
    updateCounter(count) {
        const text = count === 0 ? 'Нет активных' :
                     count === 1 ? '1 задача' :
                     count < 5 ? `${count} задачи` :
                     `${count} задач`;
        this.taskCount.textContent = text;
    }

    setActiveFilter(filter) {
        this.filterButtons.forEach(btn => {
            btn.classList.toggle('active', btn.dataset.filter === filter);
        });
    }

    setOnlineStatus(isOnline) {
        this.onlineStatus.textContent = isOnline ? '🟢 Онлайн' : '🔴 Офлайн (SW кеш)';
        this.onlineStatus.style.color = isOnline ? '#27ae60' : '#e74c3c';
    }

    onAdd(callback) {
        this.addButton.addEventListener('click', callback);
        this.taskInput.addEventListener('keydown', (e) => {
            if (e.key === 'Enter') callback();
        });
    }

    onToggle(callback) {
        this._onToggle = callback;
    }

    onDelete(callback) {
        this._onDelete = callback;
    }

    onFilter(callback) {
        this.filterButtons.forEach(btn => {
            btn.addEventListener('click', () => {
                this.setActiveFilter(btn.dataset.filter);
                callback(btn.dataset.filter);
            });
        });
    }

    onNotify(callback) {
        this.notifyBtn.addEventListener('click', callback);
    }

    onSync(callback) {
        this.syncBtn.addEventListener('click', callback);
    }

    getTaskInput() {
        const value = this.taskInput.value.trim();
        this.taskInput.value = '';
        return value;
    }

    showToast(message) {
        this.toastEl.textContent = message;
        this.toastEl.classList.add('show');
        clearTimeout(this._toastTimer);
        this._toastTimer = setTimeout(() => {
            this.toastEl.classList.remove('show');
        }, 2500);
    }
}

// ============ КОНТРОЛЛЕР (Controller) ============

class TaskController {
    constructor() {
        this.model = new TaskModel();
        this.view = new TaskView();
        this.currentFilter = 'all';
        this.init();
    }

    init() {
        this.view.onAdd(() => this.addTask());
        this.view.onToggle((id) => this.toggleTask(id));
        this.view.onDelete((id) => this.deleteTask(id));
        this.view.onFilter((filter) => this.changeFilter(filter));
        this.view.onNotify(() => this.sendPushNotification());
        this.view.onSync(() => this.syncData());

        this.view.setOnlineStatus(navigator.onLine);
        window.addEventListener('online', () => {
            this.view.setOnlineStatus(true);
            this.view.showToast('Подключение восстановлено');
        });
        window.addEventListener('offline', () => {
            this.view.setOnlineStatus(false);
            this.view.showToast('Работа в офлайн-режиме');
        });

        this.registerServiceWorker();
        this.render();
    }

    addTask() {
        const title = this.view.getTaskInput();
        if (!title) {
            this.view.showToast('Введите название задачи');
            return;
        }
        this.model.add(title);
        this.render();
        this.view.showToast('Задача добавлена');
    }

    toggleTask(id) {
        this.model.toggle(id);
        this.render();
    }

    deleteTask(id) {
        this.model.delete(id);
        this.render();
        this.view.showToast('Задача удалена');
    }

    changeFilter(filter) {
        this.currentFilter = filter;
        this.render();
    }

    render() {
        const filtered = this.model.getFiltered(this.currentFilter);
        const activeCount = this.model.getActiveCount();
        this.view.render(filtered, this.currentFilter);
        this.view.updateCounter(activeCount);
    }

    /**
     * Отправка локального Push-уведомления через Notification API / Service Worker.
     */
    async sendPushNotification() {
        const activeCount = this.model.getActiveCount();
        if ('Notification' in window) {
            const permission = await Notification.requestPermission();
            if (permission === 'granted') {
                const reg = await navigator.serviceWorker?.ready;
                if (reg && reg.showNotification) {
                    reg.showNotification('Список задач PWA', {
                        body: `У вас осталось активных задач: ${activeCount}`,
                        icon: 'icons/icon-192.png'
                    });
                } else {
                    new Notification('Список задач PWA', {
                        body: `У вас осталось активных задач: ${activeCount}`
                    });
                }
                this.view.showToast('Уведомление отправлено');
                return;
            }
        }
        this.view.showToast(`Активных задач: ${activeCount}`);
    }

    /**
     * Синхронизация данных с IndexedDB.
     */
    async syncData() {
        await this.model.idb.saveAll(this.model.tasks);
        this.view.showToast('Синхронизация с IndexedDB выполнена');
    }

    /**
     * Регистрация Service Worker для офлайн-режима.
     */
    registerServiceWorker() {
        if ('serviceWorker' in navigator) {
            navigator.serviceWorker
                .register('sw.js')
                .then(registration => {
                    console.log('Service Worker зарегистрирован:', registration.scope);
                })
                .catch(error => {
                    console.log('Service Worker не зарегистрирован (локальный WebView):', error.message);
                });
        }
    }
}

document.addEventListener('DOMContentLoaded', () => {
    window.app = new TaskController();
});
