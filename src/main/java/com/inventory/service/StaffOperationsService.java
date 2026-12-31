package com.inventory.service;

import com.inventory.dao.StaffOperationsDAO;

public class StaffOperationsService {

    private final StaffOperationsDAO dao;

    public StaffOperationsService() {
        this.dao = new StaffOperationsDAO();
    }

    public boolean inspectShipmentItem(
            int shipmentItemId,
            int warehouseId,
            int goodQty,
            int damagedQty,
            int missingQty,
            String notes,
            int staffUserId) {

        return dao.inspectShipmentItem(
                shipmentItemId,
                warehouseId,
                goodQty,
                damagedQty,
                missingQty,
                notes,
                staffUserId);
    }

    public boolean updateExplicitTaskStatus(
            int taskId, int warehouseId, String newStatus) {

        return dao.updateExplicitTaskStatus(taskId, warehouseId, newStatus);
    }
}