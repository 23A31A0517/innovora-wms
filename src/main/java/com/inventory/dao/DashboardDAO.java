package com.inventory.dao;

import com.inventory.model.RecentActivity;
import com.inventory.model.WarehouseTask;
import com.inventory.util.DBConnection;
import com.inventory.util.SchemaSupport;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DashboardDAO {

    private long queryLong(String sql, int... parameters) {
        try (
            Connection connection = DBConnection.getConnection();
            PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            for (int i = 0; i < parameters.length; i++) {
                statement.setInt(i + 1, parameters[i]);
            }

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getLong(1);
                }
                return 0L;
            }
        } catch (Exception e) {
            throw new IllegalStateException("Dashboard database query failed.", e);
        }
    }

    private int queryInt(String sql, int... parameters) {
        return Math.toIntExact(queryLong(sql, parameters));
    }

    public int getTotalActiveWarehouses() {
        return queryInt("SELECT COUNT(*) FROM warehouses WHERE status = TRUE");
    }

    public int getTotalActiveUsers() {
        return queryInt("SELECT COUNT(*) FROM users WHERE status = TRUE");
    }

    public int getTotalProducts() {
        return queryInt("SELECT COUNT(*) FROM products WHERE status = TRUE");
    }

    public int getActiveSuppliersCount() {
        try (Connection connection = DBConnection.getConnection()) {
            String sql = SchemaSupport.hasColumn(connection, "suppliers", "status")
                    ? "SELECT COUNT(*) FROM suppliers WHERE status = TRUE"
                    : "SELECT COUNT(*) FROM suppliers";
            try (PreparedStatement stmt = connection.prepareStatement(sql);
                 ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (Exception e) {
            return 0;
        }
    }

    public Map<String, Long> getInventorySummary(Integer warehouseId) {
        String sql =
            "SELECT " +
            "COALESCE(SUM(quantity), 0) AS on_hand, " +
            "COALESCE(SUM(reserved_quantity), 0) AS reserved, " +
            "GREATEST(COALESCE(SUM(quantity), 0) - COALESCE(SUM(reserved_quantity), 0), 0) AS available " +
            "FROM inventory ";

        if (warehouseId != null) {
            sql += "WHERE warehouse_id = ?";
        }

        try (
            Connection connection = DBConnection.getConnection();
            PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            if (warehouseId != null) {
                statement.setInt(1, warehouseId);
            }

            try (ResultSet resultSet = statement.executeQuery()) {
                Map<String, Long> summary = new HashMap<>();
                if (resultSet.next()) {
                    summary.put("onHand", resultSet.getLong("on_hand"));
                    summary.put("reserved", resultSet.getLong("reserved"));
                    summary.put("available", resultSet.getLong("available"));
                } else {
                    summary.put("onHand", 0L);
                    summary.put("reserved", 0L);
                    summary.put("available", 0L);
                }
                return summary;
            }
        } catch (Exception e) {
            throw new IllegalStateException("Unable to load inventory summary.", e);
        }
    }

    public int getTotalOnHandInventory(Integer warehouseId) {
        return Math.toIntExact(getInventorySummary(warehouseId).get("onHand"));
    }

    public int getTotalReservedInventory(Integer warehouseId) {
        return Math.toIntExact(getInventorySummary(warehouseId).get("reserved"));
    }

    public int getTotalAvailableInventory(Integer warehouseId) {
        return Math.toIntExact(getInventorySummary(warehouseId).get("available"));
    }

    public int getTotalInventoryUnits(Integer warehouseId) {
        return getTotalOnHandInventory(warehouseId);
    }

    public int getWarehouseInventory(int warehouseId) {
        return getTotalOnHandInventory(warehouseId);
    }

    public int getLowStockItems(Integer warehouseId) {
        String sql =
            "SELECT COUNT(*) " +
            "FROM inventory i " +
            "JOIN products p ON i.product_id = p.product_id " +
            "WHERE (i.quantity - i.reserved_quantity) <= p.minimum_stock " +
            "AND p.status = TRUE ";

        if (warehouseId != null) {
            sql += "AND i.warehouse_id = ?";
        }

        return queryInt(sql, warehouseId == null ? new int[]{} : new int[]{warehouseId});
    }

    public int getPendingTransfers(Integer warehouseId) {
        String sql =
            "SELECT COUNT(*) FROM transfers " +
            "WHERE status IN ('CREATED', 'APPROVED', 'DISPATCHED', 'IN_TRANSIT') ";

        if (warehouseId != null) {
            sql += "AND (source_warehouse_id = ? OR destination_warehouse_id = ?)";
            return queryInt(sql, warehouseId, warehouseId);
        }
        return queryInt(sql);
    }

    public int getPendingCounts(Integer warehouseId) {
        String sql = "SELECT COUNT(*) FROM stock_counts WHERE status = 'IN_PROGRESS' ";
        if (warehouseId != null) {
            sql += "AND warehouse_id = ?";
            return queryInt(sql, warehouseId);
        }
        return queryInt(sql);
    }

    public int getPendingOrders(Integer warehouseId) {
        String sql =
            "SELECT COUNT(*) FROM purchase_orders " +
            "WHERE status IN ('DRAFT', 'CREATED', 'SUBMITTED', 'PENDING_APPROVAL', 'APPROVED', 'ORDERED', 'PARTIALLY_RECEIVED') ";

        if (warehouseId != null) {
            sql += "AND warehouse_id = ?";
            return queryInt(sql, warehouseId);
        }
        return queryInt(sql);
    }

    public Map<String, Integer> getPendingPurchaseOrderBreakdown(Integer warehouseId) {
        Map<String, Integer> breakdown = new LinkedHashMap<>();
        breakdown.put("total", 0);
        breakdown.put("draft", 0);
        breakdown.put("awaitingApproval", 0);
        breakdown.put("approvedUnfulfilled", 0);

        String sql = "SELECT status, COUNT(*) AS cnt FROM purchase_orders " +
                     "WHERE status NOT IN ('RECEIVED', 'CANCELLED', 'REJECTED') ";
        if (warehouseId != null) {
            sql += "AND warehouse_id = ? ";
        }
        sql += "GROUP BY status";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            if (warehouseId != null) {
                stmt.setInt(1, warehouseId);
            }
            try (ResultSet rs = stmt.executeQuery()) {
                int total = 0;
                int draft = 0;
                int awaiting = 0;
                int approved = 0;
                while (rs.next()) {
                    String status = rs.getString("status");
                    int cnt = rs.getInt("cnt");
                    total += cnt;
                    if ("DRAFT".equals(status)) {
                        draft += cnt;
                    } else if ("CREATED".equals(status) || "SUBMITTED".equals(status) || "PENDING_APPROVAL".equals(status)) {
                        awaiting += cnt;
                    } else if ("APPROVED".equals(status) || "ORDERED".equals(status) || "PARTIALLY_RECEIVED".equals(status)) {
                        approved += cnt;
                    }
                }
                breakdown.put("total", total);
                breakdown.put("draft", draft);
                breakdown.put("awaitingApproval", awaiting);
                breakdown.put("approvedUnfulfilled", approved);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return breakdown;
    }

    public Map<String, Integer> getInboundShipmentBreakdown(Integer warehouseId) {
        Map<String, Integer> breakdown = new LinkedHashMap<>();
        breakdown.put("activeTotal", 0);
        breakdown.put("expected", 0);
        breakdown.put("inTransit", 0);
        breakdown.put("receiving", 0);
        breakdown.put("received", 0);

        String sql = "SELECT status, COUNT(*) AS cnt FROM shipments WHERE shipment_type = 'INBOUND' ";
        if (warehouseId != null) {
            sql += "AND warehouse_id = ? ";
        }
        sql += "GROUP BY status";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            if (warehouseId != null) {
                stmt.setInt(1, warehouseId);
            }
            try (ResultSet rs = stmt.executeQuery()) {
                int expected = 0;
                int inTransit = 0;
                int receiving = 0;
                int received = 0;
                while (rs.next()) {
                    String s = rs.getString("status");
                    int cnt = rs.getInt("cnt");
                    if ("CREATED".equals(s) || "EXPECTED".equals(s)) {
                        expected += cnt;
                    } else if ("IN_TRANSIT".equals(s)) {
                        inTransit += cnt;
                    } else if ("ARRIVED".equals(s) || "RECEIVING".equals(s) || "PARTIALLY_RECEIVED".equals(s)) {
                        receiving += cnt;
                    } else if ("RECEIVED".equals(s) || "DELIVERED".equals(s) || "PUTAWAY".equals(s)) {
                        received += cnt;
                    }
                }
                breakdown.put("expected", expected);
                breakdown.put("inTransit", inTransit);
                breakdown.put("receiving", receiving);
                breakdown.put("received", received);
                breakdown.put("activeTotal", expected + inTransit + receiving);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return breakdown;
    }

    public int getDelayedShipmentsCount(Integer warehouseId) {
        try (Connection conn = DBConnection.getConnection()) {
            boolean hasExpected = SchemaSupport.hasColumn(conn, "shipments", "expected_date");
            String dateExpr = hasExpected ? "COALESCE(expected_date, delivered_date)" : "delivered_date";
            String sql = "SELECT COUNT(*) FROM shipments " +
                         "WHERE status NOT IN ('RECEIVED', 'DELIVERED', 'PUTAWAY', 'DISPATCHED', 'CANCELLED') " +
                         "AND ((" + dateExpr + " IS NOT NULL AND " + dateExpr + " < CURDATE()) " +
                         "OR (" + dateExpr + " IS NULL AND shipped_date IS NOT NULL AND DATEDIFF(CURDATE(), shipped_date) > 7)) ";
            if (warehouseId != null) {
                sql += "AND warehouse_id = ?";
            }
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                if (warehouseId != null) {
                    stmt.setInt(1, warehouseId);
                }
                try (ResultSet rs = stmt.executeQuery()) {
                    return rs.next() ? rs.getInt(1) : 0;
                }
            }
        } catch (Exception e) {
            return 0;
        }
    }

    public List<Map<String, Object>> getOperationalAlerts(Integer warehouseId) {
        List<Map<String, Object>> alerts = new ArrayList<>();

        try (Connection conn = DBConnection.getConnection()) {
            // 1. Critical out-of-stock or low-stock SKUs
            String lowSql = "SELECT p.sku, p.product_name, w.warehouse_id, w.warehouse_name, " +
                            "(i.quantity - i.reserved_quantity) AS avail, p.minimum_stock " +
                            "FROM inventory i " +
                            "JOIN products p ON i.product_id = p.product_id " +
                            "JOIN warehouses w ON i.warehouse_id = w.warehouse_id " +
                            "WHERE p.status = TRUE AND (i.quantity - i.reserved_quantity) <= p.minimum_stock ";
            if (warehouseId != null) lowSql += "AND i.warehouse_id = ? ";
            lowSql += "ORDER BY avail ASC LIMIT 8";

            try (PreparedStatement stmt = conn.prepareStatement(lowSql)) {
                if (warehouseId != null) stmt.setInt(1, warehouseId);
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        int avail = rs.getInt("avail");
                        Map<String, Object> alert = new HashMap<>();
                        alert.put("category", avail <= 0 ? "Out of Stock" : "Low Stock");
                        alert.put("severity", avail <= 0 ? "CRITICAL" : "WARNING");
                        alert.put("title", rs.getString("product_name") + " (" + rs.getString("sku") + ")");
                        alert.put("detail", rs.getString("warehouse_name") + " — Available: " + avail + " / Min: " + rs.getInt("minimum_stock"));
                        alert.put("link", "/inventory?stockStatus=" + (avail <= 0 ? "OUT" : "LOW"));
                        alerts.add(alert);
                    }
                }
            }

            // 2. Overdue / Delayed Shipments
            boolean hasExpected = SchemaSupport.hasColumn(conn, "shipments", "expected_date");
            String dateExpr = hasExpected ? "COALESCE(s.expected_date, s.delivered_date)" : "s.delivered_date";
            String shipSql = "SELECT s.shipment_id, s.tracking_number, s.shipment_type, s.status, w.warehouse_name, " +
                             dateExpr + " AS due_dt " +
                             "FROM shipments s JOIN warehouses w ON s.warehouse_id = w.warehouse_id " +
                             "WHERE s.status NOT IN ('RECEIVED', 'DELIVERED', 'PUTAWAY', 'DISPATCHED', 'CANCELLED') " +
                             "AND ((" + dateExpr + " IS NOT NULL AND " + dateExpr + " < CURDATE()) " +
                             "OR (" + dateExpr + " IS NULL AND s.shipped_date IS NOT NULL AND DATEDIFF(CURDATE(), s.shipped_date) > 7)) ";
            if (warehouseId != null) shipSql += "AND s.warehouse_id = ? ";
            shipSql += "ORDER BY s.shipment_id DESC LIMIT 5";

            try (PreparedStatement stmt = conn.prepareStatement(shipSql)) {
                if (warehouseId != null) stmt.setInt(1, warehouseId);
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        Map<String, Object> alert = new HashMap<>();
                        alert.put("category", "Delayed Shipment");
                        alert.put("severity", "CRITICAL");
                        String trk = rs.getString("tracking_number");
                        alert.put("title", "Shipment #" + rs.getInt("shipment_id") + (trk != null && !trk.isEmpty() ? " (" + trk + ")" : ""));
                        alert.put("detail", rs.getString("warehouse_name") + " — " + rs.getString("shipment_type") + " [" + rs.getString("status") + "]");
                        alert.put("link", "/shipments?delayed=true");
                        alerts.add(alert);
                    }
                }
            }

            // 3. Open receiving discrepancies (if table exists)
            if (SchemaSupport.hasTable(conn, "receiving_discrepancies")) {
                String discSql = "SELECT d.discrepancy_id, p.product_name, w.warehouse_name, d.damaged_quantity, d.missing_quantity " +
                                 "FROM receiving_discrepancies d " +
                                 "JOIN products p ON d.product_id = p.product_id " +
                                 "JOIN warehouses w ON d.warehouse_id = w.warehouse_id " +
                                 "WHERE d.status = 'OPEN' ";
                if (warehouseId != null) discSql += "AND d.warehouse_id = ? ";
                discSql += "ORDER BY d.discrepancy_id DESC LIMIT 5";

                try (PreparedStatement stmt = conn.prepareStatement(discSql)) {
                    if (warehouseId != null) stmt.setInt(1, warehouseId);
                    try (ResultSet rs = stmt.executeQuery()) {
                        while (rs.next()) {
                            Map<String, Object> alert = new HashMap<>();
                            alert.put("category", "Receiving Discrepancy");
                            alert.put("severity", "WARNING");
                            alert.put("title", rs.getString("product_name"));
                            alert.put("detail", rs.getString("warehouse_name") + " — Damaged: " + rs.getInt("damaged_quantity") + ", Missing: " + rs.getInt("missing_quantity"));
                            alert.put("link", "/orders");
                            alerts.add(alert);
                        }
                    }
                }
            }

            // 4. Stock Count Discrepancies (completed counts with non-zero variance)
            String scSql = "SELECT sc.count_id, w.warehouse_name, COUNT(sci.item_id) AS variances " +
                           "FROM stock_counts sc " +
                           "JOIN warehouses w ON sc.warehouse_id = w.warehouse_id " +
                           "JOIN stock_count_items sci ON sc.count_id = sci.count_id AND sci.discrepancy <> 0 " +
                           "WHERE sc.created_at >= DATE_SUB(NOW(), INTERVAL 7 DAY) ";
            if (warehouseId != null) scSql += "AND sc.warehouse_id = ? ";
            scSql += "GROUP BY sc.count_id, w.warehouse_name ORDER BY sc.count_id DESC LIMIT 3";

            try (PreparedStatement stmt = conn.prepareStatement(scSql)) {
                if (warehouseId != null) stmt.setInt(1, warehouseId);
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        Map<String, Object> alert = new HashMap<>();
                        alert.put("category", "Inventory Variance");
                        alert.put("severity", "INFO");
                        alert.put("title", "Stock Count #" + rs.getInt("count_id"));
                        alert.put("detail", rs.getString("warehouse_name") + " — " + rs.getInt("variances") + " SKU discrepancy item(s)");
                        alert.put("link", "/stock-counts?countId=" + rs.getInt("count_id"));
                        alerts.add(alert);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return alerts;
    }

    public List<Map<String, Object>> getActionablePurchaseOrders(Integer warehouseId) {
        List<Map<String, Object>> list = new ArrayList<>();
        String sql = "SELECT po.purchase_order_id, s.supplier_name, w.warehouse_name, po.status, po.created_at " +
                     "FROM purchase_orders po " +
                     "JOIN suppliers s ON po.supplier_id = s.supplier_id " +
                     "JOIN warehouses w ON po.warehouse_id = w.warehouse_id " +
                     "WHERE po.status NOT IN ('RECEIVED', 'CANCELLED', 'REJECTED') ";
        if (warehouseId != null) {
            sql += "AND po.warehouse_id = ? ";
        }
        sql += "ORDER BY po.purchase_order_id DESC LIMIT 6";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            if (warehouseId != null) stmt.setInt(1, warehouseId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> row = new HashMap<>();
                    row.put("purchaseOrderId", rs.getInt("purchase_order_id"));
                    row.put("supplierName", rs.getString("supplier_name"));
                    row.put("warehouseName", rs.getString("warehouse_name"));
                    row.put("status", rs.getString("status"));
                    row.put("createdAt", rs.getTimestamp("created_at"));
                    list.add(row);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    public List<Map<String, Object>> getUpcomingInboundSchedule(Integer warehouseId) {
        List<Map<String, Object>> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection()) {
            boolean hasExpected = SchemaSupport.hasColumn(conn, "shipments", "expected_date");
            String dateCol = hasExpected ? "COALESCE(s.expected_date, s.delivered_date)" : "s.delivered_date";
            String sql = "SELECT s.shipment_id, s.tracking_number, s.purchase_order_id, s.status, w.warehouse_name, " +
                         dateCol + " AS eta_date, s.shipped_date " +
                         "FROM shipments s JOIN warehouses w ON s.warehouse_id = w.warehouse_id " +
                         "WHERE s.shipment_type = 'INBOUND' " +
                         "AND s.status NOT IN ('RECEIVED', 'DELIVERED', 'PUTAWAY', 'CANCELLED') ";
            if (warehouseId != null) sql += "AND s.warehouse_id = ? ";
            sql += "ORDER BY eta_date ASC, s.shipment_id DESC LIMIT 6";

            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                if (warehouseId != null) stmt.setInt(1, warehouseId);
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        Map<String, Object> row = new HashMap<>();
                        row.put("shipmentId", rs.getInt("shipment_id"));
                        row.put("trackingNumber", rs.getString("tracking_number"));
                        row.put("purchaseOrderId", rs.getObject("purchase_order_id", Integer.class));
                        row.put("status", rs.getString("status"));
                        row.put("warehouseName", rs.getString("warehouse_name"));
                        Date eta = rs.getDate("eta_date");
                        row.put("etaDate", eta);
                        boolean delayed = eta != null && eta.toLocalDate().isBefore(java.time.LocalDate.now());
                        row.put("delayed", delayed);
                        list.add(row);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    public Map<String, Integer> getStaffWorkSummary(int warehouseId, int userId) {
        Map<String, Integer> stats = new HashMap<>();
        int assignedTasks = 0;
        int completedToday = 0;
        int receivingTasks = 0;
        int pendingTasks = 0;

        try (Connection conn = DBConnection.getConnection()) {
            // 1. Receiving tasks = inbound shipments expecting receipt/arrival
            String recvSql = "SELECT COUNT(*) FROM shipments WHERE warehouse_id = ? AND shipment_type = 'INBOUND' " +
                             "AND status IN ('CREATED', 'EXPECTED', 'IN_TRANSIT', 'ARRIVED', 'RECEIVING', 'PARTIALLY_RECEIVED')";
            try (PreparedStatement stmt = conn.prepareStatement(recvSql)) {
                stmt.setInt(1, warehouseId);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) receivingTasks = rs.getInt(1);
                }
            }

            // 2. Picking/Dispatch tasks = reserved orders + pending transfers
            int pickDispatchTasks = 0;
            try (PreparedStatement stmt = conn.prepareStatement(
                    "SELECT COUNT(*) FROM order_reservations WHERE warehouse_id = ? AND status = 'RESERVED'")) {
                stmt.setInt(1, warehouseId);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) pickDispatchTasks += rs.getInt(1);
                }
            }
            try (PreparedStatement stmt = conn.prepareStatement(
                    "SELECT COUNT(*) FROM transfers WHERE (source_warehouse_id = ? OR destination_warehouse_id = ?) " +
                    "AND status IN ('CREATED', 'APPROVED', 'IN_TRANSIT', 'DISPATCHED')")) {
                stmt.setInt(1, warehouseId);
                stmt.setInt(2, warehouseId);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) pickDispatchTasks += rs.getInt(1);
                }
            }

            // 3. Open stock counts
            int openCounts = getPendingCounts(warehouseId);

            // 4. Explicit warehouse_tasks table if migrated
            int explicitOpen = 0;
            int explicitAssigned = 0;
            int explicitCompletedToday = 0;
            if (SchemaSupport.hasTable(conn, "warehouse_tasks")) {
                try (PreparedStatement stmt = conn.prepareStatement(
                        "SELECT " +
                        "SUM(CASE WHEN status IN ('PENDING','IN_PROGRESS') THEN 1 ELSE 0 END) AS open_cnt, " +
                        "SUM(CASE WHEN status IN ('PENDING','IN_PROGRESS') AND assigned_to = ? THEN 1 ELSE 0 END) AS my_cnt, " +
                        "SUM(CASE WHEN status = 'COMPLETED' AND DATE(completed_at) = CURDATE() AND (assigned_to = ? OR assigned_to IS NULL) THEN 1 ELSE 0 END) AS done_cnt " +
                        "FROM warehouse_tasks WHERE warehouse_id = ?")) {
                    stmt.setInt(1, userId);
                    stmt.setInt(2, userId);
                    stmt.setInt(3, warehouseId);
                    try (ResultSet rs = stmt.executeQuery()) {
                        if (rs.next()) {
                            explicitOpen = rs.getInt("open_cnt");
                            explicitAssigned = rs.getInt("my_cnt");
                            explicitCompletedToday = rs.getInt("done_cnt");
                        }
                    }
                }
            }

            // 5. Completed today from stock_transactions performed by this user today
            int txToday = 0;
            try (PreparedStatement stmt = conn.prepareStatement(
                    "SELECT COUNT(*) FROM stock_transactions WHERE warehouse_id = ? AND performed_by = ? AND DATE(created_at) = CURDATE()")) {
                stmt.setInt(1, warehouseId);
                stmt.setInt(2, userId);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) txToday = rs.getInt(1);
                }
            }

            pendingTasks = receivingTasks + pickDispatchTasks + openCounts + explicitOpen;
            assignedTasks = explicitAssigned > 0 ? explicitAssigned : pendingTasks;
            completedToday = explicitCompletedToday + txToday;
        } catch (Exception e) {
            e.printStackTrace();
        }

        stats.put("assignedTasks", assignedTasks);
        stats.put("completedToday", completedToday);
        stats.put("receivingTasks", receivingTasks);
        stats.put("pendingTasks", pendingTasks);
        return stats;
    }

    public List<WarehouseTask> getStaffTaskQueue(int warehouseId, int userId) {
        List<WarehouseTask> tasks = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection()) {
            // 1. Explicit tasks from warehouse_tasks if present
            if (SchemaSupport.hasTable(conn, "warehouse_tasks")) {
                String sql = "SELECT t.task_id, t.task_reference, t.task_type, t.reference_type, t.reference_id, " +
                             "t.warehouse_id, w.warehouse_name, t.assigned_to, u.name AS assigned_name, t.priority, " +
                             "t.status, t.due_date, t.notes, t.created_at " +
                             "FROM warehouse_tasks t " +
                             "JOIN warehouses w ON t.warehouse_id = w.warehouse_id " +
                             "LEFT JOIN users u ON t.assigned_to = u.user_id " +
                             "WHERE t.warehouse_id = ? AND t.status IN ('PENDING', 'IN_PROGRESS') " +
                             "AND (t.assigned_to IS NULL OR t.assigned_to = ?) " +
                             "ORDER BY FIELD(t.priority, 'URGENT', 'HIGH', 'MEDIUM', 'LOW'), t.task_id DESC LIMIT 20";
                try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                    stmt.setInt(1, warehouseId);
                    stmt.setInt(2, userId);
                    try (ResultSet rs = stmt.executeQuery()) {
                        while (rs.next()) {
                            WarehouseTask wt = new WarehouseTask();
                            wt.setTaskId(rs.getInt("task_id"));
                            wt.setTaskReference(rs.getString("task_reference"));
                            wt.setTaskType(rs.getString("task_type"));
                            wt.setReferenceType(rs.getString("reference_type"));
                            wt.setReferenceId(rs.getObject("reference_id", Integer.class));
                            wt.setWarehouseId(rs.getInt("warehouse_id"));
                            wt.setWarehouseName(rs.getString("warehouse_name"));
                            wt.setAssignedTo(rs.getObject("assigned_to", Integer.class));
                            wt.setAssignedToName(rs.getString("assigned_name"));
                            wt.setPriority(rs.getString("priority"));
                            wt.setStatus(rs.getString("status"));
                            Date due = rs.getDate("due_date");
                            if (due != null) wt.setDueDate(due.toLocalDate());
                            wt.setNotes(rs.getString("notes"));
                            wt.setProductOrShipmentRef(rs.getString("notes") != null ? rs.getString("notes") : wt.getTaskReference());
                            applyTaskActionRoute(wt);
                            tasks.add(wt);
                        }
                    }
                }
            }

            // 2. Inbound Shipments awaiting Receiving / Putaway
            boolean hasExpected = SchemaSupport.hasColumn(conn, "shipments", "expected_date");
            String dateCol = hasExpected ? "COALESCE(s.expected_date, s.delivered_date)" : "s.delivered_date";
            String shipSql = "SELECT s.shipment_id, s.tracking_number, s.purchase_order_id, s.status, w.warehouse_name, " +
                             dateCol + " AS due_dt " +
                             "FROM shipments s JOIN warehouses w ON s.warehouse_id = w.warehouse_id " +
                             "WHERE s.warehouse_id = ? AND s.shipment_type = 'INBOUND' " +
                             "AND s.status IN ('CREATED', 'EXPECTED', 'IN_TRANSIT', 'ARRIVED', 'RECEIVING', 'PARTIALLY_RECEIVED', 'RECEIVED') " +
                             "ORDER BY s.shipment_id DESC LIMIT 10";
            try (PreparedStatement stmt = conn.prepareStatement(shipSql)) {
                stmt.setInt(1, warehouseId);
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        String st = rs.getString("status");
                        WarehouseTask wt = new WarehouseTask();
                        wt.setTaskReference("SHP-" + rs.getInt("shipment_id"));
                        wt.setTaskType("RECEIVED".equals(st) ? "PUTAWAY" : "RECEIVING");
                        wt.setReferenceType("SHIPMENT");
                        wt.setReferenceId(rs.getInt("shipment_id"));
                        String trk = rs.getString("tracking_number");
                        Integer poId = rs.getObject("purchase_order_id", Integer.class);
                        wt.setProductOrShipmentRef((trk != null && !trk.isEmpty() ? trk : "Inbound Shipment #" + rs.getInt("shipment_id"))
                                + (poId != null ? " (PO #" + poId + ")" : ""));
                        wt.setWarehouseId(warehouseId);
                        wt.setWarehouseName(rs.getString("warehouse_name"));
                        wt.setPriority("ARRIVED".equals(st) || "RECEIVING".equals(st) ? "HIGH" : "MEDIUM");
                        wt.setStatus(st);
                        Date due = rs.getDate("due_dt");
                        if (due != null) wt.setDueDate(due.toLocalDate());
                        applyTaskActionRoute(wt);
                        tasks.add(wt);
                    }
                }
            }

            // 3. Reserved Orders awaiting Picking & Packing / Dispatch
            String resSql = "SELECT r.reservation_id, r.order_reference, r.status, w.warehouse_name, " +
                            "COALESCE(SUM(ri.quantity), 0) AS total_units " +
                            "FROM order_reservations r " +
                            "JOIN warehouses w ON r.warehouse_id = w.warehouse_id " +
                            "LEFT JOIN order_reservation_items ri ON r.reservation_id = ri.reservation_id " +
                            "WHERE r.warehouse_id = ? AND r.status = 'RESERVED' " +
                            "GROUP BY r.reservation_id, r.order_reference, r.status, w.warehouse_name " +
                            "ORDER BY r.reservation_id DESC LIMIT 10";
            try (PreparedStatement stmt = conn.prepareStatement(resSql)) {
                stmt.setInt(1, warehouseId);
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        WarehouseTask wt = new WarehouseTask();
                        wt.setTaskReference("ORD-" + rs.getInt("reservation_id"));
                        wt.setTaskType("PICKING");
                        wt.setReferenceType("RESERVATION");
                        wt.setReferenceId(rs.getInt("reservation_id"));
                        wt.setProductOrShipmentRef(rs.getString("order_reference") + " (" + rs.getInt("total_units") + " units)");
                        wt.setWarehouseId(warehouseId);
                        wt.setWarehouseName(rs.getString("warehouse_name"));
                        wt.setPriority("HIGH");
                        wt.setStatus("RESERVED");
                        wt.setActionUrl("/picking");
                        wt.setActionLabel("Pick & Pack");
                        tasks.add(wt);
                    }
                }
            }

            // 4. Active Stock Counts
            String scSql = "SELECT sc.count_id, sc.notes, sc.status, w.warehouse_name " +
                           "FROM stock_counts sc JOIN warehouses w ON sc.warehouse_id = w.warehouse_id " +
                           "WHERE sc.warehouse_id = ? AND sc.status = 'IN_PROGRESS' ORDER BY sc.count_id DESC LIMIT 5";
            try (PreparedStatement stmt = conn.prepareStatement(scSql)) {
                stmt.setInt(1, warehouseId);
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        WarehouseTask wt = new WarehouseTask();
                        wt.setTaskReference("CNT-" + rs.getInt("count_id"));
                        wt.setTaskType("STOCK_COUNT");
                        wt.setReferenceType("STOCK_COUNT");
                        wt.setReferenceId(rs.getInt("count_id"));
                        wt.setProductOrShipmentRef(rs.getString("notes") != null ? rs.getString("notes") : "Cycle Count #" + rs.getInt("count_id"));
                        wt.setWarehouseId(warehouseId);
                        wt.setWarehouseName(rs.getString("warehouse_name"));
                        wt.setPriority("MEDIUM");
                        wt.setStatus("IN_PROGRESS");
                        wt.setActionUrl("/stock-counts?countId=" + rs.getInt("count_id"));
                        wt.setActionLabel("Continue Count");
                        tasks.add(wt);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return tasks;
    }

    private void applyTaskActionRoute(WarehouseTask wt) {
        String type = wt.getTaskType();
        if ("RECEIVING".equals(type)) {
            wt.setActionUrl("/receiving");
            wt.setActionLabel("Receive Goods");
        } else if ("PUTAWAY".equals(type)) {
            wt.setActionUrl("/putaway");
            wt.setActionLabel("Complete Putaway");
        } else if ("PICKING".equals(type) || "PACKING".equals(type)) {
            wt.setActionUrl("/picking");
            wt.setActionLabel("Pick & Pack");
        } else if ("DISPATCH".equals(type)) {
            wt.setActionUrl("/dispatch");
            wt.setActionLabel("Dispatch");
        } else if ("STOCK_COUNT".equals(type)) {
            wt.setActionUrl("/stock-counts");
            wt.setActionLabel("Count Stock");
        } else {
            wt.setActionUrl("/tasks");
            wt.setActionLabel("Open Task");
        }
    }

    public int getShipmentCount(String status) {
        if (status == null || status.trim().isEmpty()) {
            throw new IllegalArgumentException("Shipment status is required.");
        }
        String sql = "SELECT COUNT(*) FROM shipments WHERE status = ?";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status.trim());
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Math.toIntExact(resultSet.getLong(1)) : 0;
            }
        } catch (Exception e) {
            throw new IllegalStateException("Unable to load shipment count.", e);
        }
    }

    public List<Map<String, Object>> getWarehouseSummaries() {
        List<Map<String, Object>> summaries = new ArrayList<>();
        String sql =
            "SELECT w.warehouse_id, w.warehouse_name, w.location, " +
            "COALESCE(SUM(i.quantity), 0) AS on_hand, " +
            "COALESCE(SUM(i.reserved_quantity), 0) AS reserved, " +
            "GREATEST(COALESCE(SUM(i.quantity), 0) - COALESCE(SUM(i.reserved_quantity), 0), 0) AS available, " +
            "COUNT(DISTINCT i.product_id) AS product_count " +
            "FROM warehouses w " +
            "LEFT JOIN inventory i ON w.warehouse_id = i.warehouse_id " +
            "WHERE w.status = TRUE " +
            "GROUP BY w.warehouse_id, w.warehouse_name, w.location " +
            "ORDER BY w.warehouse_id";

        try (
            Connection connection = DBConnection.getConnection();
            PreparedStatement statement = connection.prepareStatement(sql);
            ResultSet resultSet = statement.executeQuery()
        ) {
            while (resultSet.next()) {
                Map<String, Object> map = new HashMap<>();
                map.put("warehouseId", resultSet.getInt("warehouse_id"));
                map.put("warehouseName", resultSet.getString("warehouse_name"));
                map.put("location", resultSet.getString("location"));
                map.put("onHand", resultSet.getLong("on_hand"));
                map.put("reserved", resultSet.getLong("reserved"));
                map.put("available", resultSet.getLong("available"));
                map.put("productCount", resultSet.getLong("product_count"));
                summaries.add(map);
            }
            return summaries;
        } catch (Exception e) {
            throw new IllegalStateException("Unable to load warehouse summaries.", e);
        }
    }

    public List<RecentActivity> getRecentActivities(Integer warehouseId) {
        List<RecentActivity> activities = new ArrayList<>();
        String sql =
            "SELECT p.product_name, w.warehouse_name, st.transaction_type, st.quantity, st.created_at " +
            "FROM stock_transactions st " +
            "JOIN products p ON st.product_id = p.product_id " +
            "JOIN warehouses w ON st.warehouse_id = w.warehouse_id ";

        if (warehouseId != null) {
            sql += "WHERE st.warehouse_id = ? ";
        }
        sql += "ORDER BY st.created_at DESC, st.transaction_id DESC LIMIT 10";

        try (
            Connection connection = DBConnection.getConnection();
            PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            if (warehouseId != null) {
                statement.setInt(1, warehouseId);
            }
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    activities.add(new RecentActivity(
                        resultSet.getString("product_name"),
                        resultSet.getString("warehouse_name"),
                        resultSet.getString("transaction_type"),
                        resultSet.getInt("quantity"),
                        resultSet.getTimestamp("created_at")
                    ));
                }
            }
            return activities;
        } catch (Exception e) {
            throw new IllegalStateException("Unable to load recent dashboard activities.", e);
        }
    }
}
