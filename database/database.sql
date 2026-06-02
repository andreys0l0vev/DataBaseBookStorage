-- В MySQL CHECK работает только с MySQL 8.0.16+, используем движок InnoDB (входит в MySQL по умолчанию)

CREATE DATABASE IF NOT EXISTS bookstore 
    CHARACTER SET utf8mb4 
    COLLATE utf8mb4_unicode_ci;
USE bookstore;

CREATE TABLE IF NOT EXISTS users (
    phone_number VARCHAR(12) PRIMARY KEY,
    first_name VARCHAR(50),
    last_name VARCHAR(50),
    patronymic VARCHAR(50)
);

CREATE TABLE IF NOT EXISTS branches (
    branch_number INT AUTO_INCREMENT PRIMARY KEY,
    branch_address TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS employees (
    phone_number VARCHAR(12) PRIMARY KEY,
    branch INT NOT NULL,
    FOREIGN KEY (phone_number) REFERENCES users(phone_number)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    FOREIGN KEY (branch) REFERENCES branches(branch_number)
        ON DELETE RESTRICT ON UPDATE CASCADE
);

CREATE TABLE IF NOT EXISTS customers (
    phone_number VARCHAR(12) PRIMARY KEY,
    birth_date DATE,
    FOREIGN KEY (phone_number) REFERENCES users(phone_number)
        ON DELETE RESTRICT ON UPDATE CASCADE
);

CREATE TABLE IF NOT EXISTS received_batches (
    batch_number INT AUTO_INCREMENT PRIMARY KEY,
    date_receipt DATE NOT NULL,
    branch INT NOT NULL,
    FOREIGN KEY (branch) REFERENCES branches(branch_number)
        ON DELETE RESTRICT ON UPDATE CASCADE
);

CREATE TABLE IF NOT EXISTS books (
    ISBN VARCHAR(17) PRIMARY KEY,
    book_name VARCHAR(255) NOT NULL,
    book_description TEXT,
    cost DECIMAL(10, 2) NOT NULL CHECK (cost > 0),
    publisher_name VARCHAR(100) NOT NULL,
    publication_year INT NOT NULL,
    age_restriction INT NOT NULL CHECK (age_restriction >= 0 AND age_restriction <= 21),
    pressrun INT NOT NULL CHECK (pressrun > 0 AND pressrun <= 7000000000),
    type_cover VARCHAR(50) NOT NULL CHECK (type_cover IN ('softcover', 'hardcover')),
    book_weight INT NOT NULL CHECK (book_weight > 0 AND book_weight <= 1500000),
    page_count INT NOT NULL CHECK (page_count > 0 AND page_count <= 21450),
    book_length DECIMAL(10, 2) NOT NULL CHECK (book_length > 0 AND book_length <= 307.0),
    book_width DECIMAL(10, 2) NOT NULL CHECK (book_width > 0 AND book_width <= 274.0),
    book_thickness DECIMAL(10, 2) NOT NULL CHECK (book_thickness > 0 AND book_thickness <= 322.0)
);

CREATE TABLE IF NOT EXISTS author_names (
    author_id INT AUTO_INCREMENT PRIMARY KEY,
    author_name VARCHAR(75) NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS genre_names (
    genre_id INT AUTO_INCREMENT PRIMARY KEY,
    genre_name VARCHAR(30) NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS subgenre_names (
    subgenre_id INT AUTO_INCREMENT PRIMARY KEY,
    subgenre_name VARCHAR(30) NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS book_authors (
    book VARCHAR(17) NOT NULL,
    author INT NOT NULL,
    PRIMARY KEY (book, author),
    FOREIGN KEY (book) REFERENCES books(ISBN)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    FOREIGN KEY (author) REFERENCES author_names(author_id)
        ON DELETE RESTRICT ON UPDATE CASCADE
);

CREATE TABLE IF NOT EXISTS book_genres (
    book VARCHAR(17) NOT NULL,
    genre INT NOT NULL,
    PRIMARY KEY (book, genre),
    FOREIGN KEY (book) REFERENCES books(ISBN) 
        ON DELETE RESTRICT ON UPDATE CASCADE,
    FOREIGN KEY (genre) REFERENCES genre_names(genre_id) 
        ON DELETE RESTRICT ON UPDATE CASCADE
);

CREATE TABLE IF NOT EXISTS book_subgenres (
    book VARCHAR(17) NOT NULL,
    subgenre INT NOT NULL,
    PRIMARY KEY (book, subgenre),
    FOREIGN KEY (book) REFERENCES books(ISBN) 
        ON DELETE CASCADE ON UPDATE CASCADE,
    FOREIGN KEY (subgenre) REFERENCES subgenre_names(subgenre_id) 
        ON DELETE RESTRICT ON UPDATE CASCADE
);

CREATE TABLE IF NOT EXISTS orders (
    order_number INT AUTO_INCREMENT PRIMARY KEY,
    cost DECIMAL(10, 2) NOT NULL CHECK (cost > 0),
    issue_timestamp TIMESTAMP NULL DEFAULT NULL,
    payment_method VARCHAR(50) NOT NULL CHECK (payment_method IN ('QR code', 'Bank Card')),
    order_status VARCHAR(20) NOT NULL CHECK (order_status IN ('in delivery', 'forming', 'ready for issue', 'issued')),
    customer VARCHAR(12) NOT NULL,
    employee VARCHAR(12),
    branch INT NOT NULL,
    FOREIGN KEY (customer) REFERENCES customers(phone_number)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    FOREIGN KEY (employee) REFERENCES employees(phone_number)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    FOREIGN KEY (branch) REFERENCES branches(branch_number)
        ON DELETE RESTRICT ON UPDATE CASCADE
);

CREATE TABLE IF NOT EXISTS books_received (
    batch INT NOT NULL,
    book VARCHAR(17) NOT NULL,
    copies_count INT NOT NULL CHECK (copies_count > 0 AND copies_count <= 1000),
    PRIMARY KEY (batch, book),
    FOREIGN KEY (batch) REFERENCES received_batches(batch_number)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    FOREIGN KEY (book) REFERENCES books(ISBN)
        ON DELETE RESTRICT ON UPDATE CASCADE
);

CREATE TABLE IF NOT EXISTS books_ordered (
    order_number INT NOT NULL,
    book VARCHAR(17) NOT NULL,
    copies_count INT NOT NULL CHECK (copies_count > 0 AND copies_count <= 1000),
    PRIMARY KEY (order_number, book),
    FOREIGN KEY (order_number) REFERENCES orders(order_number)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    FOREIGN KEY (book) REFERENCES books(ISBN)
        ON DELETE RESTRICT ON UPDATE CASCADE
);

-- Хранимые процедуры

-- 1. Списание книг со склада филиала (из партий)
DELIMITER //

CREATE PROCEDURE IF NOT EXISTS sp_reduce_stock_by_order(p_order_number INT)
BEGIN
    DECLARE done INT DEFAULT 0;
    DECLARE cur_book_isbn VARCHAR(17);
    DECLARE cur_needed_qty INT;
    DECLARE v_branch_id INT;

    -- курсор по книгам в данном заказе
    DECLARE cur_order_items CURSOR FOR 
        SELECT book, copies_count FROM books_ordered WHERE order_number = p_order_number;
    DECLARE CONTINUE HANDLER FOR NOT FOUND SET done = 1;

    -- узнаем филиал заказа
    SELECT branch INTO v_branch_id FROM orders WHERE order_number = p_order_number;

    OPEN cur_order_items;
    book_loop: LOOP
        FETCH cur_order_items INTO cur_book_isbn, cur_needed_qty;
        IF done THEN LEAVE book_loop; END IF;

        -- внутренний блок для списания конкретной книги из партий филиала
        block2: BEGIN
            DECLARE batch_done INT DEFAULT 0;
            DECLARE v_batch_id INT;
            DECLARE v_available_qty INT;
            -- ищем партии этого филиала, где есть эта книга, по возрастанию номера партии
            DECLARE cur_batches CURSOR FOR 
                SELECT br.batch, br.copies_count 
                FROM books_received br
                JOIN received_batches rb ON br.batch = rb.batch_number
                WHERE rb.branch = v_branch_id AND br.book = cur_book_isbn AND br.copies_count > 0
                ORDER BY br.batch ASC;
            DECLARE CONTINUE HANDLER FOR NOT FOUND SET batch_done = 1;

            OPEN cur_batches;
            batch_loop: LOOP
                FETCH cur_batches INTO v_batch_id, v_available_qty;
                IF batch_done OR cur_needed_qty <= 0 THEN LEAVE batch_loop; END IF;

                IF v_available_qty <= cur_needed_qty THEN
                    -- списываем всю доступную книгу из партии
                    UPDATE books_received SET copies_count = 0 
                    WHERE batch = v_batch_id AND book = cur_book_isbn;
                    SET cur_needed_qty = cur_needed_qty - v_available_qty;
                ELSE
                    -- списываем только часть
                    UPDATE books_received SET copies_count = copies_count - cur_needed_qty 
                    WHERE batch = v_batch_id AND book = cur_book_isbn;
                    SET cur_needed_qty = 0;
                END IF;
            END LOOP batch_loop;
            CLOSE cur_batches;
        END block2;
    END LOOP book_loop;
    CLOSE cur_order_items;
END //
DELIMITER ;

-- 2. Обновление профиля клиента (ФИО + Дата Рождения)
DELIMITER //
CREATE PROCEDURE IF NOT EXISTS sp_update_client_data(
    p_phone VARCHAR(12),
    p_first VARCHAR(50),
    p_last VARCHAR(50),
    p_patronymic VARCHAR(50),
    p_birth DATE
)
BEGIN
    UPDATE users SET first_name = p_first, last_name = p_last, patronymic = p_patronymic 
    WHERE phone_number = p_phone;

    UPDATE customers SET birth_date = p_birth 
    WHERE phone_number = p_phone;
END //
DELIMITER ;

-- 3. Смена статуса заказа
DELIMITER //
CREATE PROCEDURE IF NOT EXISTS sp_change_order_status_by_employee(
    p_order_id INT,
    p_employee_phone VARCHAR(12),
    p_new_status VARCHAR(20)
)
BEGIN
    IF p_new_status = 'issued' THEN
        UPDATE orders 
        SET order_status = 'issued', 
            employee = p_employee_phone, 
            issue_timestamp = CURRENT_TIMESTAMP
        WHERE order_number = p_order_id;
    ELSE
        UPDATE orders SET order_status = p_new_status WHERE order_number = p_order_id;
    END IF;
END //
DELIMITER ;

-- 4. Обновление статуса заказа (in delivery -> forming)
DELIMITER //

CREATE PROCEDURE IF NOT EXISTS sp_recheck_delivery_orders(p_branch_id INT)
BEGIN
    DECLARE done INT DEFAULT 0;
    DECLARE v_order_id INT;

    -- курсор для поиска всех заказов в статусе 'in delivery' для конкретного филиала
    DECLARE cur_pending_orders CURSOR FOR 
        SELECT order_number FROM orders 
        WHERE branch = p_branch_id AND order_status = 'in delivery'
        ORDER BY order_number ASC; -- сначала пытаемся собрать более старые заказы

    DECLARE CONTINUE HANDLER FOR NOT FOUND SET done = 1;

    OPEN cur_pending_orders;
    order_loop: LOOP
        FETCH cur_pending_orders INTO v_order_id;
        IF done THEN LEAVE order_loop; END IF;

        -- проверяем, хватает ли остатков по всем книгам в заказе
        -- условие: для каждой книги в заказе сумма остатков во всех партиях филиала должна быть >= требуемому количеству
        IF NOT EXISTS (
            SELECT 1 
            FROM books_ordered bo
            WHERE bo.order_number = v_order_id
            AND bo.copies_count > (
                -- подзапрос: считаем общую сумму конкретной книги во всех партиях филиала
                SELECT IFNULL(SUM(br.copies_count), 0)
                FROM books_received br
                JOIN received_batches rb ON br.batch = rb.batch_number
                WHERE rb.branch = p_branch_id AND br.book = bo.book
            )
        ) THEN
            -- если мы здесь (NOT EXISTS не сработал), значит по ВСЕМ партиям книг достаточно

            -- 1. обновляем статус заказа
            UPDATE orders SET order_status = 'forming' WHERE order_number = v_order_id;

            -- 2. вызываем процедуру списания, 
            CALL sp_reduce_stock_by_order(v_order_id);

        END IF;
    END LOOP order_loop;
    CLOSE cur_pending_orders;
END //

DELIMITER ;

-- Триггеры

-- 1. Проверка обязательности ФИ работника филиала
DELIMITER //
CREATE TRIGGER IF NOT EXISTS trg_check_employee_fi
BEFORE INSERT ON employees
FOR EACH ROW
BEGIN
    DECLARE v_first_name VARCHAR(50);
    DECLARE v_last_name VARCHAR(50);

    -- Проверяем ФИ в таблице users
    SELECT first_name, last_name INTO v_first_name, v_last_name
    FROM users 
    WHERE phone_number = NEW.phone_number;

    IF v_first_name IS NULL OR v_last_name IS NULL THEN
        SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'Работник филиала обязательно должен иметь имя и фамилию';
    END IF;
END //
DELIMITER ;

-- 2. Обнаружение новых партий в филиалы с in delivery заказами
DELIMITER //

CREATE TRIGGER IF NOT EXISTS trg_new_batch_arrival
AFTER INSERT ON books_received
FOR EACH ROW
BEGIN
    DECLARE v_branch_id INT;

    -- получаем ID филиала, в который пришла партия
    SELECT branch INTO v_branch_id 
    FROM received_batches 
    WHERE batch_number = NEW.batch;

    -- если в этом филиале есть хоть один заказ 'in delivery', запускаем процедуру проверки
    IF EXISTS (SELECT 1 FROM orders WHERE branch = v_branch_id AND order_status = 'in delivery') THEN
        CALL sp_recheck_delivery_orders(v_branch_id);
    END IF;
END //

DELIMITER ;

-- Проверка даты рождения при создании и обновлении клиента (MySQL не допускает curdate внутри check)
DELIMITER //
CREATE TRIGGER IF NOT EXISTS check_birth_date_insert
BEFORE INSERT ON customers
FOR EACH ROW
BEGIN
    IF NEW.birth_date < '1900-01-01' OR NEW.birth_date > CURDATE() THEN
        SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'Дата рождения должна быть от 1900-01-01 до текущей';
    END IF;
END;//
DELIMITER ;

DELIMITER //
CREATE TRIGGER IF NOT EXISTS check_birth_date_update
BEFORE UPDATE ON customers
FOR EACH ROW
BEGIN
    IF NEW.birth_date < '1900-01-01' OR NEW.birth_date > CURDATE() THEN
        SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'Дата рождения должна быть от 1900-01-01 до текущей';
    END IF;
END;//
DELIMITER ;

-- Проверка даты поступления партии при добавлении и обновлении

DELIMITER //

CREATE TRIGGER IF NOT EXISTS check_received_batches_insert
BEFORE INSERT ON received_batches
FOR EACH ROW
BEGIN
    IF NEW.date_receipt < '2026-02-01' OR NEW.date_receipt > CURDATE() THEN
        SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'Дата поступления не может быть позже текущей даты';
    END IF;
END;//

DELIMITER ;

DELIMITER //

CREATE TRIGGER IF NOT EXISTS check_received_batches_update
BEFORE UPDATE ON received_batches
FOR EACH ROW
BEGIN
    IF NEW.date_receipt < '2026-02-01' OR NEW.date_receipt > CURDATE() THEN
        SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'Дата поступления не может быть позже текущей даты';
    END IF;
END;//

DELIMITER ;

-- Проверка даты издания книги при добавлении и обновлении

DELIMITER //

CREATE TRIGGER IF NOT EXISTS check_books_insert
BEFORE INSERT ON books
FOR EACH ROW
BEGIN
    IF NEW.publication_year < '1000' OR NEW.publication_year > YEAR(CURDATE()) THEN
        SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'Год публикации не может быть позже текущего года';
    END IF;
END;//

DELIMITER ;

DELIMITER //

CREATE TRIGGER IF NOT EXISTS check_books_update
BEFORE UPDATE ON books
FOR EACH ROW
BEGIN
    IF NEW.publication_year < '1000' OR NEW.publication_year > YEAR(CURDATE()) THEN
        SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'Год публикации не может быть позже текущего года';
    END IF;
END;//

DELIMITER ;

-- Обнаружение новых forming заказов

DELIMITER //

CREATE TRIGGER IF NOT EXISTS trg_after_order_insert_forming
AFTER INSERT ON orders
FOR EACH ROW
BEGIN
    IF NEW.order_status = 'forming' THEN -- логика списания книг со склада
        CALL sp_reduce_stock_by_order(NEW.order_number);
    END IF;
END //

DELIMITER ;

-- Данные БД

-- Пользователи
INSERT INTO users (phone_number, first_name, last_name, patronymic) VALUES
('+79261112201', 'Иван', 'Петров', 'Сергеевич'),
('+79261112202', 'Мария', 'Иванова', 'Алексеевна'),
('+79261112203', 'Алексей', 'Сидоров', 'Николаевич'),
('+79261112204', 'Ольга', 'Козлова', 'Дмитриевна'),
('+79261112205', 'Дмитрий', 'Морозов', 'Иванович'),
('+79261112206', 'Екатерина', 'Смирнова', 'Андреевна'),
('+79261112207', 'Сергей', 'Кузнецов', 'Владимирович'),
('+79261112208', 'Анна', 'Васильева', 'Петровна'),
('+79261112209', 'Павел', 'Михайлов', NULL),
('+79261112210', 'Татьяна', 'Новикова', 'Дмитриевна'),
('+79260000001', 'Андрей', 'Соколов', 'Игоревич'),
('+79260000002', 'Елена', 'Козлова', 'Викторовна'),
('+79260000003', 'Владимир', 'Морозов', 'Павлович'),
('+79260000004', 'Наталья', 'Волкова', 'Сергеевна'),
('+79260000005', 'Константин', 'Белов', 'Андреевич'),
('+79260000006', 'Галина', 'Зайцева', 'Николаевна'),
('+79260000007', 'Максим', 'Соловьёв', 'Владимирович'),
('+79260000008', 'Яна', 'Григорьева', 'Олеговна'),
('+79260000009', 'Роман', 'Тимофеев', NULL),
('+79260000010', 'Оксана', 'Фёдорова', 'Алексеевна');

-- Филиалы
INSERT INTO branches (branch_address) VALUES
('ул. Ленина, д. 10, Москва'),
('пр. Мира, д. 25, Санкт-Петербург'),
('ул. Гагарина, д. 5, Казань'),
('ул. Советская, д. 15, Новосибирск'),
('ул. Пушкина, д. 8, Екатеринбург'),
('ул. Московская, д. 30, Нижний Новгород'),
('ул. Кирова, д. 12, Самара'),
('пр. Ленина, д. 45, Челябинск'),
('ул. Октябрьская, д. 7, Омск'),
('ул. Гоголя, д. 22, Ростов-на-Дону');

-- Клиенты
INSERT INTO customers (phone_number, birth_date) VALUES
('+79261112201', '1985-03-15'),
('+79261112202', '1990-07-22'),
('+79261112203', '1978-11-05'),
('+79261112204', '2000-01-10'),
('+79261112205', '1995-06-18'),
('+79261112206', '1987-09-30'),
('+79261112207', '2002-12-25'),
('+79261112208', '1993-04-05'),
('+79261112209', '1996-03-17'),
('+79261112210', '2004-07-23');

-- Сотрудники
INSERT INTO employees (phone_number, branch) VALUES
('+79260000001', 1),
('+79260000002', 2),
('+79260000003', 3),
('+79260000004', 4),
('+79260000005', 5),
('+79260000006', 6),
('+79260000007', 7),
('+79260000008', 8),
('+79260000009', 9),
('+79260000010', 10);

-- Книги
INSERT INTO books (ISBN, book_name, book_description, cost, publisher_name, publication_year, 
                   age_restriction, pressrun, type_cover, book_weight, page_count, 
                   book_length, book_width, book_thickness) VALUES
('978-5-17-000001-0', 'Война и мир', 'Роман-эпопея Л. Толстого', 899.99, 'АСТ', 2023, 16, 5000, 'hardcover', 1200, 1300, 24.0, 17.0, 5.5),
('978-5-04-000002-0', 'Java. Полное руководство', 'Г. Шилдт', 1499.99, 'Эксмо', 2024, 12, 3000, 'softcover', 850, 800, 26.0, 18.0, 4.0),
('978-5-17-000003-0', 'Анна Каренина', 'Роман Л. Толстого', 799.50, 'АСТ', 2022, 16, 4000, 'hardcover', 950, 900, 23.0, 16.5, 4.8),
('978-5-04-000004-0', 'Преступление и наказание', 'Ф. Достоевский', 699.50, 'Эксмо', 2023, 16, 6000, 'hardcover', 800, 700, 22.0, 16.0, 4.5),
('978-5-17-000005-0', 'Алгоритмы на Java', 'Г. Шилдт', 1299.00, 'АСТ', 2024, 12, 2500, 'softcover', 950, 900, 25.0, 17.5, 4.2),
('978-5-04-000006-0', 'Идиот', 'Ф. Достоевский', 749.99, 'Эксмо', 2022, 16, 3500, 'hardcover', 780, 680, 23.0, 16.0, 4.0),
('978-5-17-000007-0', 'SQL. Базовый курс', 'Дж. Грофф / П. Вайнберг', 1099.00, 'АСТ', 2025, 12, 4000, 'softcover', 700, 500, 24.0, 17.0, 3.0),
('978-5-04-000008-0', 'Мастер и Маргарита', 'М. Булгаков', 849.00, 'Эксмо', 2023, 16, 5000, 'hardcover', 880, 750, 22.5, 16.5, 4.8),
('978-5-17-000009-0', 'Python. Полное руководство', 'М. Лутц', 1599.99, 'АСТ', 2025, 12, 3000, 'softcover', 1000, 950, 26.0, 18.0, 5.0),
('978-5-04-000010-0', 'Тихий Дон', 'М. Шолохов', 999.00, 'Эксмо', 2021, 16, 2000, 'hardcover', 1100, 1100, 24.0, 17.5, 6.0),
('978-5-17-000011-0', 'Капитанская дочка', 'А. Пушкин', 599.00, 'АСТ', 2024, 12, 3500, 'softcover', 500, 400, 21.0, 14.5, 3.2),
('978-5-04-000012-0', 'Евгений Онегин', 'А. Пушкин', 649.00, 'Эксмо', 2023, 12, 4000, 'hardcover', 600, 450, 22.0, 15.0, 3.5),
('978-5-17-000013-0', 'Ревизор', 'Н. Гоголь', 549.00, 'АСТ', 2023, 16, 3000, 'softcover', 400, 300, 20.0, 14.0, 2.8),
('978-5-04-000014-0', 'SQL и реляционные базы данных', 'К. Дейт / Дж. Грофф', 1399.00, 'Эксмо', 2025, 12, 2000, 'hardcover', 900, 700, 25.0, 17.0, 4.5),
('978-5-17-000015-0', 'Python для анализа данных', 'У. Маккинни / М. Лутц', 1699.00, 'АСТ', 2025, 12, 2500, 'softcover', 1100, 1000, 26.0, 18.0, 5.2);

-- Авторы
INSERT INTO author_names (author_name) VALUES
('Лев Толстой'),
('Герберт Шилдт'),
('Фёдор Достоевский'),
('Джеймс Грофф'),
('Михаил Булгаков'),
('Михаил Шолохов'),
('Марк Лутц'),
('Александр Пушкин'),
('Николай Гоголь'),
('Кристофер Дейт'),
('Уэс Маккинни'),
('Пол Вайнберг');

-- Жанры
INSERT INTO genre_names (genre_name) VALUES
('Художественная литература'),
('Техническая литература'),
('Учебная литература'),
('Фантастика'),
('Детектив'),
('Историческая литература'),
('Научная литература');

-- Поджанры
INSERT INTO subgenre_names (subgenre_name) VALUES
('Русская классика'),
('Программирование'),
('Роман'),
('Мистика'),
('Детективный роман'),
('Современная проза'),
('Машинное обучение'),
('Базы данных');

-- Связи книг с авторами
INSERT INTO book_authors (book, author) VALUES
-- Толстой: 2 книги
('978-5-17-000001-0', 1), ('978-5-17-000003-0', 1),
-- Шилдт: 2 книги
('978-5-04-000002-0', 2), ('978-5-17-000005-0', 2),
-- Достоевский: 2 книги
('978-5-04-000004-0', 3), ('978-5-04-000006-0', 3),
-- SQL. Базовый курс - Грофф + Вайнберг) — 2 автора
('978-5-17-000007-0', 4), ('978-5-17-000007-0', 12),
-- Булгаков: 1 книга
('978-5-04-000008-0', 5),
-- Шолохов: 1 книга
('978-5-04-000010-0', 6),
-- Пушкин: 2 книги
('978-5-17-000011-0', 8), ('978-5-04-000012-0', 8),
-- Гоголь: 1 книга
('978-5-17-000013-0', 9),
-- SQL и реляционные БД (Дейт + Грофф) — 2 автора
('978-5-04-000014-0', 10), ('978-5-04-000014-0', 4),
-- Python для анализа данных (Маккинни + Лутц) — 2 автора
('978-5-17-000015-0', 11), ('978-5-17-000015-0', 7),
-- Python. Полное руководство (Лутц) — 1 автор
('978-5-17-000009-0', 7);


-- Связи книг с жанрами
INSERT INTO book_genres (book, genre) VALUES
-- Война и мир - Художественная литература (1)
('978-5-17-000001-0', 1),
-- Java. Полное руководство - Техническая литература (2)
('978-5-04-000002-0', 2),
-- Анна Каренина - Художественная литература (1)
('978-5-17-000003-0', 1),
-- Преступление и наказание - Художественная литература (1)
('978-5-04-000004-0', 1),
-- Алгоритмы на Java - Техническая литература (2) + Учебная литература (3)
('978-5-17-000005-0', 2), ('978-5-17-000005-0', 3),
-- Идиот - Художественная литература (1)
('978-5-04-000006-0', 1),
-- SQL. Базовый курс - Техническая литература (2) + Учебная литература (3)
('978-5-17-000007-0', 2), ('978-5-17-000007-0', 3),
-- Мастер и Маргарита - Художественная литература (1) + Фантастика (4)
('978-5-04-000008-0', 1), ('978-5-04-000008-0', 4),
-- Python. Полное руководство - Техническая литература (2)
('978-5-17-000009-0', 2),
-- Тихий Дон - Художественная литература (1) + Историческая литература (6)
('978-5-04-000010-0', 1), ('978-5-04-000010-0', 6),
-- Капитанская дочка - Художественная литература (1) + Историческая литература (6)
('978-5-17-000011-0', 1), ('978-5-17-000011-0', 6),
-- Евгений Онегин - Художественная литература (1)
('978-5-04-000012-0', 1),
-- Ревизор - Художественная литература (1)
('978-5-17-000013-0', 1),
-- SQL и реляционные базы данных - Техническая литература (2)
('978-5-04-000014-0', 2),
-- Python для анализа данных - Техническая литература (2) + Научная литература (7)
('978-5-17-000015-0', 2), ('978-5-17-000015-0', 7);

-- Связи книг с поджанрами
INSERT INTO book_subgenres (book, subgenre) VALUES
-- Война и мир - Русская классика (1) + Роман (3)
('978-5-17-000001-0', 1), ('978-5-17-000001-0', 3),
-- Java. Полное руководство - Программирование (2)
('978-5-04-000002-0', 2),
-- Анна Каренина - Русская классика (1) + Роман (3)
('978-5-17-000003-0', 1), ('978-5-17-000003-0', 3),
-- Преступление и наказание - Русская классика (1) + Роман (3)
('978-5-04-000004-0', 1), ('978-5-04-000004-0', 3),
-- Алгоритмы на Java - Программирование (2)
('978-5-17-000005-0', 2),
-- Идиот - Русская классика (1) + Роман (3)
('978-5-04-000006-0', 1), ('978-5-04-000006-0', 3),
-- SQL. Базовый курс - Базы данных (8) + Программирование (2)
('978-5-17-000007-0', 8), ('978-5-17-000007-0', 2),
-- Мастер и Маргарита - Русская классика (1) + Мистика (4)
('978-5-04-000008-0', 1), ('978-5-04-000008-0', 4),
-- Python. Полное руководство - Программирование (2)
('978-5-17-000009-0', 2),
-- Тихий Дон - Роман (3)
('978-5-04-000010-0', 3),
-- Капитанская дочка - Русская классика (1)
('978-5-17-000011-0', 1),
-- Евгений Онегин - Русская классика (1) + Роман (3)
('978-5-04-000012-0', 1), ('978-5-04-000012-0', 3),
-- Ревизор - Русская классика (1)
('978-5-17-000013-0', 1),
-- SQL и реляционные базы данных - Базы данных (8) + Программирование (2)
('978-5-04-000014-0', 8), ('978-5-04-000014-0', 2),
-- Python для анализа данных - Машинное обучение (7) + Программирование (2)
('978-5-17-000015-0', 7), ('978-5-17-000015-0', 2);

-- Партии
INSERT INTO received_batches (date_receipt, branch) VALUES
('2026-02-15', 1), ('2026-03-10', 1),
('2026-02-20', 2), ('2026-03-15', 2),
('2026-02-21', 3), ('2026-04-01', 3),
('2026-02-24', 4), ('2026-04-05', 4),
('2026-02-26', 5), ('2026-04-10', 5),
('2026-03-01', 6), ('2026-04-15', 6),
('2026-03-05', 7), ('2026-04-20', 7),
('2026-03-12', 8), ('2026-04-25', 8),
('2026-03-18', 9), ('2026-05-01', 9),
('2026-03-25', 10), ('2026-05-05', 10);

-- Книги в партиях
INSERT INTO books_received (batch, book, copies_count) VALUES
-- Филиал 1: партия 1 (3 книги), партия 2 (2 книги)
(1, '978-5-17-000001-0', 10), (1, '978-5-04-000002-0', 8), (1, '978-5-17-000011-0', 12),
(2, '978-5-04-000004-0', 15), (2, '978-5-17-000003-0', 10),
-- Филиал 2: партия 3 (2 книги), партия 4 (1 книга)
(3, '978-5-04-000008-0', 20), (3, '978-5-17-000005-0', 6),
(4, '978-5-04-000006-0', 14),
-- Филиал 3: партия 5 (3 книги), партия 6 (1 книга)
(5, '978-5-17-000001-0', 8), (5, '978-5-04-000010-0', 10), (5, '978-5-17-000009-0', 5),
(6, '978-5-04-000012-0', 18),
-- Филиал 4: партия 7 (1 книга), партия 8 (2 книги)
(7, '978-5-17-000013-0', 25),
(8, '978-5-04-000014-0', 7), (8, '978-5-17-000015-0', 9),
-- Филиал 5: партия 9 (3 книги), партия 10 (2 книги)
(9, '978-5-04-000002-0', 12), (9, '978-5-17-000007-0', 10), (9, '978-5-04-000012-0', 8),
(10, '978-5-17-000001-0', 15), (10, '978-5-04-000008-0', 5),
-- Филиал 6: партия 11 (2 книги), партия 12 (1 книга)
(11, '978-5-17-000003-0', 10), (11, '978-5-17-000009-0', 8),
(12, '978-5-04-000004-0', 20),
-- Филиал 7: партия 13 (3 книги), партия 14 (1 книга)
(13, '978-5-04-000006-0', 12), (13, '978-5-17-000011-0', 10), (13, '978-5-17-000005-0', 6),
(14, '978-5-04-000010-0', 15),
-- Филиал 8: партия 15 (1 книга), партия 16 (3 книги)
(15, '978-5-17-000013-0', 30),
(16, '978-5-04-000014-0', 10), (16, '978-5-17-000015-0', 8), (16, '978-5-04-000008-0', 7),
-- Филиал 9: партия 17 (2 книги), партия 18 (2 книги)
(17, '978-5-17-000001-0', 14), (17, '978-5-04-000002-0', 10),
(18, '978-5-04-000012-0', 10), (18, '978-5-17-000009-0', 6),
-- Филиал 10: партия 19 (2 книги), партия 20 (3 книги)
(19, '978-5-04-000004-0', 12), (19, '978-5-17-000003-0', 9),
(20, '978-5-17-000007-0', 15), (20, '978-5-04-000006-0', 8), (20, '978-5-17-000011-0', 10);