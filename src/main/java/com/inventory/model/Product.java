package com.inventory.model;

import java.math.BigDecimal;

public class Product {

    private int productId;
    private String sku;
    private String productName;
    private String category;
    private BigDecimal price;
    private int minimumStock;
    private boolean status;

    public Product() {
    }

    public Product(int productId, String sku, String productName,
                   String category, BigDecimal price,
                   int minimumStock, boolean status) {

        this.productId = productId;
        this.sku = sku;
        this.productName = productName;
        this.category = category;
        this.price = price;
        this.minimumStock = minimumStock;
        this.status = status;
    }

    public int getProductId() {
        return productId;
    }

    public void setProductId(int productId) {
        this.productId = productId;
    }

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public int getMinimumStock() {
        return minimumStock;
    }

    public void setMinimumStock(int minimumStock) {
        this.minimumStock = minimumStock;
    }

    public boolean isStatus() {
        return status;
    }

    public void setStatus(boolean status) {
        this.status = status;
    }
}