package com.inventory.dao;

import com.inventory.model.Transfer;
import com.inventory.util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class TransferDAO {

    public List<Transfer> getAllTransfers(Integer warehouseId) {
        List<Transfer> transfers = new ArrayList<>();
        String sql = "SELECT t.transfer_id, t.tracking_id, t.product_id, p.product_name, " +
                     "t.source_warehouse_id, w1.warehouse_name AS source_warehouse_name, " +
                     "t.destination_warehouse_id, w2.warehouse_name AS destination_warehouse_name, " +
                     "t.quantity, t.transferred_by, u.name AS user_name, " +
                     "t.status, t.created_at, t.dispatched_at, t.delivered_at " +
                     "FROM transfers t " +
                     "JOIN products p ON t.product_id = p.product_id " +
                     "JOIN warehouses w1 ON t.source_warehouse_id = w1.warehouse_id " +
                     "JOIN warehouses w2 ON t.destination_warehouse_id = w2.warehouse_id " +
                     "LEFT JOIN users u ON t.transferred_by = u.user_id ";

        if (warehouseId != null && warehouseId > 0) {
            sql += "WHERE t.source_warehouse_id = ? OR t.destination_warehouse_id = ? ";
        }
        sql += "ORDER BY t.transfer_id DESC";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            if (warehouseId != null && warehouseId > 0) {
                statement.setInt(1, warehouseId);
                statement.setInt(2, warehouseId);
            }

            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    transfers.add(mapTransfer(rs));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return transfers;
    }

    public Transfer getTransferById(int transferId) {
        String sql = "SELECT t.transfer_id, t.tracking_id, t.product_id, p.product_name, " +
                     "t.source_warehouse_id, w1.warehouse_name AS source_warehouse_name, " +
                     "t.destination_warehouse_id, w2.warehouse_name AS destination_warehouse_name, " +
                     "t.quantity, t.transferred_by, u.name AS user_name, " +
                     "t.status, t.created_at, t.dispatched_at, t.delivered_at " +
                     "FROM transfers t " +
                     "JOIN products p ON t.product_id = p.product_id " +
                     "JOIN warehouses w1 ON t.source_warehouse_id = w1.warehouse_id " +
                     "JOIN warehouses w2 ON t.destination_warehouse_id = w2.warehouse_id " +
                     "LEFT JOIN users u ON t.transferred_by = u.user_id " +
                     "WHERE t.transfer_id = ?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, transferId);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return mapTransfer(rs);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    public boolean createTransfer(int productId, int sourceWarehouseId, int destinationWarehouseId, int quantity, int transferredBy, String trackingId) {
        if (productId <= 0 || sourceWarehouseId <= 0 || destinationWarehouseId <= 0 || sourceWarehouseId == destinationWarehouseId || quantity <= 0) {
            return false;
        }

        String checkStockSql = "SELECT quantity, reserved_quantity FROM inventory WHERE product_id = ? AND warehouse_id = ?";
        String insertSql = "INSERT INTO transfers (tracking_id, product_id, source_warehouse_id, destination_warehouse_id, quantity, transferred_by, status) VALUES (?, ?, ?, ?, ?, ?, 'CREATED')";

        try (Connection connection = DBConnection.getConnection()) {
            // Verify source has sufficient available stock
            try (PreparedStatement checkStmt = connection.prepareStatement(checkStockSql)) {
                checkStmt.setInt(1, productId);
                checkStmt.setInt(2, sourceWarehouseId);
                try (ResultSet rs = checkStmt.executeQuery()) {
                    if (!rs.next()) return false;
                    int available = rs.getInt("quantity") - rs.getInt("reserved_quantity");
                    if (available < quantity) return false;
                }
            }

            if (trackingId == null || trackingId.trim().isEmpty()) {
                trackingId = "TRF-" + System.currentTimeMillis() % 1000000;
            }

            try (PreparedStatement insertStmt = connection.prepareStatement(insertSql)) {
                insertStmt.setString(1, trackingId.trim());
                insertStmt.setInt(2, productId);
                insertStmt.setInt(3, sourceWarehouseId);
                insertStmt.setInt(4, destinationWarehouseId);
                insertStmt.setInt(5, quantity);
                insertStmt.setInt(6, transferredBy > 0 ? transferredBy : 1);
                return insertStmt.executeUpdate() > 0;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean approveTransfer(int transferId, int approvedBy) {
        String sql = "UPDATE transfers SET status = 'APPROVED' WHERE transfer_id = ? AND status = 'CREATED'";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, transferId);
            return stmt.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean dispatchTransfer(int transferId, int dispatchedBy) {
        String lockTransferSql = "SELECT product_id, source_warehouse_id, destination_warehouse_id, quantity, status FROM transfers WHERE transfer_id = ? FOR UPDATE";
        String checkStockSql = "SELECT quantity, reserved_quantity FROM inventory WHERE product_id = ? AND warehouse_id = ? FOR UPDATE";
        String deductSourceSql = "UPDATE inventory SET quantity = quantity - ?, in_transit_quantity = in_transit_quantity + ? WHERE product_id = ? AND warehouse_id = ?";
        String updateTransferSql = "UPDATE transfers SET status = 'IN_TRANSIT', dispatched_at = CURRENT_TIMESTAMP WHERE transfer_id = ?";
        String txSql = "INSERT INTO stock_transactions (product_id, warehouse_id, transaction_type, quantity, reference_id, reference_type, reason, performed_by) VALUES (?, ?, 'TRANSFER_OUT', ?, ?, 'TRANSFER', 'Dispatched Transfer', ?)";

        try (Connection connection = DBConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int productId, sourceWarehouseId, quantity;
                String status;

                try (PreparedStatement stmt = connection.prepareStatement(lockTransferSql)) {
                    stmt.setInt(1, transferId);
                    try (ResultSet rs = stmt.executeQuery()) {
                        if (!rs.next()) { connection.rollback(); return false; }
                        productId = rs.getInt("product_id");
                        sourceWarehouseId = rs.getInt("source_warehouse_id");
                        quantity = rs.getInt("quantity");
                        status = rs.getString("status");
                    }
                }

                if (!"CREATED".equals(status) && !"APPROVED".equals(status)) {
                    connection.rollback();
                    return false;
                }

                try (PreparedStatement stmt = connection.prepareStatement(checkStockSql)) {
                    stmt.setInt(1, productId);
                    stmt.setInt(2, sourceWarehouseId);
                    try (ResultSet rs = stmt.executeQuery()) {
                        if (!rs.next()) { connection.rollback(); return false; }
                        int available = rs.getInt("quantity") - rs.getInt("reserved_quantity");
                        if (available < quantity) {
                            connection.rollback();
                            return false; // Insufficient stock
                        }
                    }
                }

                try (PreparedStatement stmt = connection.prepareStatement(deductSourceSql)) {
                    stmt.setInt(1, quantity);
                    stmt.setInt(2, quantity);
                    stmt.setInt(3, productId);
                    stmt.setInt(4, sourceWarehouseId);
                    if (stmt.executeUpdate() != 1) {
                        connection.rollback();
                        return false;
                    }
                }

                try (PreparedStatement stmt = connection.prepareStatement(updateTransferSql)) {
                    stmt.setInt(1, transferId);
                    stmt.executeUpdate();
                }

                try (PreparedStatement stmt = connection.prepareStatement(txSql)) {
                    stmt.setInt(1, productId);
                    stmt.setInt(2, sourceWarehouseId);
                    stmt.setInt(3, quantity);
                    stmt.setInt(4, transferId);
                    stmt.setInt(5, dispatchedBy > 0 ? dispatchedBy : 1);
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

    public boolean receiveTransfer(int transferId, int receivedBy) {
        String lockTransferSql = "SELECT product_id, source_warehouse_id, destination_warehouse_id, quantity, status FROM transfers WHERE transfer_id = ? FOR UPDATE";
        String deductSourceInTransitSql = "UPDATE inventory SET in_transit_quantity = in_transit_quantity - ? WHERE product_id = ? AND warehouse_id = ? AND in_transit_quantity >= ?";
        String upsertDestSql = "INSERT INTO inventory (product_id, warehouse_id, quantity, reserved_quantity, in_transit_quantity) VALUES (?, ?, ?, 0, 0) ON DUPLICATE KEY UPDATE quantity = quantity + VALUES(quantity)";
        String updateTransferSql = "UPDATE transfers SET status = 'DELIVERED', delivered_at = CURRENT_TIMESTAMP WHERE transfer_id = ?";
        String txSql = "INSERT INTO stock_transactions (product_id, warehouse_id, transaction_type, quantity, reference_id, reference_type, reason, performed_by) VALUES (?, ?, 'TRANSFER_IN', ?, ?, 'TRANSFER', 'Received Transfer', ?)";

        try (Connection connection = DBConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int productId, sourceWarehouseId, destinationWarehouseId, quantity;
                String status;

                try (PreparedStatement stmt = connection.prepareStatement(lockTransferSql)) {
                    stmt.setInt(1, transferId);
                    try (ResultSet rs = stmt.executeQuery()) {
                        if (!rs.next()) { connection.rollback(); return false; }
                        productId = rs.getInt("product_id");
                        sourceWarehouseId = rs.getInt("source_warehouse_id");
                        destinationWarehouseId = rs.getInt("destination_warehouse_id");
                        quantity = rs.getInt("quantity");
                        status = rs.getString("status");
                    }
                }

                if (!"IN_TRANSIT".equals(status) && !"DISPATCHED".equals(status)) {
                    connection.rollback();
                    return false; // Prevent duplicate receipt
                }

                try (PreparedStatement stmt = connection.prepareStatement(deductSourceInTransitSql)) {
                    stmt.setInt(1, quantity);
                    stmt.setInt(2, productId);
                    stmt.setInt(3, sourceWarehouseId);
                    stmt.setInt(4, quantity);
                    stmt.executeUpdate();
                }

                try (PreparedStatement stmt = connection.prepareStatement(upsertDestSql)) {
                    stmt.setInt(1, productId);
                    stmt.setInt(2, destinationWarehouseId);
                    stmt.setInt(3, quantity);
                    stmt.executeUpdate();
                }

                try (PreparedStatement stmt = connection.prepareStatement(updateTransferSql)) {
                    stmt.setInt(1, transferId);
                    stmt.executeUpdate();
                }

                try (PreparedStatement stmt = connection.prepareStatement(txSql)) {
                    stmt.setInt(1, productId);
                    stmt.setInt(2, destinationWarehouseId);
                    stmt.setInt(3, quantity);
                    stmt.setInt(4, transferId);
                    stmt.setInt(5, receivedBy > 0 ? receivedBy : 1);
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

    public boolean cancelTransfer(int transferId, int cancelledBy) {
        String sql = "UPDATE transfers SET status = 'CANCELLED' WHERE transfer_id = ? AND status IN ('CREATED', 'APPROVED', 'DRAFT')";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, transferId);
            return stmt.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    private Transfer mapTransfer(ResultSet rs) throws SQLException {
        Transfer t = new Transfer();
        t.setTransferId(rs.getInt("transfer_id"));
        t.setTrackingId(rs.getString("tracking_id"));
        t.setProductId(rs.getInt("product_id"));
        t.setProductName(rs.getString("product_name"));
        t.setSourceWarehouseId(rs.getInt("source_warehouse_id"));
        t.setSourceWarehouseName(rs.getString("source_warehouse_name"));
        t.setDestinationWarehouseId(rs.getInt("destination_warehouse_id"));
        t.setDestinationWarehouseName(rs.getString("destination_warehouse_name"));
        t.setQuantity(rs.getInt("quantity"));
        t.setTransferredBy(rs.getInt("transferred_by"));
        t.setTransferredByName(rs.getString("user_name"));
        t.setStatus(rs.getString("status"));
        if (rs.getTimestamp("created_at") != null) {
            t.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        }
        if (rs.getTimestamp("dispatched_at") != null) {
            t.setDispatchedAt(rs.getTimestamp("dispatched_at").toLocalDateTime());
        }
        if (rs.getTimestamp("delivered_at") != null) {
            t.setDeliveredAt(rs.getTimestamp("delivered_at").toLocalDateTime());
        }
        return t;
    }
}
