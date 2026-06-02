from pydantic import BaseModel, Field, field_validator
from typing import Optional, List
from datetime import date

class BookItem(BaseModel):
    isbn: str
    copies_count: int = Field(ge=1, le=1000)

class OrderCreate(BaseModel):
    customer_phone: str
    branch_number: int
    payment_method: str = Field(pattern="^(QR code|Bank Card)$")
    books: List[BookItem] = Field(min_length=1)

class OrderStatusChange(BaseModel):
    order_id: int
    employee_phone: str
    new_status: str = Field(pattern="^(forming|ready for issue|issued)$")

class ClientDataUpdate(BaseModel):
    phone_number: str
    first_name: str = Field(min_length=1, max_length=50)
    last_name: str = Field(min_length=1, max_length=50)
    patronymic: Optional[str] = None
    birth_date: Optional[str] = None

    @field_validator('birth_date')
    @classmethod
    def validate_birth_date(cls, v):
        if v:
            try:
                date.fromisoformat(v)
            except ValueError:
                raise ValueError('Дата рождения должна быть в формате YYYY-MM-DD')
        return v

class BookSearchParams(BaseModel):
    phone_number: str
    title: Optional[str] = None
    authors: Optional[List[str]] = None
    genres: Optional[List[str]] = None
    subgenres: Optional[List[str]] = None

class ClientRegister(BaseModel):
    phone_number: str = Field(pattern=r"^\+\d{7,15}$")
    first_name: Optional[str] = None
    last_name: Optional[str] = None
    patronymic: Optional[str] = None
    birth_date: Optional[str] = None

    @field_validator('birth_date')
    @classmethod
    def validate_birth_date(cls, v):
        if v:
            try:
                date.fromisoformat(v)
            except ValueError:
                raise ValueError('Дата рождения должна быть в формате YYYY-MM-DD')
        return v

class ClientLogin(BaseModel):
    phone_number: str = Field(pattern=r"^\+\d{7,15}$")

class EmployeeLogin(BaseModel):
    phone_number: str = Field(pattern=r"^\+\d{7,15}$")
