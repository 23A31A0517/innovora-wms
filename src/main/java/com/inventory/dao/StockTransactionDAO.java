package com.inventory.dao;

import com.inventory.model.StockTransaction;
import com.inventory.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class StockTransactionDAO {

    public List<StockTransaction> getAllTransactions() {

        List<StockTransaction> transactions = new ArrayList<>();

        String sql =
                "SELECT st.transaction_id, st.product_id, p.product_name, " +
                "st.warehouse_id, w.warehouse_name, " +
                "st.transaction_type, st.quantity, st.reference_id, " +
                "st.reference_type, st.reason, st.performed_by, u.name AS user_name, " +
                "st.created_at " +
                "FROM stock_transactions st " +
                "LEFT JOIN products p ON st.product_id = p.product_id " +
                "LEFT JOIN warehouses w ON st.warehouse_id = w.warehouse_id " +
                "LEFT JOIN users u ON st.performed_by = u.user_id " +
                "ORDER BY st.transaction_id DESC";

        try (
            Connection connection = DBConnection.getConnection();
            PreparedStatement statement = connection.prepareStatement(sql);
            ResultSet resultSet = statement.executeQuery()
        ) {

            while (resultSet.next()) {

                StockTransaction transaction = new StockTransaction();

                transaction.setTransactionId(resultSet.getInt("transaction_id"));
                transaction.setProductId(resultSet.getInt("product_id"));
                transaction.setProductName(resultSet.getString("product_name"));
                transaction.setWarehouseId(resultSet.getInt("warehouse_id"));
                transaction.setWarehouseName(resultSet.getString("warehouse_name"));
                transaction.setTransactionType(resultSet.getString("transaction_type"));
                transaction.setQuantity(resultSet.getInt("quantity"));
                
                transaction.setReferenceId(
                        resultSet.getObject("reference_id", Integer.class));
                transaction.setReferenceType(resultSet.getString("reference_type"));
                transaction.setReason(resultSet.getString("reason"));
                
                transaction.setPerformedBy(resultSet.getInt("performed_by"));
                transaction.setUserName(resultSet.getString("user_name"));

                if (resultSet.getTimestamp("created_at") != null) {
                    transaction.setCreatedAt(
                            resultSet.getTimestamp("created_at").toLocalDateTime());
                }

                transactions.add(transaction);
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return transactions;
    }

    public boolean processTransaction(int productId,
                                       int warehouseId,
                                       String transactionType,
                                       int quantity,
                                       Integer referenceId,
                                       String referenceType,
                                       String reason,
                                       int performedBy) {

        if (productId <= 0 || warehouseId <= 0 || quantity == 0 || transactionType == null) {
            return false;
        }

        try (Connection connection = DBConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                boolean result = executeTransaction(
                        connection,
                        productId,
                        warehouseId,
                        transactionType,
                        quantity,
                        referenceId,
                        referenceType,
                        reason,
                        performedBy
                );

                if (result) {
                    connection.commit();
                    return true;
                } else {
                    connection.rollback();
                    return false;
                }

            } catch (Exception e) {
                connection.rollback();
                e.printStackTrace();
                return false;
            }

        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean executeTransaction(Connection connection,
                                      int productId,
                                      int warehouseId,
                                      String transactionType,
                                      int quantity,
                                      Integer referenceId,
                                      String referenceType,
                                      String reason,
                                      int performedBy) throws SQLException {

        int delta = 0;
        boolean isIncrease = "STOCK_IN".equals(transactionType) ||
                             "PURCHASE_IN".equals(transactionType) ||
                             "TRANSFER_IN".equals(transactionType) ||
                             "RETURN_IN".equals(transactionType);

        boolean isDecrease = "STOCK_OUT".equals(transactionType) ||
                             "SALE_OUT".equals(transactionType) ||
                             "TRANSFER_OUT".equals(transactionType) ||
                             "RETURN_OUT".equals(transactionType);

        if (isIncrease) {
            delta = Math.abs(quantity);
        } else if (isDecrease) {
            delta = -Math.abs(quantity);
        } else if ("ADJUSTMENT".equals(transactionType)) {
            delta = quantity;
        } else {
            return false;
        }

        String checkSql = "SELECT quantity FROM inventory WHERE product_id = ? AND warehouse_id = ? FOR UPDATE";
        int currentStock = -1;
        boolean exists = false;

        try (PreparedStatement checkStmt = connection.prepareStatement(checkSql)) {
            checkStmt.setInt(1, productId);
            checkStmt.setInt(2, warehouseId);
            try (ResultSet rs = checkStmt.executeQuery()) {
                if (rs.next()) {
                    exists = true;
                    currentStock = rs.getInt("quantity");
                }
            }
        }

        if (delta < 0) {
            if (!exists || currentStock < Math.abs(delta)) {
                return false;
            }
        }

        if (!exists) {
            if (delta < 0) {
                return false;
            }
            String insertInv = "INSERT INTO inventory (product_id, warehouse_id, quantity) VALUES (?, ?, ?)";
            try (PreparedStatement insertStmt = connection.prepareStatement(insertInv)) {
                insertStmt.setInt(1, productId);
                insertStmt.setInt(2, warehouseId);
                insertStmt.setInt(3, delta);
                insertStmt.executeUpdate();
            }
        } else {
            String updateInv = "UPDATE inventory SET quantity = quantity + ? WHERE product_id = ? AND warehouse_id = ?";
            try (PreparedStatement updateStmt = connection.prepareStatement(updateInv)) {
                updateStmt.setInt(1, delta);
                updateStmt.setInt(2, productId);
                updateStmt.setInt(3, warehouseId);
                updateStmt.executeUpdate();
            }
        }

        String insertTx = "INSERT INTO stock_transactions " +
                          "(product_id, warehouse_id, transaction_type, quantity, reference_id, reference_type, reason, performed_by) " +
                          "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement txStmt = connection.prepareStatement(insertTx)) {
            txStmt.setInt(1, productId);
            txStmt.setInt(2, warehouseId);
            txStmt.setString(3, transactionType);
            txStmt.setInt(4, Math.abs(quantity));
            
            if (referenceId != null) {
                txStmt.setInt(5, referenceId);
            } else {
                txStmt.setNull(5, Types.INTEGER);
            }

            txStmt.setString(6, referenceType);
            txStmt.setString(7, reason);
            txStmt.setInt(8, performedBy);

            txStmt.executeUpdate();
        }

        return true;
    }

    public boolean stockIn(int productId, int warehouseId, int quantity, int performedBy) {
        return processTransaction(productId, warehouseId, "STOCK_IN", quantity, null, "MANUAL", "Manual Stock In", performedBy);
    }
}