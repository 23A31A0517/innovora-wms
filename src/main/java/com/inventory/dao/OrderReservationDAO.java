package com.inventory.dao;

import com.inventory.model.OrderReservation;
import com.inventory.model.OrderReservationItem;
import com.inventory.util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class OrderReservationDAO {

    public List<OrderReservation> getAllReservations(Integer warehouseId) {
        List<OrderReservation> list = new ArrayList<>();
        String sql = "SELECT r.reservation_id, r.order_reference, r.warehouse_id, w.warehouse_name, r.status, r.notes, r.created_at, r.updated_at " +
                     "FROM order_reservations r " +
                     "JOIN warehouses w ON r.warehouse_id = w.warehouse_id ";
        if (warehouseId != null && warehouseId > 0) {
            sql += "WHERE r.warehouse_id = ? ";
        }
        sql += "ORDER BY r.reservation_id DESC";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            if (warehouseId != null && warehouseId > 0) {
                statement.setInt(1, warehouseId);
            }

            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    OrderReservation r = new OrderReservation();
                    r.setReservationId(rs.getInt("reservation_id"));
                    r.setOrderReference(rs.getString("order_reference"));
                    r.setWarehouseId(rs.getInt("warehouse_id"));
                    r.setWarehouseName(rs.getString("warehouse_name"));
                    r.setStatus(rs.getString("status"));
                    r.setNotes(rs.getString("notes"));
                    if (rs.getTimestamp("created_at") != null) {
                        r.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                    }
                    if (rs.getTimestamp("updated_at") != null) {
                        r.setUpdatedAt(rs.getTimestamp("updated_at").toLocalDateTime());
                    }
                    list.add(r);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    public OrderReservation findByOrderReference(String orderReference) {
        if (orderReference == null) return null;
        String sql = "SELECT r.reservation_id, r.order_reference, r.warehouse_id, w.warehouse_name, r.status, r.notes, r.created_at, r.updated_at " +
                     "FROM order_reservations r " +
                     "JOIN warehouses w ON r.warehouse_id = w.warehouse_id " +
                     "WHERE r.order_reference = ?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, orderReference.trim());
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    OrderReservation r = new OrderReservation();
                    r.setReservationId(rs.getInt("reservation_id"));
                    r.setOrderReference(rs.getString("order_reference"));
                    r.setWarehouseId(rs.getInt("warehouse_id"));
                    r.setWarehouseName(rs.getString("warehouse_name"));
                    r.setStatus(rs.getString("status"));
                    r.setNotes(rs.getString("notes"));
                    if (rs.getTimestamp("created_at") != null) {
                        r.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                    }
                    if (rs.getTimestamp("updated_at") != null) {
                        r.setUpdatedAt(rs.getTimestamp("updated_at").toLocalDateTime());
                    }
                    r.setItems(getItemsByReservationId(connection, r.getReservationId()));
                    return r;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    public List<OrderReservationItem> getItemsByReservationId(Connection connection, int reservationId) throws SQLException {
        List<OrderReservationItem> items = new ArrayList<>();
        String sql = "SELECT ri.item_id, ri.reservation_id, ri.product_id, p.product_name, p.sku, ri.quantity, ri.dispatched_quantity " +
                     "FROM order_reservation_items ri " +
                     "JOIN products p ON ri.product_id = p.product_id " +
                     "WHERE ri.reservation_id = ?";

        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, reservationId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    OrderReservationItem item = new OrderReservationItem();
                    item.setItemId(rs.getInt("item_id"));
                    item.setReservationId(rs.getInt("reservation_id"));
                    item.setProductId(rs.getInt("product_id"));
                    item.setProductName(rs.getString("product_name"));
                    item.setSku(rs.getString("sku"));
                    item.setQuantity(rs.getInt("quantity"));
                    item.setDispatchedQuantity(rs.getInt("dispatched_quantity"));
                    items.add(item);
                }
            }
        }
        return items;
    }

    public boolean createReservation(String orderReference, int warehouseId, List<OrderReservationItem> items, String notes, int performedBy) {
        if (orderReference == null || orderReference.trim().isEmpty() || warehouseId <= 0 || items == null || items.isEmpty()) {
            return false;
        }

        String checkOrderSql = "SELECT reservation_id FROM order_reservations WHERE order_reference = ?";
        String checkStockSql = "SELECT quantity, reserved_quantity FROM inventory WHERE product_id = ? AND warehouse_id = ? FOR UPDATE";
        String updateReserveSql = "UPDATE inventory SET reserved_quantity = reserved_quantity + ? WHERE product_id = ? AND warehouse_id = ?";
        String insertReservationSql = "INSERT INTO order_reservations (order_reference, warehouse_id, status, notes) VALUES (?, ?, 'RESERVED', ?)";
        String insertItemSql = "INSERT INTO order_reservation_items (reservation_id, product_id, quantity) VALUES (?, ?, ?)";

        try (Connection connection = DBConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                // 1. Check order reference uniqueness
                try (PreparedStatement stmt = connection.prepareStatement(checkOrderSql)) {
                    stmt.setString(1, orderReference.trim());
                    try (ResultSet rs = stmt.executeQuery()) {
                        if (rs.next()) {
                            connection.rollback();
                            return false; // Order reference already exists
                        }
                    }
                }

                // 2. Concurrency-safe check of stock availability for ALL items
                for (OrderReservationItem item : items) {
                    if (item.getQuantity() <= 0) {
                        connection.rollback();
                        return false;
                    }

                    try (PreparedStatement checkStmt = connection.prepareStatement(checkStockSql)) {
                        checkStmt.setInt(1, item.getProductId());
                        checkStmt.setInt(2, warehouseId);
                        try (ResultSet rs = checkStmt.executeQuery()) {
                            if (!rs.next()) {
                                connection.rollback();
                                return false; // Product not stocked in warehouse
                            }
                            int onHand = rs.getInt("quantity");
                            int reserved = rs.getInt("reserved_quantity");
                            int available = onHand - reserved;

                            if (available < item.getQuantity()) {
                                // Insufficient available stock: reject reservation atomically without partial reservation
                                connection.rollback();
                                return false;
                            }
                        }
                    }
                }

                // 3. Create Order Reservation parent record
                int reservationId;
                try (PreparedStatement insertResStmt = connection.prepareStatement(insertReservationSql, Statement.RETURN_GENERATED_KEYS)) {
                    insertResStmt.setString(1, orderReference.trim());
                    insertResStmt.setInt(2, warehouseId);
                    insertResStmt.setString(3, notes != null ? notes.trim() : "Online Order Reservation");
                    insertResStmt.executeUpdate();

                    try (ResultSet keys = insertResStmt.getGeneratedKeys()) {
                        if (!keys.next()) {
                            connection.rollback();
                            return false;
                        }
                        reservationId = keys.getInt(1);
                    }
                }

                // 4. Update reserved quantities and insert line items
                for (OrderReservationItem item : items) {
                    try (PreparedStatement updateStmt = connection.prepareStatement(updateReserveSql)) {
                        updateStmt.setInt(1, item.getQuantity());
                        updateStmt.setInt(2, item.getProductId());
                        updateStmt.setInt(3, warehouseId);
                        updateStmt.executeUpdate();
                    }

                    try (PreparedStatement itemStmt = connection.prepareStatement(insertItemSql)) {
                        itemStmt.setInt(1, reservationId);
                        itemStmt.setInt(2, item.getProductId());
                        itemStmt.setInt(3, item.getQuantity());
                        itemStmt.executeUpdate();
                    }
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

    public boolean dispatchReservation(String orderReference, int performedBy) {
        if (orderReference == null) return false;

        String lockResSql = "SELECT reservation_id, warehouse_id, status FROM order_reservations WHERE order_reference = ? FOR UPDATE";
        String lockItemSql = "SELECT product_id, quantity FROM order_reservation_items WHERE reservation_id = ?";
        String deductStockSql = "UPDATE inventory SET quantity = quantity - ?, reserved_quantity = reserved_quantity - ? WHERE product_id = ? AND warehouse_id = ? AND quantity >= ? AND reserved_quantity >= ?";
        String updateResSql = "UPDATE order_reservations SET status = 'DISPATCHED' WHERE reservation_id = ?";
        String updateItemSql = "UPDATE order_reservation_items SET dispatched_quantity = quantity WHERE reservation_id = ?";
        String txSql = "INSERT INTO stock_transactions (product_id, warehouse_id, transaction_type, quantity, reference_id, reference_type, reason, performed_by) VALUES (?, ?, 'SALE_OUT', ?, ?, 'ORDER_DISPATCH', ?, ?)";

        try (Connection connection = DBConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int reservationId;
                int warehouseId;
                String currentStatus;

                try (PreparedStatement stmt = connection.prepareStatement(lockResSql)) {
                    stmt.setString(1, orderReference.trim());
                    try (ResultSet rs = stmt.executeQuery()) {
                        if (!rs.next()) {
                            connection.rollback();
                            return false;
                        }
                        reservationId = rs.getInt("reservation_id");
                        warehouseId = rs.getInt("warehouse_id");
                        currentStatus = rs.getString("status");
                    }
                }

                if (!"RESERVED".equals(currentStatus)) {
                    // Cannot double-dispatch or dispatch cancelled order
                    connection.rollback();
                    return false;
                }

                List<OrderReservationItem> items = new ArrayList<>();
                try (PreparedStatement stmt = connection.prepareStatement(lockItemSql)) {
                    stmt.setInt(1, reservationId);
                    try (ResultSet rs = stmt.executeQuery()) {
                        while (rs.next()) {
                            items.add(new OrderReservationItem(rs.getInt("product_id"), rs.getInt("quantity")));
                        }
                    }
                }

                for (OrderReservationItem item : items) {
                    try (PreparedStatement stmt = connection.prepareStatement(deductStockSql)) {
                        stmt.setInt(1, item.getQuantity());
                        stmt.setInt(2, item.getQuantity());
                        stmt.setInt(3, item.getProductId());
                        stmt.setInt(4, warehouseId);
                        stmt.setInt(5, item.getQuantity());
                        stmt.setInt(6, item.getQuantity());

                        int affected = stmt.executeUpdate();
                        if (affected != 1) {
                            connection.rollback();
                            return false;
                        }
                    }

                    // Audit ledger entry
                    try (PreparedStatement stmt = connection.prepareStatement(txSql)) {
                        stmt.setInt(1, item.getProductId());
                        stmt.setInt(2, warehouseId);
                        stmt.setInt(3, item.getQuantity());
                        stmt.setInt(4, reservationId);
                        stmt.setString(5, "Order Dispatch: " + orderReference.trim());
                        stmt.setInt(6, performedBy > 0 ? performedBy : 1);
                        stmt.executeUpdate();
                    }
                }

                try (PreparedStatement stmt = connection.prepareStatement(updateResSql)) {
                    stmt.setInt(1, reservationId);
                    stmt.executeUpdate();
                }

                try (PreparedStatement stmt = connection.prepareStatement(updateItemSql)) {
                    stmt.setInt(1, reservationId);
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

    public boolean cancelReservation(String orderReference, int performedBy) {
        if (orderReference == null) return false;

        String lockResSql = "SELECT reservation_id, warehouse_id, status FROM order_reservations WHERE order_reference = ? FOR UPDATE";
        String lockItemSql = "SELECT product_id, quantity FROM order_reservation_items WHERE reservation_id = ?";
        String releaseReserveSql = "UPDATE inventory SET reserved_quantity = reserved_quantity - ? WHERE product_id = ? AND warehouse_id = ? AND reserved_quantity >= ?";
        String updateResSql = "UPDATE order_reservations SET status = 'CANCELLED' WHERE reservation_id = ?";

        try (Connection connection = DBConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int reservationId;
                int warehouseId;
                String currentStatus;

                try (PreparedStatement stmt = connection.prepareStatement(lockResSql)) {
                    stmt.setString(1, orderReference.trim());
                    try (ResultSet rs = stmt.executeQuery()) {
                        if (!rs.next()) {
                            connection.rollback();
                            return false;
                        }
                        reservationId = rs.getInt("reservation_id");
                        warehouseId = rs.getInt("warehouse_id");
                        currentStatus = rs.getString("status");
                    }
                }

                if (!"RESERVED".equals(currentStatus)) {
                    // Cannot cancel already dispatched or cancelled reservation
                    connection.rollback();
                    return false;
                }

                List<OrderReservationItem> items = new ArrayList<>();
                try (PreparedStatement stmt = connection.prepareStatement(lockItemSql)) {
                    stmt.setInt(1, reservationId);
                    try (ResultSet rs = stmt.executeQuery()) {
                        while (rs.next()) {
                            items.add(new OrderReservationItem(rs.getInt("product_id"), rs.getInt("quantity")));
                        }
                    }
                }

                for (OrderReservationItem item : items) {
                    try (PreparedStatement stmt = connection.prepareStatement(releaseReserveSql)) {
                        stmt.setInt(1, item.getQuantity());
                        stmt.setInt(2, item.getProductId());
                        stmt.setInt(3, warehouseId);
                        stmt.setInt(4, item.getQuantity());
                        stmt.executeUpdate();
                    }
                }

                try (PreparedStatement stmt = connection.prepareStatement(updateResSql)) {
                    stmt.setInt(1, reservationId);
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

    public boolean recordPosSale(String receiptNumber, int warehouseId, int productId, int quantity, int performedBy) {
        if (warehouseId <= 0 || productId <= 0 || quantity <= 0) return false;

        String checkStockSql = "SELECT quantity, reserved_quantity FROM inventory WHERE product_id = ? AND warehouse_id = ? FOR UPDATE";
        String deductStockSql = "UPDATE inventory SET quantity = quantity - ? WHERE product_id = ? AND warehouse_id = ? AND (quantity - reserved_quantity) >= ?";
        String txSql = "INSERT INTO stock_transactions (product_id, warehouse_id, transaction_type, quantity, reference_type, reason, performed_by) VALUES (?, ?, 'SALE_OUT', ?, 'POS_SALE', ?, ?)";

        try (Connection connection = DBConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement checkStmt = connection.prepareStatement(checkStockSql)) {
                    checkStmt.setInt(1, productId);
                    checkStmt.setInt(2, warehouseId);
                    try (ResultSet rs = checkStmt.executeQuery()) {
                        if (!rs.next()) {
                            connection.rollback();
                            return false;
                        }
                        int onHand = rs.getInt("quantity");
                        int reserved = rs.getInt("reserved_quantity");
                        int available = onHand - reserved;
                        if (available < quantity) {
                            connection.rollback();
                            return false; // Insufficient available stock without violating reservations
                        }
                    }
                }

                try (PreparedStatement deductStmt = connection.prepareStatement(deductStockSql)) {
                    deductStmt.setInt(1, quantity);
                    deductStmt.setInt(2, productId);
                    deductStmt.setInt(3, warehouseId);
                    deductStmt.setInt(4, quantity);
                    if (deductStmt.executeUpdate() != 1) {
                        connection.rollback();
                        return false;
                    }
                }

                try (PreparedStatement txStmt = connection.prepareStatement(txSql)) {
                    txStmt.setInt(1, productId);
                    txStmt.setInt(2, warehouseId);
                    txStmt.setInt(3, quantity);
                    txStmt.setString(4, "POS Sale: " + (receiptNumber != null ? receiptNumber : "COUNTER"));
                    txStmt.setInt(5, performedBy > 0 ? performedBy : 1);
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
}
