package com.inventory.dao;

import com.inventory.model.PurchaseOrder;
import com.inventory.model.PurchaseOrderItem;
import com.inventory.util.DBConnection;
import com.inventory.util.SchemaSupport;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class PurchaseOrderDAO {

    public List<PurchaseOrder> getAllPurchaseOrders() {
        return findPurchaseOrders(null, null);
    }

    public List<PurchaseOrder> getPurchaseOrdersByWarehouse(int warehouseId) {
        if (warehouseId <= 0) return new ArrayList<>();
        return findPurchaseOrders(warehouseId, null);
    }

    public List<PurchaseOrder> findPurchaseOrders(Integer warehouseId, String statusFilter) {
        List<PurchaseOrder> orders = new ArrayList<>();

        try (Connection connection = DBConnection.getConnection()) {
            boolean hasPoNum = SchemaSupport.hasColumn(connection, "purchase_orders", "po_number");
            boolean hasExpDate = SchemaSupport.hasColumn(connection, "purchase_orders", "expected_date");
            boolean hasApprovedBy = SchemaSupport.hasColumn(connection, "purchase_orders", "approved_by");
            boolean hasRejectedReason = SchemaSupport.hasColumn(connection, "purchase_orders", "rejected_reason");
            boolean hasNotes = SchemaSupport.hasColumn(connection, "purchase_orders", "notes");
            boolean hasReceivedQty = SchemaSupport.hasColumn(connection, "purchase_order_items", "received_quantity");

            StringBuilder sql = new StringBuilder();
            sql.append("SELECT po.purchase_order_id, po.supplier_id, s.supplier_name, ");
            sql.append("po.warehouse_id, w.warehouse_name, po.status, po.created_by, u.name AS creator_name, po.created_at");
            if (hasPoNum) sql.append(", po.po_number");
            if (hasExpDate) sql.append(", po.expected_date");
            if (hasApprovedBy) sql.append(", po.approved_by, au.name AS approver_name");
            if (hasRejectedReason) sql.append(", po.rejected_reason");
            if (hasNotes) sql.append(", po.notes");
            sql.append(", COALESCE(SUM(poi.quantity), 0) AS total_qty");
            sql.append(", COALESCE(SUM(poi.quantity * poi.unit_price), 0) AS total_amount");
            if (hasReceivedQty) {
                sql.append(", COALESCE(SUM(poi.received_quantity), 0) AS total_received_qty");
            }
            sql.append(" FROM purchase_orders po ");
            sql.append("LEFT JOIN suppliers s ON po.supplier_id = s.supplier_id ");
            sql.append("LEFT JOIN warehouses w ON po.warehouse_id = w.warehouse_id ");
            sql.append("LEFT JOIN users u ON po.created_by = u.user_id ");
            if (hasApprovedBy) {
                sql.append("LEFT JOIN users au ON po.approved_by = au.user_id ");
            }
            sql.append("LEFT JOIN purchase_order_items poi ON po.purchase_order_id = poi.purchase_order_id ");
            sql.append("WHERE 1=1 ");

            List<Object> params = new ArrayList<>();
            if (warehouseId != null && warehouseId > 0) {
                sql.append("AND po.warehouse_id = ? ");
                params.add(warehouseId);
            }
            if (statusFilter != null && !statusFilter.trim().isEmpty() && !"ALL".equalsIgnoreCase(statusFilter)) {
                if ("PENDING".equalsIgnoreCase(statusFilter)) {
                    sql.append("AND po.status NOT IN ('RECEIVED', 'CANCELLED', 'REJECTED') ");
                } else {
                    sql.append("AND po.status = ? ");
                    params.add(statusFilter.trim().toUpperCase());
                }
            }

            sql.append("GROUP BY po.purchase_order_id, po.supplier_id, s.supplier_name, po.warehouse_id, w.warehouse_name, po.status, po.created_by, u.name, po.created_at");
            if (hasPoNum) sql.append(", po.po_number");
            if (hasExpDate) sql.append(", po.expected_date");
            if (hasApprovedBy) sql.append(", po.approved_by, au.name");
            if (hasRejectedReason) sql.append(", po.rejected_reason");
            if (hasNotes) sql.append(", po.notes");
            sql.append(" ORDER BY po.purchase_order_id DESC");

            try (PreparedStatement stmt = connection.prepareStatement(sql.toString())) {
                for (int i = 0; i < params.size(); i++) {
                    stmt.setObject(i + 1, params.get(i));
                }
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        PurchaseOrder order = new PurchaseOrder();
                        order.setPurchaseOrderId(rs.getInt("purchase_order_id"));
                        order.setSupplierId(rs.getInt("supplier_id"));
                        order.setSupplierName(rs.getString("supplier_name"));
                        order.setWarehouseId(rs.getInt("warehouse_id"));
                        order.setWarehouseName(rs.getString("warehouse_name"));
                        order.setStatus(rs.getString("status"));
                        order.setCreatedBy(rs.getInt("created_by"));
                        order.setCreatorName(rs.getString("creator_name"));
                        order.setTotalQuantity(rs.getInt("total_qty"));
                        order.setTotalAmount(rs.getBigDecimal("total_amount"));
                        if (rs.getTimestamp("created_at") != null) {
                            order.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                        }
                        if (hasPoNum) {
                            String poNum = rs.getString("po_number");
                            order.setPoNumber(poNum != null && !poNum.isBlank() ? poNum : ("PO-" + order.getPurchaseOrderId()));
                        } else {
                            order.setPoNumber("PO-" + order.getPurchaseOrderId());
                        }
                        if (hasExpDate && rs.getDate("expected_date") != null) {
                            order.setExpectedDate(rs.getDate("expected_date").toLocalDate());
                        }
                        if (hasApprovedBy) {
                            order.setApprovedBy(rs.getObject("approved_by", Integer.class));
                            order.setApproverName(rs.getString("approver_name"));
                        }
                        if (hasRejectedReason) {
                            order.setRejectedReason(rs.getString("rejected_reason"));
                        }
                        if (hasNotes) {
                            order.setNotes(rs.getString("notes"));
                        }
                        if (hasReceivedQty) {
                            order.setTotalReceivedQuantity(rs.getInt("total_received_qty"));
                        } else if ("RECEIVED".equals(order.getStatus())) {
                            order.setTotalReceivedQuantity(order.getTotalQuantity());
                        }
                        order.setItems(getItemsForOrder(connection, order.getPurchaseOrderId(), hasReceivedQty));
                        orders.add(order);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return orders;
    }

    private List<PurchaseOrderItem> getItemsForOrder(Connection connection, int purchaseOrderId, boolean hasReceivedQty) throws SQLException {
        List<PurchaseOrderItem> items = new ArrayList<>();
        String sql = "SELECT poi.purchase_order_item_id, poi.purchase_order_id, poi.product_id, p.product_name, p.sku, " +
                     "poi.quantity, poi.unit_price" + (hasReceivedQty ? ", poi.received_quantity" : "") + " " +
                     "FROM purchase_order_items poi " +
                     "LEFT JOIN products p ON poi.product_id = p.product_id " +
                     "WHERE poi.purchase_order_id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, purchaseOrderId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    PurchaseOrderItem item = new PurchaseOrderItem();
                    item.setPurchaseOrderItemId(rs.getInt("purchase_order_item_id"));
                    item.setPurchaseOrderId(rs.getInt("purchase_order_id"));
                    item.setProductId(rs.getInt("product_id"));
                    item.setProductName(rs.getString("product_name"));
                    item.setSku(rs.getString("sku"));
                    item.setQuantity(rs.getInt("quantity"));
                    item.setUnitPrice(rs.getBigDecimal("unit_price"));
                    if (hasReceivedQty) {
                        item.setReceivedQuantity(rs.getInt("received_quantity"));
                    }
                    items.add(item);
                }
            }
        }
        return items;
    }

    public PurchaseOrder getPurchaseOrderById(int purchaseOrderId) {
        if (purchaseOrderId <= 0) return null;
        for (PurchaseOrder po : findPurchaseOrders(null, null)) {
            if (po.getPurchaseOrderId() == purchaseOrderId) return po;
        }
        return null;
    }

    public Integer getPurchaseOrderWarehouseId(int purchaseOrderId) {
        String sql = "SELECT warehouse_id FROM purchase_orders WHERE purchase_order_id = ?";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, purchaseOrderId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) return resultSet.getInt("warehouse_id");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    public boolean createPurchaseOrder(int supplierId, int warehouseId, int productId, int quantity, double unitPrice, int createdBy) {
        return createPurchaseOrder(supplierId, warehouseId, productId, quantity, unitPrice, createdBy, "DRAFT", null, null);
    }

    public boolean createPurchaseOrder(int supplierId, int warehouseId, int productId, int quantity, double unitPrice,
                                       int createdBy, String initialStatus, LocalDate expectedDate, String notes) {
        if (supplierId <= 0 || warehouseId <= 0 || productId <= 0 || quantity <= 0 || unitPrice < 0 || createdBy <= 0) {
            return false;
        }

        String status = ("SUBMITTED".equalsIgnoreCase(initialStatus) || "PENDING_APPROVAL".equalsIgnoreCase(initialStatus))
                ? "PENDING_APPROVAL" : "DRAFT";

        try (Connection connection = DBConnection.getConnection()) {
            connection.setAutoCommit(false);

            boolean hasPoNum = SchemaSupport.hasColumn(connection, "purchase_orders", "po_number");
            boolean hasExpDate = SchemaSupport.hasColumn(connection, "purchase_orders", "expected_date");
            boolean hasNotes = SchemaSupport.hasColumn(connection, "purchase_orders", "notes");
            // Ensure status works if enum wasn't upgraded yet (fallback DRAFT -> CREATED)
            String effectiveStatus = status;

            StringBuilder cols = new StringBuilder("supplier_id, warehouse_id, status, created_by");
            StringBuilder vals = new StringBuilder("?, ?, ?, ?");
            if (hasExpDate && expectedDate != null) {
                cols.append(", expected_date");
                vals.append(", ?");
            }
            if (hasNotes && notes != null && !notes.trim().isEmpty()) {
                cols.append(", notes");
                vals.append(", ?");
            }

            String insertOrder = "INSERT INTO purchase_orders (" + cols + ") VALUES (" + vals + ")";
            String insertItem = "INSERT INTO purchase_order_items (purchase_order_id, product_id, quantity, unit_price) VALUES (?, ?, ?, ?)";

            try {
                int purchaseOrderId;
                try (PreparedStatement orderStatement = connection.prepareStatement(insertOrder, Statement.RETURN_GENERATED_KEYS)) {
                    int idx = 1;
                    orderStatement.setInt(idx++, supplierId);
                    orderStatement.setInt(idx++, warehouseId);
                    orderStatement.setString(idx++, effectiveStatus);
                    orderStatement.setInt(idx++, createdBy);
                    if (hasExpDate && expectedDate != null) {
                        orderStatement.setDate(idx++, Date.valueOf(expectedDate));
                    }
                    if (hasNotes && notes != null && !notes.trim().isEmpty()) {
                        orderStatement.setString(idx, notes.trim());
                    }

                    int orderRows = orderStatement.executeUpdate();
                    if (orderRows != 1) {
                        connection.rollback();
                        return false;
                    }
                    try (ResultSet keys = orderStatement.getGeneratedKeys()) {
                        if (!keys.next()) {
                            connection.rollback();
                            return false;
                        }
                        purchaseOrderId = keys.getInt(1);
                    }
                }

                if (hasPoNum) {
                    try (PreparedStatement poNumStmt = connection.prepareStatement(
                            "UPDATE purchase_orders SET po_number = ? WHERE purchase_order_id = ?")) {
                        poNumStmt.setString(1, String.format("PO-%05d", purchaseOrderId));
                        poNumStmt.setInt(2, purchaseOrderId);
                        poNumStmt.executeUpdate();
                    }
                }

                try (PreparedStatement itemStatement = connection.prepareStatement(insertItem)) {
                    itemStatement.setInt(1, purchaseOrderId);
                    itemStatement.setInt(2, productId);
                    itemStatement.setInt(3, quantity);
                    itemStatement.setBigDecimal(4, BigDecimal.valueOf(unitPrice));
                    if (itemStatement.executeUpdate() != 1) {
                        connection.rollback();
                        return false;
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

    public boolean updateDraftPurchaseOrder(int purchaseOrderId, int supplierId, int productId, int quantity, double unitPrice, LocalDate expectedDate, String notes) {
        if (purchaseOrderId <= 0 || supplierId <= 0 || productId <= 0 || quantity <= 0 || unitPrice < 0) {
            return false;
        }
        try (Connection connection = DBConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                String currentStatus = lockAndGetStatus(connection, purchaseOrderId);
                if (!"DRAFT".equals(currentStatus) && !"CREATED".equals(currentStatus)) {
                    connection.rollback();
                    return false;
                }

                boolean hasExpDate = SchemaSupport.hasColumn(connection, "purchase_orders", "expected_date");
                boolean hasNotes = SchemaSupport.hasColumn(connection, "purchase_orders", "notes");

                StringBuilder updateSql = new StringBuilder("UPDATE purchase_orders SET supplier_id = ?");
                if (hasExpDate) updateSql.append(", expected_date = ?");
                if (hasNotes) updateSql.append(", notes = ?");
                updateSql.append(" WHERE purchase_order_id = ?");

                try (PreparedStatement stmt = connection.prepareStatement(updateSql.toString())) {
                    int idx = 1;
                    stmt.setInt(idx++, supplierId);
                    if (hasExpDate) {
                        if (expectedDate != null) stmt.setDate(idx++, Date.valueOf(expectedDate));
                        else stmt.setNull(idx++, Types.DATE);
                    }
                    if (hasNotes) {
                        stmt.setString(idx++, notes != null ? notes.trim() : null);
                    }
                    stmt.setInt(idx, purchaseOrderId);
                    stmt.executeUpdate();
                }

                try (PreparedStatement itemStmt = connection.prepareStatement(
                        "UPDATE purchase_order_items SET product_id = ?, quantity = ?, unit_price = ? WHERE purchase_order_id = ?")) {
                    itemStmt.setInt(1, productId);
                    itemStmt.setInt(2, quantity);
                    itemStmt.setBigDecimal(3, BigDecimal.valueOf(unitPrice));
                    itemStmt.setInt(4, purchaseOrderId);
                    itemStmt.executeUpdate();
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

    public boolean submitPurchaseOrder(int purchaseOrderId) {
        try (Connection connection = DBConnection.getConnection()) {
            String targetStatus = isStatusAllowedInSchema(connection, "PENDING_APPROVAL") ? "PENDING_APPROVAL" : "CREATED";
            String sql = "UPDATE purchase_orders SET status = ? WHERE purchase_order_id = ? AND status IN ('DRAFT', 'CREATED')";
            try (PreparedStatement stmt = connection.prepareStatement(sql)) {
                stmt.setString(1, targetStatus);
                stmt.setInt(2, purchaseOrderId);
                return stmt.executeUpdate() > 0;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean approvePurchaseOrder(int purchaseOrderId, int approverId) {
        if (purchaseOrderId <= 0 || approverId <= 0) return false;
        try (Connection connection = DBConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                String lockSql = "SELECT status, created_by FROM purchase_orders WHERE purchase_order_id = ? FOR UPDATE";
                String status;
                int createdBy;
                try (PreparedStatement stmt = connection.prepareStatement(lockSql)) {
                    stmt.setInt(1, purchaseOrderId);
                    try (ResultSet rs = stmt.executeQuery()) {
                        if (!rs.next()) { connection.rollback(); return false; }
                        status = rs.getString("status");
                        createdBy = rs.getInt("created_by");
                    }
                }

                // Segregation of duties: creator cannot approve their own PO
                if (createdBy == approverId) {
                    connection.rollback();
                    return false;
                }

                if (!"DRAFT".equals(status) && !"CREATED".equals(status)
                        && !"SUBMITTED".equals(status) && !"PENDING_APPROVAL".equals(status)) {
                    connection.rollback();
                    return false;
                }

                boolean hasApprovedBy = SchemaSupport.hasColumn(connection, "purchase_orders", "approved_by");
                boolean hasApprovedAt = SchemaSupport.hasColumn(connection, "purchase_orders", "approved_at");
                String sql = "UPDATE purchase_orders SET status = 'APPROVED'"
                        + (hasApprovedBy ? ", approved_by = ?" : "")
                        + (hasApprovedAt ? ", approved_at = CURRENT_TIMESTAMP" : "")
                        + " WHERE purchase_order_id = ?";

                try (PreparedStatement stmt = connection.prepareStatement(sql)) {
                    int idx = 1;
                    if (hasApprovedBy) stmt.setInt(idx++, approverId);
                    stmt.setInt(idx, purchaseOrderId);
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

    public boolean rejectPurchaseOrder(int purchaseOrderId, String reason) {
        try (Connection connection = DBConnection.getConnection()) {
            if (!isStatusAllowedInSchema(connection, "REJECTED")) {
                return cancelPurchaseOrder(purchaseOrderId);
            }
            boolean hasReason = SchemaSupport.hasColumn(connection, "purchase_orders", "rejected_reason");
            String sql = "UPDATE purchase_orders SET status = 'REJECTED'"
                    + (hasReason ? ", rejected_reason = ?" : "")
                    + " WHERE purchase_order_id = ? AND status IN ('DRAFT', 'CREATED', 'SUBMITTED', 'PENDING_APPROVAL')";
            try (PreparedStatement stmt = connection.prepareStatement(sql)) {
                int idx = 1;
                if (hasReason) stmt.setString(idx++, reason != null ? reason.trim() : "Rejected by manager");
                stmt.setInt(idx, purchaseOrderId);
                return stmt.executeUpdate() > 0;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean cancelPurchaseOrder(int purchaseOrderId) {
        String sql = "UPDATE purchase_orders SET status = 'CANCELLED' " +
                     "WHERE purchase_order_id = ? AND status IN ('DRAFT', 'CREATED', 'SUBMITTED', 'PENDING_APPROVAL', 'APPROVED', 'ORDERED')";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, purchaseOrderId);
            return stmt.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }


    private String lockAndGetStatus(Connection connection, int purchaseOrderId) throws SQLException {
        try (PreparedStatement stmt = connection.prepareStatement(
                "SELECT status FROM purchase_orders WHERE purchase_order_id = ? FOR UPDATE")) {
            stmt.setInt(1, purchaseOrderId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? rs.getString("status") : null;
            }
        }
    }

    private boolean isStatusAllowedInSchema(Connection conn, String statusValue) {
        try (PreparedStatement stmt = conn.prepareStatement(
                "SELECT COLUMN_TYPE FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'purchase_orders' AND column_name = 'status'");
             ResultSet rs = stmt.executeQuery()) {
            if (rs.next()) {
                String colType = rs.getString(1);
                return colType != null && (colType.contains("'" + statusValue + "'") || colType.toLowerCase().contains("varchar"));
            }
        } catch (Exception ignored) {
        }
        return false;
    }
}

