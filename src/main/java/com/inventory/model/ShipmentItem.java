package com.inventory.model;

import java.sql.Timestamp;

public class ShipmentItem {

    private int shipmentItemId;
    private int shipmentId;
    private Integer purchaseOrderItemId;
    private int productId;
    private String productName;
    private String sku;
    private int expectedQuantity;
    private int inspectedGoodQuantity;
    private int inspectedDamagedQuantity;
    private int inspectedMissingQuantity;
    private Timestamp createdAt;

    public int getShipmentItemId() { return shipmentItemId; }
    public void setShipmentItemId(int shipmentItemId) { this.shipmentItemId = shipmentItemId; }

    public int getShipmentId() { return shipmentId; }
    public void setShipmentId(int shipmentId) { this.shipmentId = shipmentId; }

    public Integer getPurchaseOrderItemId() { return purchaseOrderItemId; }
    public void setPurchaseOrderItemId(Integer purchaseOrderItemId) {
        this.purchaseOrderItemId = purchaseOrderItemId;
    }

    public int getProductId() { return productId; }
    public void setProductId(int productId) { this.productId = productId; }

    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }

    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }

    public int getExpectedQuantity() { return expectedQuantity; }
    public void setExpectedQuantity(int expectedQuantity) { this.expectedQuantity = expectedQuantity; }

    public int getInspectedGoodQuantity() { return inspectedGoodQuantity; }
    public void setInspectedGoodQuantity(int inspectedGoodQuantity) {
        this.inspectedGoodQuantity = inspectedGoodQuantity;
    }

    public int getInspectedDamagedQuantity() { return inspectedDamagedQuantity; }
    public void setInspectedDamagedQuantity(int inspectedDamagedQuantity) {
        this.inspectedDamagedQuantity = inspectedDamagedQuantity;
    }

    public int getInspectedMissingQuantity() { return inspectedMissingQuantity; }
    public void setInspectedMissingQuantity(int inspectedMissingQuantity) {
        this.inspectedMissingQuantity = inspectedMissingQuantity;
    }

    public int getRemainingInspectionQuantity() {
        return expectedQuantity - inspectedGoodQuantity
                - inspectedDamagedQuantity - inspectedMissingQuantity;
    }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
}
