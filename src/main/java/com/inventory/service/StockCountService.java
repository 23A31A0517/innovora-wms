package com.inventory.service;

import com.inventory.dao.StockCountDAO;
import com.inventory.model.StockCount;

import java.util.List;

public class StockCountService {

    private final StockCountDAO stockCountDAO;

    public StockCountService() {
        this.stockCountDAO = new StockCountDAO();
    }

    public StockCountService(StockCountDAO stockCountDAO) {
        this.stockCountDAO = stockCountDAO;
    }

    public List<StockCount> getAllStockCounts(Integer warehouseId) {
        return stockCountDAO.getAllStockCounts(warehouseId);
    }

    public StockCount getStockCountById(int countId) {
        return stockCountDAO.getStockCountById(countId);
    }

    public int startStockCount(int warehouseId, int conductedBy, String notes) {
        return stockCountDAO.startStockCount(warehouseId, conductedBy, notes);
    }

    public boolean recordItemCounts(int countId, int productId, int countedQuantity) {
        return stockCountDAO.recordItemCounts(countId, productId, countedQuantity);
    }

    public boolean reconcileAndAdjust(int countId, int authorizedBy) {
        return stockCountDAO.reconcileAndAdjust(countId, authorizedBy);
    }
}
