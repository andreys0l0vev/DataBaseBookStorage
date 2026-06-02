package ru.nsu.solovev.api;

public class CreateOrderResponse {
    private boolean success;
    private String message;
    private OrderData data;

    public boolean isSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public OrderData getOrderData() { return data; }
    public void setOrderData(OrderData data) { this.data = data; }

    public static class OrderData {
        private Integer order_id;

        public Integer getOrderId() { return order_id; }
        public void setOrderId(Integer order_id) { this.order_id = order_id; }
    }
}