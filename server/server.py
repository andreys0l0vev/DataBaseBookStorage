from flask import Flask, request, jsonify
from config import DB_CONFIG
from database import DatabaseManager
from functools import wraps
import logging

logging.basicConfig(level=logging.INFO)
logger = logging.getLogger(__name__)

app = Flask(__name__)
db = DatabaseManager(**DB_CONFIG)

# стандартизациz JSON-ответов
def json_response(func):
    @wraps(func)
    def wrapper(*args, **kwargs):
        try:
            result = func(*args, **kwargs)
            return jsonify(result)
        except Exception as e:
            logger.error(f"Ошибка сервера: {str(e)}")
            return jsonify({
                "success": False,
                "message": f"Внутренняя ошибка сервера: {str(e)[:200]}",
                "data": None
            }), 500
    return wrapper



# аутентификация и управление пользователями
@app.route('/api/client/register', methods=['POST'])
@json_response
def register_client():
    data = request.json
    phone = data.get('phone_number')
    first_name = data.get('first_name')
    last_name = data.get('last_name')
    patronymic = data.get('patronymic')
    birth_date = data.get('birth_date')

    if not phone:
        return {"success": False, "message": "Номер телефона обязателен", "data": None}

    success, msg = db.register_client(phone, first_name, last_name, patronymic, birth_date)
    return {"success": success, "message": msg, "data": None}


@app.route('/api/client/login', methods=['POST'])
@json_response
def login_client():
    data = request.json
    phone = data.get('phone_number')

    if not phone:
        return {"success": False, "message": "Номер телефона обязателен", "data": None}

    success, msg, client_data = db.login_client(phone)
    return {"success": success, "message": msg, "data": client_data}


@app.route('/api/employee/login', methods=['POST'])
@json_response
def login_employee():
    data = request.json
    phone = data.get('phone_number')

    if not phone:
        return {"success": False, "message": "Номер телефона обязателен", "data": None}

    success, msg, employee_data = db.login_employee(phone)
    return {"success": success, "message": msg, "data": employee_data}


@app.route('/api/client/update', methods=['PUT'])
@json_response
def update_client_data():
    data = request.json
    phone = data.get('phone_number')
    first_name = data.get('first_name')
    last_name = data.get('last_name')
    patronymic = data.get('patronymic')
    birth_date = data.get('birth_date')

    if not phone:
        return {"success": False, "message": "Номер телефона обязателен", "data": None}

    success, msg = db.update_client_data(phone, first_name, last_name, patronymic, birth_date)
    return {"success": success, "message": msg, "data": None}


# книги и фильтры
@app.route('/api/books', methods=['POST'])
@json_response
def get_books():
    data = request.json
    phone = data.get('phone_number')
    title = data.get('title')
    authors = data.get('authors')
    genres = data.get('genres')
    subgenres = data.get('subgenres')

    if not phone:
        return {"success": False, "message": "Номер телефона обязателен", "data": None}

    success, msg, books = db.get_books(phone, title, authors, genres, subgenres)
    return {"success": success, "message": msg, "data": books}


@app.route('/api/filters', methods=['GET'])
@json_response
def get_filters():
    filter_data = db.get_filter_data()
    return {"success": True, "message": "OK", "data": filter_data}


# филиалы
@app.route('/api/branches', methods=['GET'])
@json_response
def get_all_branches():
    success, msg, branches = db.get_all_branches()
    return {"success": success, "message": msg, "data": branches}


@app.route('/api/employee/branch', methods=['POST'])
@json_response
def get_employee_branch():
    data = request.json
    phone = data.get('phone_number')

    if not phone:
        return {"success": False, "message": "Номер телефона обязателен", "data": None}

    success, msg, branch_data = db.get_employee_branch(phone)
    return {"success": success, "message": msg, "data": branch_data}


@app.route('/api/branches/<int:branch_number>/inventory', methods=['GET'])
@json_response
def get_branch_inventory(branch_number):
    success, msg, inventory = db.get_branch_inventory(branch_number)
    return {"success": success, "message": msg, "data": inventory}

# заказы
@app.route('/api/orders', methods=['POST'])
@json_response
def create_order():
    data = request.json
    customer_phone = data.get('customer_phone')
    branch_number = data.get('branch_number')
    payment_method = data.get('payment_method')
    total_cost = data.get('total_cost')
    status = data.get('status')
    books = data.get('books')

    if not all([customer_phone, branch_number, payment_method, total_cost, status, books]):
        return {"success": False, "message": "Все поля обязательны", "data": None}

    success, msg, order_id = db.create_order(
        customer_phone, branch_number, payment_method,
        total_cost, status, books
    )
    return {"success": success, "message": msg, "data": {"order_id": order_id} if order_id else None}


@app.route('/api/client/<phone>/orders', methods=['GET'])
@json_response
def get_client_orders(phone):
    success, msg, orders = db.get_client_orders(phone)
    return {"success": success, "message": msg, "data": orders}


@app.route('/api/branches/<int:branch_number>/orders', methods=['GET'])
@json_response
def get_branch_orders(branch_number):
    success, msg, orders = db.get_branch_orders(branch_number)
    return {"success": success, "message": msg, "data": orders}


@app.route('/api/orders/<int:order_id>/status', methods=['PUT'])
@json_response
def change_order_status(order_id):
    data = request.json
    employee_phone = data.get('employee_phone')
    new_status = data.get('new_status')

    if not employee_phone or not new_status:
        return {"success": False, "message": "Необходимы employee_phone и new_status", "data": None}

    success, msg = db.change_order_status(order_id, employee_phone, new_status)
    return {"success": success, "message": msg, "data": None}


# работоспособность/здоровье сервера
@app.route('/api/health', methods=['GET'])
@json_response
def health_check():
    return {"success": True, "message": "Сервер работает", "data": {
        "status": "ok",
        "version": "1.0.0"
    }}


if __name__ != '__main__':
    pass