package com.inventory.model;

import java.sql.Timestamp;

public class RecentActivity {

    private String productName;
    private String warehouseName;
    private String transactionType;
    private int quantity;
    private Timestamp createdAt;

    public RecentActivity(
            String productName,
            String warehouseName,
            String transactionType,
            int quantity,
            Timestamp createdAt) {

        this.productName = productName;
        this.warehouseName = warehouseName;
        this.transactionType = transactionType;
        this.quantity = quantity;
        this.createdAt = createdAt;
    }

    public String getProductName() {
        return productName;
    }

    public String getWarehouseName() {
        return warehouseName;
    }

    public String getTransactionType() {
        return transactionType;
    }

    public int getQuantity() {
        return quantity;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }
}