-- 1. Содержимое каждого филиала по книгам
USE bookstore;

SELECT 
    b.branch_number AS '№ филиала',
    b.branch_address AS 'Адрес филиала',
    bk.ISBN AS 'ISBN',
    bk.book_name AS 'Название книги',
    GROUP_CONCAT(DISTINCT a.author_name SEPARATOR ', ') AS 'Авторы',
    SUM(br.copies_count) AS 'Количество экземпляров',
    bk.cost AS 'Цена (руб.)',
    bk.publisher_name AS 'Издатель',
    bk.publication_year AS 'Год издания'
FROM branches b
JOIN received_batches rb ON b.branch_number = rb.branch
JOIN books_received br ON rb.batch_number = br.batch
JOIN books bk ON br.book = bk.ISBN
LEFT JOIN book_authors ba ON bk.ISBN = ba.book
LEFT JOIN author_names a ON ba.author = a.author_id
WHERE br.copies_count > 0
GROUP BY b.branch_number, b.branch_address, bk.ISBN, bk.book_name, bk.cost, bk.publisher_name, bk.publication_year
HAVING SUM(br.copies_count) > 0
ORDER BY b.branch_number, bk.book_name;

-- 2. Вывод всех заказов с детальной информацией
USE bookstore;

SELECT 
    o.order_number AS '№ заказа',
    CASE o.order_status
        WHEN 'in delivery' THEN 'В доставке'
        WHEN 'forming' THEN 'Формируется'
        WHEN 'ready for issue' THEN 'Готов к выдаче'
        WHEN 'issued' THEN 'Выдан'
        ELSE o.order_status
    END AS 'Статус',
    o.cost AS 'Стоимость (руб.)',
    o.payment_method AS 'Способ оплаты',
    CONCAT(u.last_name, ' ', u.first_name, COALESCE(CONCAT(' ', u.patronymic), '')) AS 'Клиент',
    u.phone_number AS 'Телефон клиента',
    b.branch_address AS 'Филиал',
    CONCAT(eu.last_name, ' ', eu.first_name, COALESCE(CONCAT(' ', eu.patronymic), '')) AS 'Сотрудник',
    o.issue_timestamp AS 'Дата выдачи',
    o.customer AS 'ID клиента'
FROM orders o
JOIN customers c ON o.customer = c.phone_number
JOIN users u ON c.phone_number = u.phone_number
JOIN branches b ON o.branch = b.branch_number
LEFT JOIN employees e ON o.employee = e.phone_number
LEFT JOIN users eu ON e.phone_number = eu.phone_number
ORDER BY o.order_number DESC;

-- 3. Вывод всех заказанных книг (детальный список)
USE bookstore;

SELECT 
    o.order_number AS '№ заказа',
    CASE o.order_status
        WHEN 'in delivery' THEN 'В доставке'
        WHEN 'forming' THEN 'Формируется'
        WHEN 'ready for issue' THEN 'Готов к выдаче'
        WHEN 'issued' THEN 'Выдан'
        ELSE o.order_status
    END AS 'Статус заказа',
    b.ISBN AS 'ISBN',
    b.book_name AS 'Название книги',
    GROUP_CONCAT(DISTINCT a.author_name SEPARATOR ', ') AS 'Авторы',
    bo.copies_count AS 'Кол-во экземпляров',
    b.cost AS 'Цена за шт. (руб.)',
    (bo.copies_count * b.cost) AS 'Сумма (руб.)',
    CONCAT(u.last_name, ' ', u.first_name) AS 'Клиент',
    br.branch_address AS 'Филиал'
FROM books_ordered bo
JOIN orders o ON bo.order_number = o.order_number
JOIN books b ON bo.book = b.ISBN
LEFT JOIN book_authors ba ON b.ISBN = ba.book
LEFT JOIN author_names a ON ba.author = a.author_id
JOIN customers c ON o.customer = c.phone_number
JOIN users u ON c.phone_number = u.phone_number
JOIN branches br ON o.branch = br.branch_number
GROUP BY bo.order_number, bo.book, bo.copies_count, 
         b.ISBN, b.book_name, b.cost, 
         o.order_status, u.last_name, u.first_name, br.branch_address
ORDER BY o.order_number DESC, b.book_name;