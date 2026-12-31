package com.inventory.dao;

import com.inventory.model.Inventory;
import com.inventory.util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class InventoryDAO {

    public List<Inventory> getAllInventory() {
        return searchInventory(null, 0, null);
    }

    public List<Inventory> searchInventory(String keyword, int warehouseId, String stockStatus) {
        List<Inventory> inventoryList = new ArrayList<>();

        StringBuilder sql = new StringBuilder(
                "SELECT i.inventory_id, i.product_id, p.product_name, p.sku, p.category, p.minimum_stock, " +
                "i.warehouse_id, w.warehouse_name, i.quantity, i.reserved_quantity, i.in_transit_quantity " +
                "FROM inventory i " +
                "JOIN products p ON i.product_id = p.product_id " +
                "JOIN warehouses w ON i.warehouse_id = w.warehouse_id " +
                "WHERE 1=1 "
        );

        List<Object> parameters = new ArrayList<>();

        if (keyword != null && !keyword.trim().isEmpty()) {
            sql.append("AND (p.product_name LIKE ? OR p.sku LIKE ? OR p.category LIKE ?) ");
            String search = "%" + keyword.trim() + "%";
            parameters.add(search);
            parameters.add(search);
            parameters.add(search);
        }

        if (warehouseId > 0) {
            sql.append("AND i.warehouse_id = ? ");
            parameters.add(warehouseId);
        }

        if ("LOW".equalsIgnoreCase(stockStatus)) {
            sql.append("AND (i.quantity - i.reserved_quantity) <= p.minimum_stock AND (i.quantity - i.reserved_quantity) > 0 ");
        } else if ("OUT".equalsIgnoreCase(stockStatus)) {
            sql.append("AND (i.quantity - i.reserved_quantity) = 0 ");
        } else if ("NORMAL".equalsIgnoreCase(stockStatus)) {
            sql.append("AND (i.quantity - i.reserved_quantity) > p.minimum_stock ");
        }

        sql.append("ORDER BY p.product_id, i.warehouse_id");

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {

            for (int i = 0; i < parameters.size(); i++) {
                statement.setObject(i + 1, parameters.get(i));
            }

            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    inventoryList.add(mapInventory(rs));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        return inventoryList;
    }

    public Inventory getInventory(int productId, int warehouseId) {
        String sql =
                "SELECT i.inventory_id, i.product_id, p.product_name, p.sku, p.category, p.minimum_stock, " +
                "i.warehouse_id, w.warehouse_name, i.quantity, i.reserved_quantity, i.in_transit_quantity " +
                "FROM inventory i " +
                "JOIN products p ON i.product_id = p.product_id " +
                "JOIN warehouses w ON i.warehouse_id = w.warehouse_id " +
                "WHERE i.product_id = ? AND i.warehouse_id = ?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, productId);
            statement.setInt(2, warehouseId);

            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return mapInventory(rs);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    public boolean adjustStock(int productId, int warehouseId, int quantityChange, String reason, int performedBy) {
        if (productId <= 0 || warehouseId <= 0 || quantityChange == 0 || performedBy <= 0 || reason == null || reason.trim().isEmpty()) {
            return false;
        }

        String checkSql = "SELECT quantity, reserved_quantity FROM inventory WHERE product_id = ? AND warehouse_id = ? FOR UPDATE";
        String updateSql = "UPDATE inventory SET quantity = quantity + ? WHERE product_id = ? AND warehouse_id = ?";
        String insertSql = "INSERT INTO inventory (product_id, warehouse_id, quantity, reserved_quantity, in_transit_quantity) VALUES (?, ?, ?, 0, 0)";
        String txSql = "INSERT INTO stock_transactions (product_id, warehouse_id, transaction_type, quantity, reference_type, reason, performed_by) VALUES (?, ?, 'ADJUSTMENT', ?, 'MANUAL', ?, ?)";

        try (Connection connection = DBConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int currentOnHand = 0;
                int currentReserved = 0;
                boolean exists = false;

                try (PreparedStatement checkStmt = connection.prepareStatement(checkSql)) {
                    checkStmt.setInt(1, productId);
                    checkStmt.setInt(2, warehouseId);
                    try (ResultSet rs = checkStmt.executeQuery()) {
                        if (rs.next()) {
                            exists = true;
                            currentOnHand = rs.getInt("quantity");
                            currentReserved = rs.getInt("reserved_quantity");
                        }
                    }
                }

                // If reducing stock, on-hand cannot drop below reserved quantity, and cannot be negative
                if (exists) {
                    if (currentOnHand + quantityChange < currentReserved || currentOnHand + quantityChange < 0) {
                        connection.rollback();
                        return false;
                    }

                    try (PreparedStatement updateStmt = connection.prepareStatement(updateSql)) {
                        updateStmt.setInt(1, quantityChange);
                        updateStmt.setInt(2, productId);
                        updateStmt.setInt(3, warehouseId);
                        updateStmt.executeUpdate();
                    }
                } else {
                    if (quantityChange < 0) {
                        connection.rollback();
                        return false;
                    }
                    try (PreparedStatement insertStmt = connection.prepareStatement(insertSql)) {
                        insertStmt.setInt(1, productId);
                        insertStmt.setInt(2, warehouseId);
                        insertStmt.setInt(3, quantityChange);
                        insertStmt.executeUpdate();
                    }
                }

                // Ledger record
                try (PreparedStatement txStmt = connection.prepareStatement(txSql)) {
                    txStmt.setInt(1, productId);
                    txStmt.setInt(2, warehouseId);
                    txStmt.setInt(3, Math.abs(quantityChange));
                    txStmt.setString(4, reason.trim());
                    txStmt.setInt(5, performedBy);
                    txStmt.executeUpdate();
                }

                connection.commit();
                return true;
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

    private Inventory mapInventory(ResultSet rs) throws SQLException {
        Inventory inv = new Inventory();
        inv.setInventoryId(rs.getInt("inventory_id"));
        inv.setProductId(rs.getInt("product_id"));
        inv.setProductName(rs.getString("product_name"));
        inv.setSku(rs.getString("sku"));
        inv.setCategory(rs.getString("category"));
        inv.setMinimumStock(rs.getInt("minimum_stock"));
        inv.setWarehouseId(rs.getInt("warehouse_id"));
        inv.setWarehouseName(rs.getString("warehouse_name"));
        inv.setQuantity(rs.getInt("quantity"));
        inv.setReservedQuantity(rs.getInt("reserved_quantity"));
        inv.setInTransitQuantity(rs.getInt("in_transit_quantity"));
        return inv;
    }
}
