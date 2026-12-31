package com.inventory.service;

import com.inventory.dao.DashboardDAO;
import com.inventory.model.RecentActivity;
import com.inventory.model.WarehouseTask;

import java.util.List;
import java.util.Map;

public class DashboardService {

    private final DashboardDAO dashboardDAO;

    public DashboardService() {
        this.dashboardDAO = new DashboardDAO();
    }

    public DashboardService(DashboardDAO dashboardDAO) {
        this.dashboardDAO = dashboardDAO;
    }

    public int getTotalActiveWarehouses() {
        return dashboardDAO.getTotalActiveWarehouses();
    }

    public int getTotalActiveUsers() {
        return dashboardDAO.getTotalActiveUsers();
    }

    public int getTotalProducts() {
        return dashboardDAO.getTotalProducts();
    }

    public int getActiveSuppliersCount() {
        return dashboardDAO.getActiveSuppliersCount();
    }

    public Map<String, Long> getInventorySummary(Integer warehouseId) {
        return dashboardDAO.getInventorySummary(warehouseId);
    }

    public int getTotalOnHandInventory(Integer warehouseId) {
        return dashboardDAO.getTotalOnHandInventory(warehouseId);
    }

    public int getTotalReservedInventory(Integer warehouseId) {
        return dashboardDAO.getTotalReservedInventory(warehouseId);
    }

    public int getTotalAvailableInventory(Integer warehouseId) {
        return dashboardDAO.getTotalAvailableInventory(warehouseId);
    }

    public int getLowStockItems(Integer warehouseId) {
        return dashboardDAO.getLowStockItems(warehouseId);
    }

    public int getPendingTransfers(Integer warehouseId) {
        return dashboardDAO.getPendingTransfers(warehouseId);
    }

    public int getPendingCounts(Integer warehouseId) {
        return dashboardDAO.getPendingCounts(warehouseId);
    }

    public int getPendingOrders(Integer warehouseId) {
        return dashboardDAO.getPendingOrders(warehouseId);
    }

    public Map<String, Integer> getPendingPurchaseOrderBreakdown(Integer warehouseId) {
        return dashboardDAO.getPendingPurchaseOrderBreakdown(warehouseId);
    }

    public Map<String, Integer> getInboundShipmentBreakdown(Integer warehouseId) {
        return dashboardDAO.getInboundShipmentBreakdown(warehouseId);
    }

    public int getDelayedShipmentsCount(Integer warehouseId) {
        return dashboardDAO.getDelayedShipmentsCount(warehouseId);
    }

    public List<Map<String, Object>> getOperationalAlerts(Integer warehouseId) {
        return dashboardDAO.getOperationalAlerts(warehouseId);
    }

    public List<Map<String, Object>> getActionablePurchaseOrders(Integer warehouseId) {
        return dashboardDAO.getActionablePurchaseOrders(warehouseId);
    }

    public List<Map<String, Object>> getUpcomingInboundSchedule(Integer warehouseId) {
        return dashboardDAO.getUpcomingInboundSchedule(warehouseId);
    }

    public Map<String, Integer> getStaffWorkSummary(int warehouseId, int userId) {
        return dashboardDAO.getStaffWorkSummary(warehouseId, userId);
    }

    public List<WarehouseTask> getStaffTaskQueue(int warehouseId, int userId) {
        return dashboardDAO.getStaffTaskQueue(warehouseId, userId);
    }

    public List<Map<String, Object>> getWarehouseSummaries() {
        return dashboardDAO.getWarehouseSummaries();
    }

    public List<RecentActivity> getRecentActivities(Integer warehouseId) {
        return dashboardDAO.getRecentActivities(warehouseId);
    }
}
