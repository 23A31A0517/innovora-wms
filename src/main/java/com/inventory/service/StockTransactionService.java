package com.inventory.service;

import com.inventory.dao.StockTransactionDAO;
import com.inventory.model.StockTransaction;

import java.util.List;

public class StockTransactionService {

    private final StockTransactionDAO stockTransactionDAO;

    public StockTransactionService() {
        stockTransactionDAO = new StockTransactionDAO();
    }

    public List<StockTransaction> getAllTransactions() {
        return stockTransactionDAO.getAllTransactions();
    }

    public boolean stockIn(int productId,
                           int warehouseId,
                           int quantity,
                           int performedBy) {

        return stockTransactionDAO.stockIn(
                productId,
                warehouseId,
                quantity,
                performedBy
        );
    }

    public boolean processTransaction(int productId,
                                       int warehouseId,
                                       String transactionType,
                                       int quantity,
                                       Integer referenceId,
                                       String referenceType,
                                       String reason,
                                       int performedBy) {
        return stockTransactionDAO.processTransaction(
                productId,
                warehouseId,
                transactionType,
                quantity,
                referenceId,
                referenceType,
                reason,
                performedBy
        );
    }
}