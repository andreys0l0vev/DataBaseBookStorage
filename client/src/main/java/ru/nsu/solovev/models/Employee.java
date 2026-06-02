package ru.nsu.solovev.models;

public class Employee {
    private String phoneNumber;
    private String firstName;
    private String lastName;
    private String patronymic;
    private int branch;
    private String branch_address;

    public Employee() {}

    public Employee(String phoneNumber, String firstName, String lastName,
                    String patronymic, int branch, String branch_address) {
        this.phoneNumber = phoneNumber;
        this.firstName = firstName;
        this.lastName = lastName;
        this.patronymic = patronymic;
        this.branch = branch;
        this.branch_address = branch_address;
    }

    public String getPhoneNumber() { return phoneNumber; }
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }

    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }

    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }

    public String getPatronymic() { return patronymic; }
    public void setPatronymic(String patronymic) { this.patronymic = patronymic; }

    public int getBranch() { return branch; }
    public void setBranch(int branch) { this.branch = branch; }

    public String getBranchAddress() { return branch_address; }
    public void setBranchAddress(String branch_address) { this.branch_address = branch_address; }

    public String getFullName() {
        if (patronymic != null && !patronymic.isEmpty()) {
            return lastName + " " + firstName + " " + patronymic;
        }
        return lastName + " " + firstName;
    }
}