
package com.inventory.dao;

import com.inventory.util.DBConnection;
import com.inventory.util.SchemaSupport;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class StaffOperationsDAO {

    /**
     * Records one complete inspection for one shipment item.
     * Good stock enters inventory and putaway-pending stock.
     * Damaged and missing quantities are recorded as discrepancies.
     */
    public boolean inspectShipmentItem(
            int shipmentItemId,
            int warehouseId,
            int goodQty,
            int damagedQty,
            int missingQty,
            String notes,
            int staffUserId) {

        if (shipmentItemId <= 0 || warehouseId <= 0 || staffUserId <= 0
                || goodQty < 0 || damagedQty < 0 || missingQty < 0
                || goodQty + damagedQty + missingQty <= 0
                || notes != null && notes.trim().length() > 255) {
            return false;
        }

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);

            try {
                int shipmentId;
                int productId;
                int expectedQty;
                Integer poItemId;
                Integer linkedPoId;
                String shipmentStatus;

                // 1. Lock and validate shipment item and shipment.
                String itemSql =
                        "SELECT si.shipment_id, si.product_id, si.expected_quantity, " +
                        "si.purchase_order_item_id, s.purchase_order_id, " +
                        "s.warehouse_id, s.shipment_type, s.status " +
                        "FROM shipment_items si " +
                        "JOIN shipments s ON s.shipment_id = si.shipment_id " +
                        "WHERE si.shipment_item_id = ? FOR UPDATE";

                try (PreparedStatement stmt = conn.prepareStatement(itemSql)) {
                    stmt.setInt(1, shipmentItemId);

                    try (ResultSet rs = stmt.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            return false;
                        }

                        shipmentId = rs.getInt("shipment_id");
                        productId = rs.getInt("product_id");
                        expectedQty = rs.getInt("expected_quantity");
                        poItemId = (Integer) rs.getObject("purchase_order_item_id");
                        linkedPoId = (Integer) rs.getObject("purchase_order_id");

                        if (rs.getInt("warehouse_id") != warehouseId
                                || !"INBOUND".equals(rs.getString("shipment_type"))) {
                            conn.rollback();
                            return false;
                        }

                        shipmentStatus = rs.getString("status");
                    }
                }

                if ("RECEIVED".equals(shipmentStatus)
                        || "PUTAWAY".equals(shipmentStatus)
                        || "CANCELLED".equals(shipmentStatus)
                        || "DELIVERED".equals(shipmentStatus)) {
                    conn.rollback();
                    return false;
                }

                // 2. This academic version allows one complete inspection per item.
                if (goodQty + damagedQty + missingQty != expectedQty) {
                    conn.rollback();
                    return false;
                }

                try (PreparedStatement stmt = conn.prepareStatement(
                        "SELECT COUNT(*) FROM shipment_item_inspections " +
                        "WHERE shipment_item_id = ?")) {
                    stmt.setInt(1, shipmentItemId);

                    try (ResultSet rs = stmt.executeQuery()) {
                        if (rs.next() && rs.getInt(1) > 0) {
                            conn.rollback();
                            return false;
                        }
                    }
                }

                // 3. Validate and lock the exact purchase-order line, if linked.
                if (linkedPoId != null) {
                    if (poItemId == null) {
                        conn.rollback();
                        return false;
                    }

                    String poStatus;
                    try (PreparedStatement stmt = conn.prepareStatement(
                            "SELECT warehouse_id, status FROM purchase_orders " +
                            "WHERE purchase_order_id = ? FOR UPDATE")) {
                        stmt.setInt(1, linkedPoId);

                        try (ResultSet rs = stmt.executeQuery()) {
                            if (!rs.next()
                                    || rs.getInt("warehouse_id") != warehouseId) {
                                conn.rollback();
                                return false;
                            }
                            poStatus = rs.getString("status");
                        }
                    }

                    if (!"APPROVED".equals(poStatus)
                            && !"ORDERED".equals(poStatus)
                            && !"PARTIALLY_RECEIVED".equals(poStatus)) {
                        conn.rollback();
                        return false;
                    }

                    try (PreparedStatement stmt = conn.prepareStatement(
                            "SELECT product_id, quantity, received_quantity " +
                            "FROM purchase_order_items " +
                            "WHERE purchase_order_item_id = ? " +
                            "AND purchase_order_id = ? FOR UPDATE")) {
                        stmt.setInt(1, poItemId);
                        stmt.setInt(2, linkedPoId);

                        try (ResultSet rs = stmt.executeQuery()) {
                            if (!rs.next()
                                    || rs.getInt("product_id") != productId
                                    || rs.getInt("received_quantity") + goodQty
                                        > rs.getInt("quantity")) {
                                conn.rollback();
                                return false;
                            }
                        }
                    }
                } else if (poItemId != null) {
                    conn.rollback();
                    return false;
                }

                // 4. Record the inspection.
                int inspectionId;

                try (PreparedStatement stmt = conn.prepareStatement(
                        "INSERT INTO shipment_item_inspections " +
                        "(shipment_item_id, good_quantity, damaged_quantity, " +
                        "missing_quantity, notes, inspected_by) " +
                        "VALUES (?, ?, ?, ?, ?, ?)",
                        PreparedStatement.RETURN_GENERATED_KEYS)) {

                    stmt.setInt(1, shipmentItemId);
                    stmt.setInt(2, goodQty);
                    stmt.setInt(3, damagedQty);
                    stmt.setInt(4, missingQty);
                    stmt.setString(5,
                            notes == null || notes.isBlank() ? null : notes.trim());
                    stmt.setInt(6, staffUserId);
                    stmt.executeUpdate();

                    try (ResultSet keys = stmt.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Inspection ID was not generated.");
                        }
                        inspectionId = keys.getInt(1);
                    }
                }

                // 5. Add only good units to physical and putaway-pending stock.
                if (goodQty > 0) {
                    try (PreparedStatement stmt = conn.prepareStatement(
                            "INSERT INTO inventory " +
                            "(product_id, warehouse_id, quantity, reserved_quantity, " +
                            "putaway_pending_quantity, in_transit_quantity) " +
                            "VALUES (?, ?, ?, 0, ?, 0) " +
                            "ON DUPLICATE KEY UPDATE " +
                            "quantity = quantity + VALUES(quantity), " +
                            "putaway_pending_quantity = " +
                            "putaway_pending_quantity + VALUES(putaway_pending_quantity)")) {

                        stmt.setInt(1, productId);
                        stmt.setInt(2, warehouseId);
                        stmt.setInt(3, goodQty);
                        stmt.setInt(4, goodQty);
                        stmt.executeUpdate();
                    }

                    // 6. Trace stock movement to the exact shipment item.
                    try (PreparedStatement stmt = conn.prepareStatement(
                            "INSERT INTO stock_transactions " +
                            "(product_id, warehouse_id, transaction_type, quantity, " +
                            "reference_id, reference_type, reason, performed_by) " +
                            "VALUES (?, ?, ?, ?, ?, 'SHIPMENT_ITEM', ?, ?)")) {

                        stmt.setInt(1, productId);
                        stmt.setInt(2, warehouseId);
                        stmt.setString(3,
                                linkedPoId != null ? "PURCHASE_IN" : "STOCK_IN");
                        stmt.setInt(4, goodQty);
                        stmt.setInt(5, shipmentItemId);
                        stmt.setString(6,
                                "Receiving inspection for shipment item #" + shipmentItemId);
                        stmt.setInt(7, staffUserId);
                        stmt.executeUpdate();
                    }
                }

                // 7. Update the exact PO line and recalculate PO status.
                if (linkedPoId != null && goodQty > 0) {
                    try (PreparedStatement stmt = conn.prepareStatement(
                            "UPDATE purchase_order_items " +
                            "SET received_quantity = received_quantity + ? " +
                            "WHERE purchase_order_item_id = ?")) {
                        stmt.setInt(1, goodQty);
                        stmt.setInt(2, poItemId);

                        if (stmt.executeUpdate() != 1) {
                            throw new SQLException("Purchase-order line update failed.");
                        }
                    }

                    int totalLines;
                    int fulfilledLines;
                    int linesWithReceipts;

                    try (PreparedStatement stmt = conn.prepareStatement(
                            "SELECT COUNT(*), " +
                            "SUM(CASE WHEN received_quantity >= quantity THEN 1 ELSE 0 END), " +
                            "SUM(CASE WHEN received_quantity > 0 THEN 1 ELSE 0 END) " +
                            "FROM purchase_order_items WHERE purchase_order_id = ?")) {
                        stmt.setInt(1, linkedPoId);

                        try (ResultSet rs = stmt.executeQuery()) {
                            rs.next();
                            totalLines = rs.getInt(1);
                            fulfilledLines = rs.getInt(2);
                            linesWithReceipts = rs.getInt(3);
                        }
                    }

                    if (totalLines > 0 && fulfilledLines == totalLines) {
                        try (PreparedStatement stmt = conn.prepareStatement(
                                "UPDATE purchase_orders SET status = 'RECEIVED' " +
                                "WHERE purchase_order_id = ?")) {
                            stmt.setInt(1, linkedPoId);
                            stmt.executeUpdate();
                        }
                    } else if (linesWithReceipts > 0) {
                        try (PreparedStatement stmt = conn.prepareStatement(
                                "UPDATE purchase_orders SET status = 'PARTIALLY_RECEIVED' " +
                                "WHERE purchase_order_id = ?")) {
                            stmt.setInt(1, linkedPoId);
                            stmt.executeUpdate();
                        }
                    }
                }

                // 8. Record one combined discrepancy for this inspection.
                if (damagedQty > 0 || missingQty > 0) {
                    try (PreparedStatement stmt = conn.prepareStatement(
                            "INSERT INTO receiving_discrepancies " +
                            "(shipment_id, shipment_item_id, inspection_id, " +
                            "purchase_order_id, purchase_order_item_id, warehouse_id, " +
                            "product_id, expected_quantity, received_quantity, " +
                            "damaged_quantity, missing_quantity, notes, reported_by) " +
                            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")) {

                        stmt.setInt(1, shipmentId);
                        stmt.setInt(2, shipmentItemId);
                        stmt.setInt(3, inspectionId);

                        if (linkedPoId != null) {
                            stmt.setInt(4, linkedPoId);
                            stmt.setInt(5, poItemId);
                        } else {
                            stmt.setNull(4, java.sql.Types.INTEGER);
                            stmt.setNull(5, java.sql.Types.INTEGER);
                        }

                        stmt.setInt(6, warehouseId);
                        stmt.setInt(7, productId);
                        stmt.setInt(8, expectedQty);
                        stmt.setInt(9, goodQty);
                        stmt.setInt(10, damagedQty);
                        stmt.setInt(11, missingQty);
                        stmt.setString(12,
                                notes == null || notes.isBlank()
                                        ? "Receiving discrepancy" : notes.trim());
                        stmt.setInt(13, staffUserId);
                        stmt.executeUpdate();
                    }
                }

                // 9. Mark shipment received only when every item is inspected.
                int uninspectedItems;

                try (PreparedStatement stmt = conn.prepareStatement(
                        "SELECT COUNT(*) FROM shipment_items si " +
                        "WHERE si.shipment_id = ? AND NOT EXISTS (" +
                        "SELECT 1 FROM shipment_item_inspections ii " +
                        "WHERE ii.shipment_item_id = si.shipment_item_id)")) {
                    stmt.setInt(1, shipmentId);

                    try (ResultSet rs = stmt.executeQuery()) {
                        rs.next();
                        uninspectedItems = rs.getInt(1);
                    }
                }

                String newShipmentStatus =
                        uninspectedItems == 0 ? "RECEIVED" : "PARTIALLY_RECEIVED";

                try (PreparedStatement stmt = conn.prepareStatement(
                        "UPDATE shipments SET status = ?, " +
                        "received_date = CASE WHEN ? = 'RECEIVED' " +
                        "THEN CURDATE() ELSE received_date END " +
                        "WHERE shipment_id = ?")) {
                    stmt.setString(1, newShipmentStatus);
                    stmt.setString(2, newShipmentStatus);
                    stmt.setInt(3, shipmentId);
                    stmt.executeUpdate();
                }

                conn.commit();
                return true;

            } catch (Exception e) {
                conn.rollback();
                e.printStackTrace();
                return false;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean updateExplicitTaskStatus(
            int taskId, int warehouseId, String newStatus) {

        try (Connection conn = DBConnection.getConnection()) {
            if (!SchemaSupport.hasTable(conn, "warehouse_tasks")) {
                return false;
            }

            String sql = "UPDATE warehouse_tasks SET status = ?"
                    + ("COMPLETED".equals(newStatus)
                    ? ", completed_at = CURRENT_TIMESTAMP" : "")
                    + " WHERE task_id = ? AND warehouse_id = ?";

            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, newStatus);
                stmt.setInt(2, taskId);
                stmt.setInt(3, warehouseId);
                return stmt.executeUpdate() > 0;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
}
