package ru.nsu.solovev.models;

import java.util.List;

public class Order {
    private int order_number;
    private double cost;
    private String issue_timestamp;
    private String payment_method;
    private String order_status;
    private String customer;
    private String employee;  // Изменено с Integer на String
    private int branch;
    private String branch_address;
    private List<OrderBook> books;
    private String customer_name;

    public String getCustomerName() { return customer_name; }
    public void setCustomerName(String customer_name) { this.customer_name = customer_name; }

    public int getOrderId() { return order_number; }
    public void setOrderId(int order_number) { this.order_number = order_number; }

    public double getCost() { return cost; }
    public void setCost(double cost) { this.cost = cost; }

    public String getIssueTimestamp() { return issue_timestamp; }
    public void setIssueTimestamp(String issue_timestamp) { this.issue_timestamp = issue_timestamp; }

    public String getPaymentMethod() { return payment_method; }
    public void setPaymentMethod(String payment_method) { this.payment_method = payment_method; }

    public String getOrderStatus() {
        return order_status;
    }
    public void setOrderStatus(String order_status) { this.order_status = order_status; }

    public String getCustomer() { return customer; }
    public void setCustomer(String customer) { this.customer = customer; }

    public String getEmployee() { return employee; }  // Изменено
    public void setEmployee(String employee) { this.employee = employee; }  // Изменено

    public int getBranch() { return branch; }
    public void setBranch(int branch) { this.branch = branch; }

    public String getBranchAddress() { return branch_address; }
    public void setBranchAddress(String branch_address) { this.branch_address = branch_address; }

    public List<OrderBook> getBooks() { return books; }
    public void setBooks(List<OrderBook> books) { this.books = books; }

    public String getOrderStatusRussian() {
        switch (order_status) {
            case "in delivery": return "В доставке";
            case "forming": return "Формируется";
            case "ready for issue": return "Готов к выдаче";
            case "issued": return "Выдан";
            default: return order_status;
        }
    }
}