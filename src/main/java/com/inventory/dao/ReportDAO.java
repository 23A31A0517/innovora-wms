package com.inventory.dao;

import com.inventory.model.ReportSummary;
import com.inventory.util.DBConnection;
import com.inventory.util.SchemaSupport;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ReportDAO {

    public ReportSummary getReportSummary() throws SQLException {
        return getReportSummary(null, null, null);
    }

    public ReportSummary getReportSummary(Integer warehouseId, Date fromDate, Date toDate) throws SQLException {
        ReportSummary summary = new ReportSummary();

        try (Connection connection = DBConnection.getConnection()) {
            // 1. Active Products
            try (PreparedStatement stmt = connection.prepareStatement("SELECT COUNT(*) FROM products WHERE status = TRUE");
                 ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) summary.setTotalProducts(rs.getInt(1));
            }

            // 2. Inventory availability (On-hand, Reserved, Available)
            String invSql = "SELECT COALESCE(SUM(quantity), 0) AS on_hand, COALESCE(SUM(reserved_quantity), 0) AS reserved, " +
                            "GREATEST(COALESCE(SUM(quantity), 0) - COALESCE(SUM(reserved_quantity), 0) " +
                            "- COALESCE(SUM(putaway_pending_quantity), 0), 0) AS available " +
                            "FROM inventory" + (warehouseId != null ? " WHERE warehouse_id = ?" : "");
            try (PreparedStatement stmt = connection.prepareStatement(invSql)) {
                if (warehouseId != null) stmt.setInt(1, warehouseId);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        summary.setTotalInventoryUnits(rs.getInt("on_hand"));
                        summary.setReservedUnits(rs.getInt("reserved"));
                        summary.setAvailableUnits(rs.getInt("available"));
                    }
                }
            }

            // 3. Low-stock products list & count (scoped by warehouse if provided)
            String lowSql = "SELECT p.sku, p.product_name, w.warehouse_name, " +
                            "(i.quantity - i.reserved_quantity - i.putaway_pending_quantity) AS available_qty, p.minimum_stock " +
                            "FROM inventory i " +
                            "JOIN products p ON i.product_id = p.product_id " +
                            "JOIN warehouses w ON i.warehouse_id = w.warehouse_id " +
                            "WHERE p.status = TRUE AND (i.quantity - i.reserved_quantity - i.putaway_pending_quantity) <= p.minimum_stock " +
                            (warehouseId != null ? "AND i.warehouse_id = ? " : "") +
                            "ORDER BY available_qty ASC LIMIT 25";
            List<Map<String, Object>> lowList = new ArrayList<>();
            try (PreparedStatement stmt = connection.prepareStatement(lowSql)) {
                if (warehouseId != null) stmt.setInt(1, warehouseId);
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        Map<String, Object> row = new HashMap<>();
                        row.put("sku", rs.getString("sku"));
                        row.put("productName", rs.getString("product_name"));
                        row.put("warehouseName", rs.getString("warehouse_name"));
                        row.put("available", rs.getInt("available_qty"));
                        row.put("minimumStock", rs.getInt("minimum_stock"));
                        lowList.add(row);
                    }
                }
            }
            summary.setLowStockList(lowList);

            String lowCountSql = "SELECT COUNT(*) FROM inventory i " +
                    "JOIN products p ON i.product_id = p.product_id " +
                    "WHERE p.status = TRUE " +
                    "AND (i.quantity - i.reserved_quantity - i.putaway_pending_quantity) <= p.minimum_stock " +
                    (warehouseId != null ? "AND i.warehouse_id = ?" : "");

            try (PreparedStatement stmt = connection.prepareStatement(lowCountSql)) {
                if (warehouseId != null) stmt.setInt(1, warehouseId);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) summary.setLowStockProducts(rs.getInt(1));
                }
            }

            // 4. Stock In / Stock Out within date range
            StringBuilder txSql = new StringBuilder(
                    "SELECT " +
                    "COALESCE(SUM(CASE WHEN transaction_type IN ('STOCK_IN', 'PURCHASE_IN', 'TRANSFER_IN', 'RETURN_IN') THEN quantity ELSE 0 END), 0) AS in_qty, " +
                    "COALESCE(SUM(CASE WHEN transaction_type IN ('STOCK_OUT', 'SALE_OUT', 'TRANSFER_OUT', 'RETURN_OUT') THEN quantity ELSE 0 END), 0) AS out_qty " +
                    "FROM stock_transactions WHERE 1=1 ");
            List<Object> txParams = new ArrayList<>();
            if (warehouseId != null) { txSql.append("AND warehouse_id = ? "); txParams.add(warehouseId); }
            if (fromDate != null) { txSql.append("AND DATE(created_at) >= ? "); txParams.add(fromDate); }
            if (toDate != null) { txSql.append("AND DATE(created_at) <= ? "); txParams.add(toDate); }
            try (PreparedStatement stmt = connection.prepareStatement(txSql.toString())) {
                for (int i = 0; i < txParams.size(); i++) stmt.setObject(i + 1, txParams.get(i));
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        summary.setStockInUnits(rs.getInt("in_qty"));
                        summary.setStockOutUnits(rs.getInt("out_qty"));
                    }
                }
            }

            // 5. Transfers
            StringBuilder trfSql = new StringBuilder("SELECT COUNT(*) FROM transfers WHERE 1=1 ");
            List<Object> trfParams = new ArrayList<>();
            if (warehouseId != null) {
                trfSql.append("AND (source_warehouse_id = ? OR destination_warehouse_id = ?) ");
                trfParams.add(warehouseId);
                trfParams.add(warehouseId);
            }
            if (fromDate != null) { trfSql.append("AND DATE(created_at) >= ? "); trfParams.add(fromDate); }
            if (toDate != null) { trfSql.append("AND DATE(created_at) <= ? "); trfParams.add(toDate); }
            try (PreparedStatement stmt = connection.prepareStatement(trfSql.toString())) {
                for (int i = 0; i < trfParams.size(); i++) stmt.setObject(i + 1, trfParams.get(i));
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) summary.setTotalTransfers(rs.getInt(1));
                }
            }

            // 6. Purchase Orders Breakdown
            StringBuilder poSql = new StringBuilder(
                    "SELECT COUNT(*) AS total_po, " +
                    "COALESCE(SUM(CASE WHEN status NOT IN ('RECEIVED', 'CANCELLED', 'REJECTED') THEN 1 ELSE 0 END), 0) AS pending_po, " +
                    "COALESCE(SUM(CASE WHEN status = 'RECEIVED' THEN 1 ELSE 0 END), 0) AS completed_po " +
                    "FROM purchase_orders WHERE 1=1 ");
            List<Object> poParams = new ArrayList<>();
            if (warehouseId != null) { poSql.append("AND warehouse_id = ? "); poParams.add(warehouseId); }
            if (fromDate != null) { poSql.append("AND DATE(created_at) >= ? "); poParams.add(fromDate); }
            if (toDate != null) { poSql.append("AND DATE(created_at) <= ? "); poParams.add(toDate); }
            try (PreparedStatement stmt = connection.prepareStatement(poSql.toString())) {
                for (int i = 0; i < poParams.size(); i++) stmt.setObject(i + 1, poParams.get(i));
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        summary.setTotalPurchaseOrders(rs.getInt("total_po"));
                        summary.setPendingPurchaseOrders(rs.getInt("pending_po"));
                        summary.setCompletedPurchaseOrders(rs.getInt("completed_po"));
                    }
                }
            }

            // 7. Shipment Performance (Inbound & Outbound & Delayed)
            boolean hasExpected = SchemaSupport.hasColumn(connection, "shipments", "expected_date");
            String dueExpr = hasExpected ? "COALESCE(expected_date, delivered_date)" : "delivered_date";
            StringBuilder shpSql = new StringBuilder(
                    "SELECT " +
                    "COALESCE(SUM(CASE WHEN shipment_type = 'INBOUND' THEN 1 ELSE 0 END), 0) AS inb_total, " +
                    "COALESCE(SUM(CASE WHEN shipment_type = 'INBOUND' AND status = 'RECEIVED' THEN 1 ELSE 0 END), 0) AS inb_rec, " +
                    "COALESCE(SUM(CASE WHEN shipment_type = 'INBOUND' AND status = 'PUTAWAY' THEN 1 ELSE 0 END), 0) AS inb_putaway, " +
                    "COALESCE(SUM(CASE WHEN shipment_type = 'OUTBOUND' THEN 1 ELSE 0 END), 0) AS out_total, " +
                    "COALESCE(SUM(CASE WHEN shipment_type = 'OUTBOUND' AND status = 'DELIVERED' THEN 1 ELSE 0 END), 0) AS out_del, " +
                    "COALESCE(SUM(CASE WHEN status NOT IN ('RECEIVED', 'DELIVERED', 'PUTAWAY', 'CANCELLED') " +
                    "AND ((" + dueExpr + " IS NOT NULL AND " + dueExpr + " < CURDATE()) OR (" + dueExpr + " IS NULL AND shipped_date IS NOT NULL AND DATEDIFF(CURDATE(), shipped_date) > 7)) THEN 1 ELSE 0 END), 0) AS delayed_cnt " +
                    "FROM shipments WHERE 1=1 ");
            List<Object> shpParams = new ArrayList<>();
            if (warehouseId != null) { shpSql.append("AND warehouse_id = ? "); shpParams.add(warehouseId); }
            if (fromDate != null) { shpSql.append("AND DATE(created_at) >= ? "); shpParams.add(fromDate); }
            if (toDate != null) { shpSql.append("AND DATE(created_at) <= ? "); shpParams.add(toDate); }
            try (PreparedStatement stmt = connection.prepareStatement(shpSql.toString())) {
                for (int i = 0; i < shpParams.size(); i++) stmt.setObject(i + 1, shpParams.get(i));
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        summary.setInboundShipmentsTotal(rs.getInt("inb_total"));
                        summary.setInboundShipmentsReceived(rs.getInt("inb_rec"));
                        summary.setInboundShipmentsPutaway(rs.getInt("inb_putaway"));
                        summary.setOutboundShipmentsTotal(rs.getInt("out_total"));
                        summary.setOutboundShipmentsDelivered(rs.getInt("out_del"));
                        summary.setDelayedShipments(rs.getInt("delayed_cnt"));
                    }
                }
            }

            // 8. Stock Count Accuracy
            StringBuilder scSql = new StringBuilder(
                    "SELECT COUNT(DISTINCT sc.count_id) AS completed_cnt, " +
                    "COUNT(sci.item_id) AS total_items, " +
                    "COALESCE(SUM(CASE WHEN sci.discrepancy = 0 THEN 1 ELSE 0 END), 0) AS accurate_items " +
                    "FROM stock_counts sc " +
                    "LEFT JOIN stock_count_items sci ON sc.count_id = sci.count_id " +
                    "WHERE sc.status = 'COMPLETED' ");
            List<Object> scParams = new ArrayList<>();
            if (warehouseId != null) { scSql.append("AND sc.warehouse_id = ? "); scParams.add(warehouseId); }
            if (fromDate != null) { scSql.append("AND DATE(sc.created_at) >= ? "); scParams.add(fromDate); }
            if (toDate != null) { scSql.append("AND DATE(sc.created_at) <= ? "); scParams.add(toDate); }
            try (PreparedStatement stmt = connection.prepareStatement(scSql.toString())) {
                for (int i = 0; i < scParams.size(); i++) stmt.setObject(i + 1, scParams.get(i));
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        summary.setCompletedStockCounts(rs.getInt("completed_cnt"));
                        int totItems = rs.getInt("total_items");
                        int accItems = rs.getInt("accurate_items");
                        summary.setStockCountAccuracyPct(totItems > 0 ? Math.round((accItems * 1000.0) / totItems) / 10.0 : 100.0);
                    }
                }
            }

            // 9. Open Receiving Discrepancies
            if (SchemaSupport.hasTable(connection, "receiving_discrepancies")) {
                String dSql = "SELECT COUNT(*) FROM receiving_discrepancies WHERE status = 'OPEN'"
                        + (warehouseId != null ? " AND warehouse_id = ?" : "");
                try (PreparedStatement stmt = connection.prepareStatement(dSql)) {
                    if (warehouseId != null) stmt.setInt(1, warehouseId);
                    try (ResultSet rs = stmt.executeQuery()) {
                        if (rs.next()) summary.setOpenDiscrepancies(rs.getInt(1));
                    }
                }
            }

            // 10. Pending Warehouse Tasks (current state)
            String taskSql = "SELECT COUNT(*) FROM warehouse_tasks " +
                    "WHERE status IN ('PENDING', 'IN_PROGRESS')" +
                    (warehouseId != null ? " AND warehouse_id = ?" : "");

            try (PreparedStatement stmt = connection.prepareStatement(taskSql)) {
                if (warehouseId != null) stmt.setInt(1, warehouseId);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) summary.setPendingTasksCount(rs.getInt(1));
                }
            }

            // 11. Supplier Performance
            StringBuilder supSql = new StringBuilder(
                    "SELECT s.supplier_name, COUNT(po.purchase_order_id) AS total_orders, " +
                    "SUM(CASE WHEN po.status = 'RECEIVED' THEN 1 ELSE 0 END) AS received_orders, " +
                    "SUM(CASE WHEN po.status = 'CANCELLED' OR po.status = 'REJECTED' THEN 1 ELSE 0 END) AS cancelled_orders " +
                    "FROM suppliers s " +
                    "LEFT JOIN purchase_orders po ON s.supplier_id = po.supplier_id ");
            if (warehouseId != null) supSql.append("AND po.warehouse_id = ? ");
            if (fromDate != null) supSql.append("AND DATE(po.created_at) >= ? ");
            if (toDate != null) supSql.append("AND DATE(po.created_at) <= ? ");
            supSql.append("GROUP BY s.supplier_id, s.supplier_name ORDER BY total_orders DESC, s.supplier_name LIMIT 15");

            List<Map<String, Object>> supList = new ArrayList<>();
            try (PreparedStatement stmt = connection.prepareStatement(supSql.toString())) {
                int idx = 1;
                if (warehouseId != null) stmt.setInt(idx++, warehouseId);
                if (fromDate != null) stmt.setDate(idx++, fromDate);
                if (toDate != null) stmt.setDate(idx, toDate);
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        Map<String, Object> row = new HashMap<>();
                        row.put("supplierName", rs.getString("supplier_name"));
                        int tot = rs.getInt("total_orders");
                        int rec = rs.getInt("received_orders");
                        int canc = rs.getInt("cancelled_orders");
                        row.put("totalOrders", tot);
                        row.put("receivedOrders", rec);
                        row.put("cancelledOrders", canc);
                        int eligible = tot - canc;
                        row.put("rate", eligible > 0 ? Math.round((rec * 100.0f) / eligible) : 0);
                        supList.add(row);
                    }
                }
            }
            summary.setSupplierPerformanceList(supList);
        }

        return summary;
    }
}
