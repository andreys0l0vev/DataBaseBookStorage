package ru.nsu.solovev.models;

public class Branch {
    private int branch_number;
    private String branch_address;

    public Branch() {}

    public Branch(int branch_number, String branch_address) {
        this.branch_number = branch_number;
        this.branch_address = branch_address;
    }

    public int getNumber() { return branch_number; }
    public void setNumber(int branch_number) { this.branch_number = branch_number; }

    public String getAddress() { return branch_address; }
    public void setAddress(String branch_address) { this.branch_address = branch_address; }

    @Override
    public String toString() {
        return "Филиал №" + branch_number + " — " + branch_address;
    }
}