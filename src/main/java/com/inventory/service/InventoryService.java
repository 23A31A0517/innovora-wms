package com.inventory.service;

import com.inventory.dao.InventoryDAO;
import com.inventory.model.Inventory;

import java.util.List;

public class InventoryService {

    private final InventoryDAO inventoryDAO;

    public InventoryService() {
        inventoryDAO = new InventoryDAO();
    }

    public List<Inventory> getAllInventory() {
        return inventoryDAO.getAllInventory();
    }

    public List<Inventory> searchInventory(String keyword, int warehouseId, String stockStatus) {
        return inventoryDAO.searchInventory(keyword, warehouseId, stockStatus);
    }

    public boolean adjustStock(int productId, int warehouseId, int quantityChange, String reason, int performedBy) {
        return inventoryDAO.adjustStock(productId, warehouseId, quantityChange, reason, performedBy);
    }
}