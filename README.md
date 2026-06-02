# BookStorage

## Структура проекта-приложения

<pre>
├───client
│   └───src/main/java/ru/nsu/solovev
│       ├───Main.java                                 -- точка входа
│       ├───api
│       │   ├───ApiClient.java                        -- HTTP-клиент
│       │   ├───ApiResponse.java                      -- формат ответа
│       │   └───CreateOrderResponse.java              -- ответ при создании заказа
│       ├───models
│       │   ├───Book.java                             -- модель книги
│       │   ├───Branch.java                           -- модель филиала
│       │   ├───BranchInventory.java                  -- склад филиала
│       │   ├───CartItem.java                         -- корзина
│       │   ├───Client.java                           -- модель клиента
│       │   ├───Employee.java                         -- модель сотрудника
│       │   ├───Order.java                            -- модель заказа
│       │   └───OrderBook.java                        -- книга в заказе
│       └───ui
│           ├───BookListFrame.java                    -- каталог книг
│           ├───CartDialog.java                       -- корзина
│           ├───ClientHomeFrame.java                  -- главное окно клиента
│           ├───ClientInfoFrame.java                  -- профиль клиента
│           ├───EmployeeHomeFrame.java                -- главное окно сотрудника
│           ├───EmployeeLoginFrame.java               -- вход сотрудника
│           ├───EmployeeOrdersFrame.java              -- управление заказами
│           ├───LoginRegistrationFrame.java           -- вход/регистрация
│           ├───OrdersFrame.java                      -- история заказов
│           └───RoleSelectionFrame.java               -- выбор роли
│
├───database
│   ├───database.sql                                  -- создание БД
│   └───database_queries.sql                          -- тестовые запросы
│
├───documentation
│   ├───ER.drawio                                     -- ER-диаграмма
│   ├───Schema.drawio                                 -- схема БД
│   └───Реляционная модель.xlsx                       -- реляционная модель
│
└───server
    ├───config.py                                     -- конфигурация БД
    ├───database.py                                   -- DatabaseManager
    ├───main.py                                       -- запуск сервера
    ├───models.py                                     -- Pydantic-модели
    ├───requirements.txt                              -- зависимости
    └───server.py                                     -- Flask-эндпоинты
</pre>

## Выполнил

**ФИТ | 3 курс | 23207 группа**  
**Соловьев Андрей**