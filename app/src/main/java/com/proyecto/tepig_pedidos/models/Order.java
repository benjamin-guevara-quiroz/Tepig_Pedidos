package com.proyecto.tepig_pedidos.models;

import java.util.Date;
import java.util.List;

public class Order {
    private String userId;
    private String userName;
    private List<OrderItem> items;
    private double totalPrice;
    private String orderCode;
    private Date pickupTime;
    private boolean eatIn;
    private String tableId;
    private String status;
    private String paymentMethod;
    private String cookId;
    private Date createdAt;
    private Date completedAt;

    public Order() {}

    public Order(String userId, String userName, List<OrderItem> items, double totalPrice, String orderCode, Date pickupTime, boolean eatIn, String tableId, String status, String paymentMethod, String cookId, Date createdAt, Date completedAt) {
        this.userId = userId;
        this.userName = userName;
        this.items = items;
        this.totalPrice = totalPrice;
        this.orderCode = orderCode;
        this.pickupTime = pickupTime;
        this.eatIn = eatIn;
        this.tableId = tableId;
        this.status = status;
        this.paymentMethod = paymentMethod;
        this.cookId = cookId;
        this.createdAt = createdAt;
        this.completedAt = completedAt;
    }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public List<OrderItem> getItems() { return items; }
    public void setItems(List<OrderItem> items) { this.items = items; }

    public double getTotalPrice() { return totalPrice; }
    public void setTotalPrice(double totalPrice) { this.totalPrice = totalPrice; }

    public String getOrderCode() { return orderCode; }
    public void setOrderCode(String orderCode) { this.orderCode = orderCode; }

    public Date getPickupTime() { return pickupTime; }
    public void setPickupTime(Date pickupTime) { this.pickupTime = pickupTime; }

    public boolean isEatIn() { return eatIn; }
    public void setEatIn(boolean eatIn) { this.eatIn = eatIn; }

    public String getTableId() { return tableId; }
    public void setTableId(String tableId) { this.tableId = tableId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }

    public String getCookId() { return cookId; }
    public void setCookId(String cookId) { this.cookId = cookId; }

    public Date getCreatedAt() { return createdAt; }
    public void setCreatedAt(Date createdAt) { this.createdAt = createdAt; }

    public Date getCompletedAt() { return completedAt; }
    public void setCompletedAt(Date completedAt) { this.completedAt = completedAt; }

    public static class OrderItem {
        private String itemId;
        private int quantity;

        public OrderItem() {}

        public OrderItem(String itemId, int quantity) {
            this.itemId = itemId;
            this.quantity = quantity;
        }

        public String getItemId() { return itemId; }
        public void setItemId(String itemId) { this.itemId = itemId; }

        public int getQuantity() { return quantity; }
        public void setQuantity(int quantity) { this.quantity = quantity; }
    }
}