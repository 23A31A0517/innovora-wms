package com.inventory.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Represents an actionable warehouse execution task for Inventory Staff.
 */
public class WarehouseTask {

    private int taskId;
    private String taskReference;
    private String taskType;       // RECEIVING, PUTAWAY, PICKING, PACKING, DISPATCH, STOCK_COUNT
    private String referenceType;  // SHIPMENT, PURCHASE_ORDER, RESERVATION, TRANSFER, STOCK_COUNT
    private Integer referenceId;
    private String productOrShipmentRef;
    private int warehouseId;
    private String warehouseName;
    private Integer assignedTo;
    private String assignedToName;
    private String priority;       // LOW, MEDIUM, HIGH, URGENT
    private LocalDate dueDate;
    private String status;         // PENDING, IN_PROGRESS, COMPLETED, CANCELLED
    private String actionUrl;
    private String actionLabel;
    private String notes;
    private LocalDateTime createdAt;

    public WarehouseTask() {
    }

    public int getTaskId() {
        return taskId;
    }

    public void setTaskId(int taskId) {
        this.taskId = taskId;
    }

    public String getTaskReference() {
        return taskReference;
    }

    public void setTaskReference(String taskReference) {
        this.taskReference = taskReference;
    }

    public String getTaskType() {
        return taskType;
    }

    public void setTaskType(String taskType) {
        this.taskType = taskType;
    }

    public String getReferenceType() {
        return referenceType;
    }

    public void setReferenceType(String referenceType) {
        this.referenceType = referenceType;
    }

    public Integer getReferenceId() {
        return referenceId;
    }

    public void setReferenceId(Integer referenceId) {
        this.referenceId = referenceId;
    }

    public String getProductOrShipmentRef() {
        return productOrShipmentRef;
    }

    public void setProductOrShipmentRef(String productOrShipmentRef) {
        this.productOrShipmentRef = productOrShipmentRef;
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

    public Integer getAssignedTo() {
        return assignedTo;
    }

    public void setAssignedTo(Integer assignedTo) {
        this.assignedTo = assignedTo;
    }

    public String getAssignedToName() {
        return assignedToName;
    }

    public void setAssignedToName(String assignedToName) {
        this.assignedToName = assignedToName;
    }

    public String getPriority() {
        return priority;
    }

    public void setPriority(String priority) {
        this.priority = priority;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getActionUrl() {
        return actionUrl;
    }

    public void setActionUrl(String actionUrl) {
        this.actionUrl = actionUrl;
    }

    public String getActionLabel() {
        return actionLabel;
    }

    public void setActionLabel(String actionLabel) {
        this.actionLabel = actionLabel;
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
}
