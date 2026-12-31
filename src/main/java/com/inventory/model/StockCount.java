package com.inventory.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class StockCount {

    private int countId;
    private int warehouseId;
    private String warehouseName;
    private int conductedBy;
    private String conductedByName;
    private String status; // IN_PROGRESS, COMPLETED, CANCELLED
    private String notes;
    private LocalDateTime createdAt;
    private LocalDateTime completedAt;
    private List<StockCountItem> items = new ArrayList<>();

    public StockCount() {}

    public int getCountId() {
        return countId;
    }

    public void setCountId(int countId) {
        this.countId = countId;
    }

    public int getWarehouseId() {
        return warehouseId;
    }

    public void setWarehouseId(int warehouseId) {
        this.warehouseId = warehouseId;
    }

    public String getWarehouseName() {
        return warehouseName;
    }

    public void setWarehouseName(String warehouseName) {
        this.warehouseName = warehouseName;
    }

    public int getConductedBy() {
        return conductedBy;
    }

    public void setConductedBy(int conductedBy) {
        this.conductedBy = conductedBy;
    }

    public String getConductedByName() {
        return conductedByName;
    }

    public void setConductedByName(String conductedByName) {
        this.conductedByName = conductedByName;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }

    public List<StockCountItem> getItems() {
        return items;
    }

    public void setItems(List<StockCountItem> items) {
        this.items = items;
    }
}
