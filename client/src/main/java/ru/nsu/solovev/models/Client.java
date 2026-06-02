package ru.nsu.solovev.models;

public class Client {
    private String phoneNumber;
    private String firstName;
    private String lastName;
    private String patronymic;
    private String birthDate;

    public Client(String phoneNumber, String firstName, String lastName,
                  String patronymic, String birthDate) {
        this.phoneNumber = phoneNumber;
        this.firstName = firstName;
        this.lastName = lastName;
        this.patronymic = patronymic;
        this.birthDate = birthDate;
    }

    // геттеры
    public String getPhoneNumber() { return phoneNumber; }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public String getPatronymic() { return patronymic; }
    public String getBirthDate() { return birthDate; }

    // сеттеры
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }
    public void setFirstName(String firstName) { this.firstName = firstName; }
    public void setLastName(String lastName) { this.lastName = lastName; }
    public void setPatronymic(String patronymic) { this.patronymic = patronymic; }
    public void setBirthDate(String birthDate) { this.birthDate = birthDate; }
}