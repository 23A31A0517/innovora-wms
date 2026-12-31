package com.inventory.service;

import com.inventory.dao.PurchaseOrderDAO;
import com.inventory.model.PurchaseOrder;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

public class PurchaseOrderService {

    private final PurchaseOrderDAO purchaseOrderDAO;

    public PurchaseOrderService() {
        this.purchaseOrderDAO = new PurchaseOrderDAO();
    }

    public PurchaseOrderService(PurchaseOrderDAO purchaseOrderDAO) {
        this.purchaseOrderDAO = purchaseOrderDAO;
    }

    public List<PurchaseOrder> getAllPurchaseOrders() {
        return purchaseOrderDAO.getAllPurchaseOrders();
    }

    public List<PurchaseOrder> getPurchaseOrdersByWarehouse(int warehouseId) {
        if (warehouseId <= 0) return Collections.emptyList();
        return purchaseOrderDAO.getPurchaseOrdersByWarehouse(warehouseId);
    }

    public List<PurchaseOrder> findPurchaseOrders(Integer warehouseId, String statusFilter) {
        return purchaseOrderDAO.findPurchaseOrders(warehouseId, statusFilter);
    }

    public PurchaseOrder getPurchaseOrderById(int purchaseOrderId) {
        return purchaseOrderDAO.getPurchaseOrderById(purchaseOrderId);
    }

    public Integer getPurchaseOrderWarehouseId(int purchaseOrderId) {
        if (purchaseOrderId <= 0) return null;
        return purchaseOrderDAO.getPurchaseOrderWarehouseId(purchaseOrderId);
    }

    public boolean createPurchaseOrder(int supplierId, int warehouseId, int productId,
                                       int quantity, double unitPrice, int createdBy) {
        return createPurchaseOrder(supplierId, warehouseId, productId, quantity, unitPrice, createdBy, "DRAFT", null, null);
    }

    public boolean createPurchaseOrder(int supplierId, int warehouseId, int productId,
                                       int quantity, double unitPrice, int createdBy,
                                       String initialStatus, LocalDate expectedDate, String notes) {
        if (supplierId <= 0 || warehouseId <= 0 || productId <= 0 || quantity <= 0 || unitPrice < 0 || createdBy <= 0) {
            return false;
        }
        return purchaseOrderDAO.createPurchaseOrder(
                supplierId, warehouseId, productId, quantity, unitPrice,
                createdBy, initialStatus, expectedDate, notes);
    }

    public boolean updateDraftPurchaseOrder(int purchaseOrderId, int supplierId, int productId,
                                            int quantity, double unitPrice, LocalDate expectedDate, String notes) {
        if (purchaseOrderId <= 0 || supplierId <= 0 || productId <= 0 || quantity <= 0 || unitPrice < 0) {
            return false;
        }
        return purchaseOrderDAO.updateDraftPurchaseOrder(purchaseOrderId, supplierId, productId, quantity, unitPrice, expectedDate, notes);
    }

    public boolean submitPurchaseOrder(int purchaseOrderId) {
        if (purchaseOrderId <= 0) return false;
        return purchaseOrderDAO.submitPurchaseOrder(purchaseOrderId);
    }

    public boolean approvePurchaseOrder(int purchaseOrderId, int approverId) {
        if (purchaseOrderId <= 0 || approverId <= 0) return false;
        return purchaseOrderDAO.approvePurchaseOrder(purchaseOrderId, approverId);
    }

    public boolean rejectPurchaseOrder(int purchaseOrderId, String reason) {
        if (purchaseOrderId <= 0) return false;
        return purchaseOrderDAO.rejectPurchaseOrder(purchaseOrderId, reason);
    }

    public boolean cancelPurchaseOrder(int purchaseOrderId) {
        if (purchaseOrderId <= 0) return false;
        return purchaseOrderDAO.cancelPurchaseOrder(purchaseOrderId);
    }

}

