package com.inventory.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ReportSummary {

    private int totalProducts;
    private int totalInventoryUnits;
    private int reservedUnits;
    private int availableUnits;
    private int lowStockProducts;
    private int stockInUnits;
    private int stockOutUnits;
    private int totalTransfers;
    private int totalPurchaseOrders;
    private int pendingPurchaseOrders;
    private int completedPurchaseOrders;
    private int inboundShipmentsTotal;
    private int inboundShipmentsReceived;
    private int inboundShipmentsPutaway;
    private int outboundShipmentsTotal;
    private int outboundShipmentsDelivered;
    private int delayedShipments;
    private int openDiscrepancies;
    private int completedStockCounts;
    private double stockCountAccuracyPct = 100.0;
    private int pendingTasksCount;

    private List<Map<String, Object>> lowStockList = new ArrayList<>();
    private List<Map<String, Object>> supplierPerformanceList = new ArrayList<>();

    public ReportSummary() {
    }

    public int getTotalProducts() { return totalProducts; }
    public void setTotalProducts(int totalProducts) { this.totalProducts = totalProducts; }

    public int getTotalInventoryUnits() { return totalInventoryUnits; }
    public void setTotalInventoryUnits(int totalInventoryUnits) { this.totalInventoryUnits = totalInventoryUnits; }

    public int getReservedUnits() { return reservedUnits; }
    public void setReservedUnits(int reservedUnits) { this.reservedUnits = reservedUnits; }

    public int getAvailableUnits() { return availableUnits; }
    public void setAvailableUnits(int availableUnits) { this.availableUnits = availableUnits; }

    public int getLowStockProducts() { return lowStockProducts; }
    public void setLowStockProducts(int lowStockProducts) { this.lowStockProducts = lowStockProducts; }

    public int getStockInUnits() { return stockInUnits; }
    public void setStockInUnits(int stockInUnits) { this.stockInUnits = stockInUnits; }

    public int getStockOutUnits() { return stockOutUnits; }
    public void setStockOutUnits(int stockOutUnits) { this.stockOutUnits = stockOutUnits; }

    public int getTotalTransfers() { return totalTransfers; }
    public void setTotalTransfers(int totalTransfers) { this.totalTransfers = totalTransfers; }

    public int getTotalPurchaseOrders() { return totalPurchaseOrders; }
    public void setTotalPurchaseOrders(int totalPurchaseOrders) { this.totalPurchaseOrders = totalPurchaseOrders; }

    public int getPendingPurchaseOrders() { return pendingPurchaseOrders; }
    public void setPendingPurchaseOrders(int pendingPurchaseOrders) { this.pendingPurchaseOrders = pendingPurchaseOrders; }

    public int getCompletedPurchaseOrders() { return completedPurchaseOrders; }
    public void setCompletedPurchaseOrders(int completedPurchaseOrders) { this.completedPurchaseOrders = completedPurchaseOrders; }

    public int getInboundShipmentsTotal() { return inboundShipmentsTotal; }
    public void setInboundShipmentsTotal(int inboundShipmentsTotal) { this.inboundShipmentsTotal = inboundShipmentsTotal; }

    public int getInboundShipmentsReceived() { return inboundShipmentsReceived; }
    public void setInboundShipmentsReceived(int inboundShipmentsReceived) { this.inboundShipmentsReceived = inboundShipmentsReceived; }

    public int getInboundShipmentsPutaway() { return inboundShipmentsPutaway; }
    public void setInboundShipmentsPutaway(int inboundShipmentsPutaway) { this.inboundShipmentsPutaway = inboundShipmentsPutaway; }

    public int getOutboundShipmentsTotal() { return outboundShipmentsTotal; }
    public void setOutboundShipmentsTotal(int outboundShipmentsTotal) { this.outboundShipmentsTotal = outboundShipmentsTotal; }

    public int getOutboundShipmentsDelivered() { return outboundShipmentsDelivered; }
    public void setOutboundShipmentsDelivered(int outboundShipmentsDelivered) { this.outboundShipmentsDelivered = outboundShipmentsDelivered; }

    public int getDelayedShipments() { return delayedShipments; }
    public void setDelayedShipments(int delayedShipments) { this.delayedShipments = delayedShipments; }

    public int getOpenDiscrepancies() { return openDiscrepancies; }
    public void setOpenDiscrepancies(int openDiscrepancies) { this.openDiscrepancies = openDiscrepancies; }

    public int getCompletedStockCounts() { return completedStockCounts; }
    public void setCompletedStockCounts(int completedStockCounts) { this.completedStockCounts = completedStockCounts; }

    public double getStockCountAccuracyPct() { return stockCountAccuracyPct; }
    public void setStockCountAccuracyPct(double stockCountAccuracyPct) { this.stockCountAccuracyPct = stockCountAccuracyPct; }

    public int getPendingTasksCount() { return pendingTasksCount; }
    public void setPendingTasksCount(int pendingTasksCount) { this.pendingTasksCount = pendingTasksCount; }

    public List<Map<String, Object>> getLowStockList() { return lowStockList; }
    public void setLowStockList(List<Map<String, Object>> lowStockList) { this.lowStockList = lowStockList; }

    public List<Map<String, Object>> getSupplierPerformanceList() { return supplierPerformanceList; }
    public void setSupplierPerformanceList(List<Map<String, Object>> supplierPerformanceList) { this.supplierPerformanceList = supplierPerformanceList; }
}
