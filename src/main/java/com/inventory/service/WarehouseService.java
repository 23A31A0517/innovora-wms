package com.inventory.service;

import com.inventory.dao.WarehouseDAO;
import com.inventory.model.Warehouse;

import java.util.List;

public class WarehouseService {

    private final WarehouseDAO warehouseDAO;

    public WarehouseService() {
        this.warehouseDAO = new WarehouseDAO();
    }

    public WarehouseService(WarehouseDAO warehouseDAO) {
        this.warehouseDAO = warehouseDAO;
    }

    public List<Warehouse> getAllWarehouses() {
        return warehouseDAO.getAllWarehouses();
    }

    public List<Warehouse> getActiveWarehouses() {
        return warehouseDAO.getActiveWarehouses();
    }

    public Warehouse getWarehouseById(int warehouseId) {
        return warehouseDAO.getWarehouseById(warehouseId);
    }

    public boolean createWarehouse(String name, String location, boolean status) {
        if (name == null || name.trim().isEmpty() || location == null || location.trim().isEmpty()) {
            return false;
        }
        Warehouse w = new Warehouse();
        w.setWarehouseName(name.trim());
        w.setLocation(location.trim());
        w.setStatus(status);
        return warehouseDAO.createWarehouse(w);
    }

    public boolean updateWarehouse(int warehouseId, String name, String location, boolean status) {
        if (warehouseId <= 0 || name == null || name.trim().isEmpty() || location == null || location.trim().isEmpty()) {
            return false;
        }
        Warehouse w = new Warehouse();
        w.setWarehouseId(warehouseId);
        w.setWarehouseName(name.trim());
        w.setLocation(location.trim());
        w.setStatus(status);
        return warehouseDAO.updateWarehouse(w);
    }
}
