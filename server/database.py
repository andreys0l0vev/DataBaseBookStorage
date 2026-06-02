from sqlalchemy import create_engine, text, URL
from sqlalchemy.pool import QueuePool
from typing import Dict, List, Any, Optional, Tuple
import logging

logging.basicConfig(level=logging.INFO)
logger = logging.getLogger(__name__)

class DatabaseManager:
    def __init__(self, host: str, user: str, password: str, database: str, port: int = 3306):
        # URL (который сам обработает спецсимволы в пароле)
        url_object = URL.create(
            "mysql+pymysql",
            username=user,
            password=password,
            host=host,
            port=port,
            database=database,
            query={"charset": "utf8mb4"},
        )

        self.engine = create_engine(
            url_object,
            poolclass=QueuePool,
            pool_size=10,
            max_overflow=20,
            pool_pre_ping=True
        )
    # выполнение хранимой процедуры
    def _execute_procedure(self, proc_name: str, params: Dict[str, Any]) -> Tuple[bool, str, Optional[List[Dict]]]:
        try:
            with self.engine.connect() as conn:
                # вызов процедуры с параметрами
                placeholders = ", ".join([f":{key}" for key in params.keys()])
                proc_call = f"CALL {proc_name}({placeholders})"

                result = conn.execute(text(proc_call), params)
                conn.commit()

                # если процедура возвращает результат (SELECT)
                if result.returns_rows:
                    rows = result.fetchall()
                    columns = result.keys()
                    data = [dict(zip(columns, row)) for row in rows]
                    return True, "OK", data

                return True, "OK", None

        except Exception as e:
            error_msg = str(e)
            logger.error(f"Ошибка при выполнении процедуры {proc_name}: {error_msg}")
            return False, error_msg, None

    # выполнение SQL запроса
    def _execute_query(self, query: str, params: Dict[str, Any] = None) -> Tuple[bool, str, Optional[List[Dict]]]:
        try:
            with self.engine.connect() as conn:
                result = conn.execute(text(query), params or {})
                conn.commit()

                if result.returns_rows:
                    rows = result.fetchall()
                    columns = result.keys()
                    data = [dict(zip(columns, row)) for row in rows]
                    return True, "OK", data

                return True, "OK", None

        except Exception as e:
            error_msg = str(e)
            logger.error(f"Ошибка при выполнении запроса: {error_msg}")
            return False, error_msg, None

    # извлечение сообщения об ошибке от БД в понятном виде
    def _parse_db_error(self, error_msg: str) -> str:
        # ищем кастомные сообщения из SIGNAL
        if "SIGNAL" in error_msg or "MESSAGE_TEXT" in error_msg:
            # Извлекаем текст после последнего SIGNAL или сообщение в кавычках
            import re
            match = re.search(r"MESSAGE_TEXT\s*=\s*['\"]([^'\"]+)['\"]", error_msg)
            if match:
                return match.group(1)

        # стандартные ошибки
        if "Duplicate entry" in error_msg:
            return "Такая запись уже существует"
        if "foreign key constraint fails" in error_msg:
            return "Нарушение целостности данных (ссылка на несуществующую запись)"
        if "check constraint" in error_msg.lower():
            return "Данные не проходят проверку ограничений"

        return f"Ошибка базы данных: {error_msg[:200]}"

    # SQL запросы к БД

    # регистрация клиента
    def register_client(self, phone_number: str, first_name: str = None, last_name: str = None, patronymic: str = None, birth_date: str = None) -> Tuple[bool, str]:
        try:
            with self.engine.connect() as conn:
                # начинаем транзакцию
                trans = conn.begin()
                try:
                    # вставляем пользователя
                    insert_user = text("""
                        INSERT INTO users (phone_number, first_name, last_name, patronymic)
                        VALUES (:phone, :first, :last, :patronymic)
                    """)
                    conn.execute(insert_user, {
                        "phone": phone_number,
                        "first": first_name,
                        "last": last_name,
                        "patronymic": patronymic
                    })

                    # вставляем клиента
                    insert_customer = text("""
                        INSERT INTO customers (phone_number, birth_date)
                        VALUES (:phone, :birth)
                    """)
                    conn.execute(insert_customer, {
                        "phone": phone_number,
                        "birth": birth_date
                    })

                    trans.commit()
                    return True, "Клиент успешно зарегистрирован"

                except Exception as e:
                    trans.rollback()
                    raise e

        except Exception as e:
            error_msg = self._parse_db_error(str(e))
            return False, error_msg

    # вход клиента
    def login_client(self, phone_number: str) -> Tuple[bool, str, Optional[Dict]]:
        query = """
            SELECT u.phone_number, u.first_name, u.last_name, u.patronymic, 
                   c.birth_date
            FROM users u
            JOIN customers c ON u.phone_number = c.phone_number
            WHERE u.phone_number = :phone
        """
        success, msg, data = self._execute_query(query, {"phone": phone_number})
        if success and data:
            return True, "Успешный вход", data[0]
        elif success:
            return False, "Клиент с таким номером не найден", None
        else:
            return False, msg, None

    # вход работника филиала
    def login_employee(self, phone_number: str) -> Tuple[bool, str, Optional[Dict]]:
        query = """
            SELECT u.phone_number, u.first_name, u.last_name, u.patronymic,
                   e.branch
            FROM users u
            JOIN employees e ON u.phone_number = e.phone_number
            WHERE u.phone_number = :phone
        """
        success, msg, data = self._execute_query(query, {"phone": phone_number})
        if success and data:
            return True, "Успешный вход", data[0]
        elif success:
            return False, "Работник с таким номером не найден", None
        else:
            return False, msg, None

    # обновление данных клиента (ФИО или даты рождения)
    def update_client_data(self, phone_number: str, first_name: str, last_name: str, patronymic: str, birth_date: str) -> Tuple[bool, str]:
        success, msg, _ = self._execute_procedure("sp_update_client_data", {
            "p_phone": phone_number,
            "p_first": first_name,
            "p_last": last_name,
            "p_patronymic": patronymic,
            "p_birth": birth_date
        })
        return success, msg if not success else "Данные успешно обновлены"

    # получение списка всех книг (с учётом возрастных ограничений)
    def get_books(self, phone_number: str, title: str = None, authors: List[str] = None, genres: List[str] = None, subgenres: List[str] = None) -> Tuple[bool, str, Optional[List[Dict]]]:
        # сначала получаем дату рождения клиента для проверки возраста
        success, msg, client_data = self._execute_query(
            "SELECT birth_date FROM customers WHERE phone_number = :phone",
            {"phone": phone_number}
        )

        if not success or not client_data:
            return False, "Клиент не найден", None

        birth_date = client_data[0]["birth_date"]

        # вычисляем возраст
        from datetime import date
        today = date.today()
        if birth_date is None:
            age = 12
        else:
            age = today.year - birth_date.year - ((today.month, today.day) < (birth_date.month, birth_date.day))

        # строим запрос с фильтрами
        query = """
            SELECT b.ISBN, b.book_name, b.book_description, b.cost, b.publication_year, b.age_restriction, b.publisher_name, b.pressrun, b.type_cover, b.book_weight, b.page_count, b.book_length, b.book_width, b.book_thickness,
                   GROUP_CONCAT(DISTINCT a.author_name SEPARATOR ', ') as authors_list,
                   GROUP_CONCAT(DISTINCT g.genre_name SEPARATOR ', ') as genres_list
            FROM books b
            LEFT JOIN book_authors ba ON b.ISBN = ba.book
            LEFT JOIN author_names a ON ba.author = a.author_id
            LEFT JOIN book_genres bg ON b.ISBN = bg.book
            LEFT JOIN genre_names g ON bg.genre = g.genre_id
            LEFT JOIN book_subgenres bs ON b.ISBN = bs.book
            LEFT JOIN subgenre_names s ON bs.subgenre = s.subgenre_id
            WHERE b.age_restriction <= :age
        """
        params = {"age": age}

        # фильтры
        if title:
            query += " AND b.book_name LIKE :title"
            params["title"] = f"%{title}%"

        # Поиск ИЛИ (IN) для авторов, жанров и поджанров
        if authors:
            query += " AND a.author_name IN :authors"
            params["authors"] = tuple(authors)

        if genres:
            query += " AND g.genre_name IN :genres"
            params["genres"] = tuple(genres)

        if subgenres:
            query += " AND s.subgenre_name IN :subgenres"
            params["subgenres"] = tuple(subgenres)

        query += " GROUP BY b.ISBN"

        return self._execute_query(query, params)

    # получение списков всех авторов, жанров и поджанров
    def get_filter_data(self) -> Dict[str, List[str]]:
        authors = self._execute_query("SELECT author_name FROM author_names")[2]
        genres = self._execute_query("SELECT genre_name FROM genre_names")[2]
        subgenres = self._execute_query("SELECT subgenre_name FROM subgenre_names")[2]

        return {
            "authors": [a['author_name'] for a in authors] if authors else [],
            "genres": [g['genre_name'] for g in genres] if genres else [],
            "subgenres": [s['subgenre_name'] for s in subgenres] if subgenres else []
        }

    # получение списка всех филиалов (для клиента)
    def get_all_branches(self) -> Tuple[bool, str, Optional[List[Dict]]]:
        query = "SELECT branch_number, branch_address FROM branches ORDER BY branch_number"
        return self._execute_query(query)

    # создание заказа = добавление сформированного заказа в БД
    def create_order(self, customer_phone: str, branch_number: int, payment_method: str,
                     total_cost: float, status: str, books: List[Dict[str, Any]]) -> Tuple[bool, str, Optional[int]]:
        try:
            connection = self.engine.connect()
            trans = connection.begin()
            try:
                # Создаем заказ
                insert_order = text("""
                    INSERT INTO orders (cost, payment_method, order_status, customer, branch)
                    VALUES (:cost, :pay, :status, :cust, :branch)
                """)
                res = connection.execute(insert_order, {
                    "cost": total_cost, "pay": payment_method, "status": status,
                    "cust": customer_phone, "branch": branch_number
                })
                order_id = res.lastrowid

                # Добавляем книги
                for item in books:
                    connection.execute(text("""
                        INSERT INTO books_ordered (order_number, book, copies_count) 
                        VALUES (:oid, :isbn, :cnt)
                    """), {"oid": order_id, "isbn": item["isbn"], "cnt": item["copies_count"]})

                # ВАЖНО: Если статус 'forming', вызываем списание ПОСЛЕ добавления книг
                if status == 'forming':
                    # Отдельным вызовом, но в той же транзакции
                    proc_call = text("CALL sp_reduce_stock_by_order(:p_order_number)")
                    connection.execute(proc_call, {"p_order_number": order_id})

                trans.commit()
                return True, "Заказ успешно создан", order_id

            except Exception as e:
                trans.rollback()
                raise e
        except Exception as e:
            return False, str(e), None

    # получение данных филиала (для работника этого филиала)
    def get_employee_branch(self, employee_phone: str) -> Tuple[bool, str, Optional[Dict]]:
        query = """
            SELECT b.branch_number, b.branch_address
            FROM branches b
            JOIN employees e ON b.branch_number = e.branch
            WHERE e.phone_number = :phone
        """
        success, msg, data = self._execute_query(query, {"phone": employee_phone})
        return success, msg, data[0] if data else None

    # получение всех заказов в филиале работника
    def get_branch_orders(self, branch_number: int) -> Tuple[bool, str, Optional[List[Dict]]]:
        query = """
            SELECT o.order_number, o.cost, o.issue_timestamp, o.payment_method, 
                   o.order_status, o.customer, o.employee,
                   u.first_name, u.last_name,
                   b.branch_address,
                   GROUP_CONCAT(
                       CONCAT(bo.book, ':', bo.copies_count, ':', b2.book_name)
                       SEPARATOR '; '
                   ) as books_info
            FROM orders o
            JOIN users u ON o.customer = u.phone_number
            JOIN branches b ON o.branch = b.branch_number
            LEFT JOIN books_ordered bo ON o.order_number = bo.order_number
            LEFT JOIN books b2 ON bo.book = b2.ISBN
            WHERE o.branch = :branch
            GROUP BY o.order_number, o.cost, o.issue_timestamp, o.payment_method,
                     o.order_status, o.customer, o.employee, u.first_name, u.last_name, b.branch_address
            ORDER BY o.order_number DESC
        """
        success, msg, data = self._execute_query(query, {"branch": branch_number})

        if success and data:
            for order in data:
                # преобразуем books_info в список книг
                if order.get('books_info'):
                    books_list = []
                    for book_str in order['books_info'].split('; '):
                        parts = book_str.split(':')
                        if len(parts) == 3:
                            books_list.append({
                                'isbn': parts[0],
                                'copies_count': int(parts[1]),
                                'book_name': parts[2]
                            })
                    order['books'] = books_list
                else:
                    order['books'] = []

                # преобразуем типы данных
                if order.get('cost') is not None:
                    order['cost'] = float(order['cost'])
                if order.get('issue_timestamp') is not None:
                    order['issue_timestamp'] = str(order['issue_timestamp'])
                if order.get('branch_address') is None:
                    order['branch_address'] = "Адрес не указан"

                # формируем ФИО клиента
                first_name = order.get('first_name', '')
                last_name = order.get('last_name', '')
                if first_name and last_name:
                    order['customer_name'] = f"{last_name} {first_name}"
                else:
                    order['customer_name'] = order.get('customer', 'Неизвестный клиент')

        return success, msg, data

    # изменение статуса заказа (через хранимую процедуру)
    def change_order_status(self, order_id: int, employee_phone: str, new_status: str) -> Tuple[bool, str]:
        success, msg, _ = self._execute_procedure("sp_change_order_status_by_employee", {
            "p_order_id": order_id,
            "p_employee_phone": employee_phone,
            "p_new_status": new_status
        })
        return success, msg if not success else f"Статус заказа #{order_id} изменен на '{new_status}'"

    # получение содержимого склада = партии филиала = поступившие в этих партиях книги
    def get_branch_inventory(self, branch_number: int) -> Tuple[bool, str, Optional[Dict]]:
        try:
            # получаем данные о филиале
            branch_query = """
                SELECT branch_number, branch_address 
                FROM branches 
                WHERE branch_number = :branch
            """
            success, msg, branch_data = self._execute_query(branch_query, {"branch": branch_number})
            if not success or not branch_data:
                return False, "Филиал не найден", None

            result = {
                'branch_number': branch_data[0]['branch_number'],
                'branch_address': branch_data[0]['branch_address'],
                'batches': []
            }

            # получаем все партии филиала
            batches_query = """
                SELECT batch_number, date_receipt 
                FROM received_batches 
                WHERE branch = :branch 
                ORDER BY batch_number
            """
            success, msg, batches_data = self._execute_query(batches_query, {"branch": branch_number})
            if not success:
                return False, msg, None

            # для каждой партии получаем книги
            for batch in batches_data:
                batch_info = {
                    'batch_number': batch['batch_number'],
                    'date_receipt': str(batch['date_receipt']),
                    'books': []
                }

                # ВАЖНО: добавляем br.copies_count в SELECT!
                books_query = """
                    SELECT b.ISBN, b.book_name, b.book_description, b.cost, 
                           b.publisher_name, b.publication_year, b.age_restriction,
                           b.pressrun, b.type_cover, b.book_weight, b.page_count,
                           b.book_length, b.book_width, b.book_thickness,
                           br.copies_count,
                           GROUP_CONCAT(DISTINCT a.author_name SEPARATOR ', ') as authors_list,
                           GROUP_CONCAT(DISTINCT g.genre_name SEPARATOR ', ') as genres_list
                    FROM books_received br
                    JOIN books b ON br.book = b.ISBN
                    LEFT JOIN book_authors ba ON b.ISBN = ba.book
                    LEFT JOIN author_names a ON ba.author = a.author_id
                    LEFT JOIN book_genres bg ON b.ISBN = bg.book
                    LEFT JOIN genre_names g ON bg.genre = g.genre_id
                    WHERE br.batch = :batch
                    GROUP BY b.ISBN, br.copies_count
                    ORDER BY b.book_name
                """
                success, msg, books_data = self._execute_query(books_query, {"batch": batch['batch_number']})
                if success and books_data:
                    for book in books_data:
                        # преобразуем Decimal в float для JSON
                        if book.get('cost') is not None:
                            book['cost'] = float(book['cost'])
                        if book.get('book_weight') is not None:
                            book['book_weight'] = float(book['book_weight'])
                        if book.get('book_length') is not None:
                            book['book_length'] = float(book['book_length'])
                        if book.get('book_width') is not None:
                            book['book_width'] = float(book['book_width'])
                        if book.get('book_thickness') is not None:
                            book['book_thickness'] = float(book['book_thickness'])
                        if book.get('copies_count') is not None:
                            book['copies_count'] = int(book['copies_count'])

                        if book.get('publication_year') is not None:
                            book['publication_year'] = int(book['publication_year'])

                        batch_info['books'].append(book)

                result['batches'].append(batch_info)

            return True, "OK", result

        except Exception as e:
            error_msg = self._parse_db_error(str(e))
            return False, error_msg, None

    # получение всех заказов клиента
    def get_client_orders(self, customer_phone: str) -> Tuple[bool, str, Optional[List[Dict]]]:
        query = """
            SELECT o.order_number, o.cost, o.issue_timestamp, o.payment_method,
                   o.order_status, o.branch,
                   b.branch_address,
                   GROUP_CONCAT(
                       CONCAT(bo.book, ':', bo.copies_count, ':', b2.book_name)
                       SEPARATOR '; '
                   ) as books_info
            FROM orders o
            JOIN branches b ON o.branch = b.branch_number
            LEFT JOIN books_ordered bo ON o.order_number = bo.order_number
            LEFT JOIN books b2 ON bo.book = b2.ISBN
            WHERE o.customer = :customer
            GROUP BY o.order_number, o.cost, o.issue_timestamp, o.payment_method,
                     o.order_status, o.branch, b.branch_address
            ORDER BY o.order_number DESC
        """
        success, msg, data = self._execute_query(query, {"customer": customer_phone})
        if success and data:
            # преобразуем строку книг в список
            for order in data:
                if order.get('books_info'):
                    books_list = []
                    for book_str in order['books_info'].split('; '):
                        parts = book_str.split(':')
                        if len(parts) == 3:
                            books_list.append({
                                'isbn': parts[0],
                                'copies_count': int(parts[1]),
                                'book_name': parts[2]
                            })
                    order['books'] = books_list
                else:
                    order['books'] = []
                # преобразуем Decimal
                if order.get('cost') is not None:
                    order['cost'] = float(order['cost'])
                if order.get('issue_timestamp') is not None:
                    order['issue_timestamp'] = str(order['issue_timestamp'])
                # убеждаемся, что branch_address не null
                if order.get('branch_address') is None:
                    order['branch_address'] = "Адрес не указан"

        return success, msg, data