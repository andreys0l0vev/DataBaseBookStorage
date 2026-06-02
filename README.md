# BookStorage

Структура проекта-приложения

├───client
│   └───src
│       └───main
│           └───java
│               └───ru
│                   └───nsu
│                       └───solovev
│                           │   Main.java -- точка входа в приложение
│                           │
│                           ├───api
│                           │       ApiClient.java -- HTTP-клиент для запросов к серверу
│                           │       ApiResponse.java -- стандартный формат ответа сервера
|                           |       CreateOrderResponse.java -- ответ сервера при создании заказа
│                           │
│                           ├───models
│                           │       Book.java -- модель книги (ISBN, название, цена, жанры, авторы)
│                           │       Branch.java -- модель филиала (номер, адрес)
│                           │       BranchInventory.java -- склад филиала (партии и книги)
│                           │       CartItem.java -- модель корзины для заказов (книга + количество)
│                           │       Client.java -- модель клиента (телефон, ФИО, дата рождения)
│                           │       Employee.java -- модель сотрудника (телефон, ФИО, филиал)
│                           │       Order.java -- модель заказа (номер, статус, стоимость, состав)
│                           │       OrderBook.java -- книга в заказе (ISBN, количество, название)
│                           │
│                           └───ui
│                                   BookListFrame.java -- окно каталога книг с фильтрацией
│                                   CartDialog.java -- окно корзины и оформления заказа
│                                   ClientHomeFrame.java -- главное окно клиента
│                                   ClientInfoFrame.java -- окно профиля клиента (просмотр/редактирование)
│                                   EmployeeHomeFrame.java -- главное окно сотрудника
│                                   EmployeeLoginFrame.java -- окно входа сотрудника
│                                   EmployeeOrdersFrame.java -- окно управления заказами филиала
│                                   LoginRegistrationFrame.java -- окно входа/регистрации клиента
│                                   OrdersFrame.java -- окно истории заказов клиента
│                                   RoleSelectionFrame.java -- окно выбора роли (клиент/сотрудник)
│
├───database
│       database.sql -- полный скрипт создания БД (таблицы, триггеры, процедуры, данные)
│       database_queries.sql -- SQL-запросы для тестирования и отладки
│
├───documentation
│       ER.drawio -- ER-диаграмма базы данных
│       Schema.drawio -- схема базы данных
│       Реляционная модель.xlsx -- реляционная модель данных в табличном формате
│
└───server
        config.py -- конфигурация подключения к БД (хост, пользователь, пароль)
        database.py -- класс DatabaseManager (запросы, процедуры, пул соединений)
        main.py -- точка входа сервера (запуск Flask-приложения)
        models.py -- Pydantic-модели для валидации данных
        requirements.txt -- зависимости Python (Flask, SQLAlchemy, PyMySQL, cryptography)
        server.py -- Flask-сервер с эндпоинтами для клиента и сотрудника

Выполнил:
ФИТ | 3 курс | 23207 группа
Соловьев Андрей