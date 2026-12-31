package com.inventory.dao;

import com.inventory.model.StockCount;
import com.inventory.model.StockCountItem;
import com.inventory.util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class StockCountDAO {

    public List<StockCount> getAllStockCounts(Integer warehouseId) {
        List<StockCount> list = new ArrayList<>();
        String sql = "SELECT sc.count_id, sc.warehouse_id, w.warehouse_name, sc.conducted_by, u.name AS user_name, " +
                     "sc.status, sc.notes, sc.created_at, sc.completed_at " +
                     "FROM stock_counts sc " +
                     "JOIN warehouses w ON sc.warehouse_id = w.warehouse_id " +
                     "JOIN users u ON sc.conducted_by = u.user_id ";

        if (warehouseId != null && warehouseId > 0) {
            sql += "WHERE sc.warehouse_id = ? ";
        }
        sql += "ORDER BY sc.count_id DESC";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql)) {

            if (warehouseId != null && warehouseId > 0) {
                stmt.setInt(1, warehouseId);
            }

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    StockCount c = new StockCount();
                    c.setCountId(rs.getInt("count_id"));
                    c.setWarehouseId(rs.getInt("warehouse_id"));
                    c.setWarehouseName(rs.getString("warehouse_name"));
                    c.setConductedBy(rs.getInt("conducted_by"));
                    c.setConductedByName(rs.getString("user_name"));
                    c.setStatus(rs.getString("status"));
                    c.setNotes(rs.getString("notes"));
                    if (rs.getTimestamp("created_at") != null) {
                        c.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                    }
                    if (rs.getTimestamp("completed_at") != null) {
                        c.setCompletedAt(rs.getTimestamp("completed_at").toLocalDateTime());
                    }
                    list.add(c);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    public StockCount getStockCountById(int countId) {
        String sql = "SELECT sc.count_id, sc.warehouse_id, w.warehouse_name, sc.conducted_by, u.name AS user_name, " +
                     "sc.status, sc.notes, sc.created_at, sc.completed_at " +
                     "FROM stock_counts sc " +
                     "JOIN warehouses w ON sc.warehouse_id = w.warehouse_id " +
                     "JOIN users u ON sc.conducted_by = u.user_id " +
                     "WHERE sc.count_id = ?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql)) {

            stmt.setInt(1, countId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    StockCount c = new StockCount();
                    c.setCountId(rs.getInt("count_id"));
                    c.setWarehouseId(rs.getInt("warehouse_id"));
                    c.setWarehouseName(rs.getString("warehouse_name"));
                    c.setConductedBy(rs.getInt("conducted_by"));
                    c.setConductedByName(rs.getString("user_name"));
                    c.setStatus(rs.getString("status"));
                    c.setNotes(rs.getString("notes"));
                    if (rs.getTimestamp("created_at") != null) {
                        c.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                    }
                    if (rs.getTimestamp("completed_at") != null) {
                        c.setCompletedAt(rs.getTimestamp("completed_at").toLocalDateTime());
                    }
                    c.setItems(getItemsByCountId(connection, countId));
                    return c;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    public List<StockCountItem> getItemsByCountId(Connection connection, int countId) throws SQLException {
        List<StockCountItem> items = new ArrayList<>();
        String sql = "SELECT sci.item_id, sci.count_id, sci.product_id, p.product_name, p.sku, " +
                     "sci.system_quantity, sci.counted_quantity, sci.discrepancy, sci.adjustment_transaction_id " +
                     "FROM stock_count_items sci " +
                     "JOIN products p ON sci.product_id = p.product_id " +
                     "WHERE sci.count_id = ? ORDER BY p.product_name";

        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, countId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    StockCountItem item = new StockCountItem();
                    item.setItemId(rs.getInt("item_id"));
                    item.setCountId(rs.getInt("count_id"));
                    item.setProductId(rs.getInt("product_id"));
                    item.setProductName(rs.getString("product_name"));
                    item.setSku(rs.getString("sku"));
                    item.setSystemQuantity(rs.getInt("system_quantity"));
                    item.setCountedQuantity(rs.getInt("counted_quantity"));
                    item.setDiscrepancy(rs.getInt("discrepancy"));
                    item.setAdjustmentTransactionId(rs.getObject("adjustment_transaction_id", Integer.class));
                    items.add(item);
                }
            }
        }
        return items;
    }

    public int startStockCount(int warehouseId, int conductedBy, String notes) {
        String insertCountSql = "INSERT INTO stock_counts (warehouse_id, conducted_by, status, notes) VALUES (?, ?, 'IN_PROGRESS', ?)";
        String getInventorySql = "SELECT p.product_id, COALESCE(i.quantity, 0) AS current_qty " +
                                "FROM products p " +
                                "LEFT JOIN inventory i ON p.product_id = i.product_id AND i.warehouse_id = ? " +
                                "WHERE p.status = TRUE";
        String insertItemSql = "INSERT INTO stock_count_items (count_id, product_id, system_quantity, counted_quantity, discrepancy) VALUES (?, ?, ?, ?, 0)";

        try (Connection connection = DBConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int countId;
                try (PreparedStatement stmt = connection.prepareStatement(insertCountSql, Statement.RETURN_GENERATED_KEYS)) {
                    stmt.setInt(1, warehouseId);
                    stmt.setInt(2, conductedBy);
                    stmt.setString(3, notes != null ? notes.trim() : "Physical Stock Count");
                    stmt.executeUpdate();

                    try (ResultSet keys = stmt.getGeneratedKeys()) {
                        if (!keys.next()) { connection.rollback(); return -1; }
                        countId = keys.getInt(1);
                    }
                }

                try (PreparedStatement getInvStmt = connection.prepareStatement(getInventorySql);
                     PreparedStatement insertItemStmt = connection.prepareStatement(insertItemSql)) {

                    getInvStmt.setInt(1, warehouseId);
                    try (ResultSet rs = getInvStmt.executeQuery()) {
                        while (rs.next()) {
                            int prodId = rs.getInt("product_id");
                            int sysQty = rs.getInt("current_qty");

                            insertItemStmt.setInt(1, countId);
                            insertItemStmt.setInt(2, prodId);
                            insertItemStmt.setInt(3, sysQty);
                            insertItemStmt.setInt(4, sysQty); // default counted to current system qty
                            insertItemStmt.executeUpdate();
                        }
                    }
                }

                connection.commit();
                return countId;
            } catch (Exception e) {
                connection.rollback();
                e.printStackTrace();
                return -1;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return -1;
        }
    }

    public boolean recordItemCounts(int countId, int productId, int countedQuantity) {
        String sql = "UPDATE stock_count_items SET counted_quantity = ?, discrepancy = (? - system_quantity) " +
                     "WHERE count_id = ? AND product_id = ?";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, countedQuantity);
            stmt.setInt(2, countedQuantity);
            stmt.setInt(3, countId);
            stmt.setInt(4, productId);
            return stmt.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean reconcileAndAdjust(int countId, int authorizedBy) {
        String lockCountSql = "SELECT warehouse_id, status FROM stock_counts WHERE count_id = ? FOR UPDATE";
        String getItemsSql = "SELECT item_id, product_id, system_quantity, counted_quantity, discrepancy FROM stock_count_items WHERE count_id = ?";
        String updateInvSql = "INSERT INTO inventory (product_id, warehouse_id, quantity, reserved_quantity, in_transit_quantity) " +
                              "VALUES (?, ?, ?, 0, 0) ON DUPLICATE KEY UPDATE quantity = VALUES(quantity)";
        String txSql = "INSERT INTO stock_transactions (product_id, warehouse_id, transaction_type, quantity, reference_id, reference_type, reason, performed_by) " +
                       "VALUES (?, ?, 'ADJUSTMENT', ?, ?, 'STOCK_COUNT', ?, ?)";
        String linkTxSql = "UPDATE stock_count_items SET adjustment_transaction_id = ? WHERE item_id = ?";
        String updateCountSql = "UPDATE stock_counts SET status = 'COMPLETED', completed_at = CURRENT_TIMESTAMP WHERE count_id = ?";

        try (Connection connection = DBConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int warehouseId;
                String status;

                try (PreparedStatement stmt = connection.prepareStatement(lockCountSql)) {
                    stmt.setInt(1, countId);
                    try (ResultSet rs = stmt.executeQuery()) {
                        if (!rs.next()) { connection.rollback(); return false; }
                        warehouseId = rs.getInt("warehouse_id");
                        status = rs.getString("status");
                    }
                }

                if (!"IN_PROGRESS".equals(status)) {
                    connection.rollback();
                    return false; // Already completed or cancelled
                }

                List<StockCountItem> items = new ArrayList<>();
                try (PreparedStatement stmt = connection.prepareStatement(getItemsSql)) {
                    stmt.setInt(1, countId);
                    try (ResultSet rs = stmt.executeQuery()) {
                        while (rs.next()) {
                            StockCountItem item = new StockCountItem();
                            item.setItemId(rs.getInt("item_id"));
                            item.setProductId(rs.getInt("product_id"));
                            item.setSystemQuantity(rs.getInt("system_quantity"));
                            item.setCountedQuantity(rs.getInt("counted_quantity"));
                            item.setDiscrepancy(rs.getInt("discrepancy"));
                            items.add(item);
                        }
                    }
                }

                for (StockCountItem item : items) {
                    if (item.getDiscrepancy() != 0) {
                        // Update inventory on-hand balance to match physical count
                        try (PreparedStatement stmt = connection.prepareStatement(updateInvSql)) {
                            stmt.setInt(1, item.getProductId());
                            stmt.setInt(2, warehouseId);
                            stmt.setInt(3, item.getCountedQuantity());
                            stmt.executeUpdate();
                        }

                        // Create auditable stock transaction
                        int txId = 0;
                        try (PreparedStatement stmt = connection.prepareStatement(txSql, Statement.RETURN_GENERATED_KEYS)) {
                            stmt.setInt(1, item.getProductId());
                            stmt.setInt(2, warehouseId);
                            stmt.setInt(3, Math.abs(item.getDiscrepancy()));
                            stmt.setInt(4, countId);
                            stmt.setString(5, "Physical Count Discrepancy Adjustment (" + (item.getDiscrepancy() > 0 ? "+" : "") + item.getDiscrepancy() + ")");
                            stmt.setInt(6, authorizedBy);
                            stmt.executeUpdate();

                            try (ResultSet keys = stmt.getGeneratedKeys()) {
                                if (keys.next()) txId = keys.getInt(1);
                            }
                        }

                        if (txId > 0) {
                            try (PreparedStatement stmt = connection.prepareStatement(linkTxSql)) {
                                stmt.setInt(1, txId);
                                stmt.setInt(2, item.getItemId());
                                stmt.executeUpdate();
                            }
                        }
                    }
                }

                try (PreparedStatement stmt = connection.prepareStatement(updateCountSql)) {
                    stmt.setInt(1, countId);
                    stmt.executeUpdate();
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
}
