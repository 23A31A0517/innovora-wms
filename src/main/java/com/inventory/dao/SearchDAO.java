package com.inventory.dao;

import com.inventory.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SearchDAO {

    public Map<String, List<Map<String, String>>> globalSearch(String query) {
        return globalSearch(query, null, true, true);
    }

    public Map<String, List<Map<String, String>>> globalSearch(String query, Integer warehouseId,
                                                               boolean includeOrders, boolean includeSuppliers) {
        Map<String, List<Map<String, String>>> results = new HashMap<>();
        if (query == null || query.trim().isEmpty()) {
            return results;
        }

        String searchPattern = "%" + query.trim().toLowerCase() + "%";

        // 1. Search Products
        List<Map<String, String>> products = new ArrayList<>();
        String sqlProducts = "SELECT product_id, sku, product_name, category, price FROM products " +
                             "WHERE LOWER(product_name) LIKE ? OR LOWER(sku) LIKE ? OR LOWER(category) LIKE ? LIMIT 10";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sqlProducts)) {
            stmt.setString(1, searchPattern);
            stmt.setString(2, searchPattern);
            stmt.setString(3, searchPattern);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Map<String, String> item = new HashMap<>();
                    item.put("type", "Product");
                    item.put("title", rs.getString("product_name"));
                    item.put("subtitle", "SKU: " + rs.getString("sku") + " | Category: " + rs.getString("category"));
                    item.put("link", "products");
                    products.add(item);
                }
            }
        } catch (Exception e) { e.printStackTrace(); }
        if (!products.isEmpty()) results.put("Products", products);

        // 2. Search Purchase Orders (only for roles authorized to view POs, scoped by warehouse)
        if (includeOrders) {
            List<Map<String, String>> orders = new ArrayList<>();
            StringBuilder sqlOrders = new StringBuilder(
                    "SELECT po.purchase_order_id, po.status, s.supplier_name, w.warehouse_name " +
                    "FROM purchase_orders po " +
                    "LEFT JOIN suppliers s ON po.supplier_id = s.supplier_id " +
                    "LEFT JOIN warehouses w ON po.warehouse_id = w.warehouse_id " +
                    "WHERE (CAST(po.purchase_order_id AS CHAR) LIKE ? OR LOWER(s.supplier_name) LIKE ?) ");
            if (warehouseId != null && warehouseId > 0) {
                sqlOrders.append("AND po.warehouse_id = ? ");
            }
            sqlOrders.append("LIMIT 10");

            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sqlOrders.toString())) {
                stmt.setString(1, searchPattern);
                stmt.setString(2, searchPattern);
                if (warehouseId != null && warehouseId > 0) stmt.setInt(3, warehouseId);
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        Map<String, String> item = new HashMap<>();
                        item.put("type", "Purchase Order");
                        item.put("title", String.format("PO-%05d", rs.getInt("purchase_order_id")));
                        item.put("subtitle", "Supplier: " + rs.getString("supplier_name") + " | Warehouse: " + rs.getString("warehouse_name") + " | Status: " + rs.getString("status"));
                        item.put("link", "orders");
                        orders.add(item);
                    }
                }
            } catch (Exception e) { e.printStackTrace(); }
            if (!orders.isEmpty()) results.put("Purchase Orders", orders);
        }

        // 3. Search Transfers (scoped by warehouse)
        List<Map<String, String>> transfers = new ArrayList<>();
        StringBuilder sqlTransfers = new StringBuilder(
                "SELECT t.transfer_id, t.tracking_id, t.status, p.product_name, w1.warehouse_name AS src, w2.warehouse_name AS dst " +
                "FROM transfers t " +
                "LEFT JOIN products p ON t.product_id = p.product_id " +
                "LEFT JOIN warehouses w1 ON t.source_warehouse_id = w1.warehouse_id " +
                "LEFT JOIN warehouses w2 ON t.destination_warehouse_id = w2.warehouse_id " +
                "WHERE (LOWER(t.tracking_id) LIKE ? OR CAST(t.transfer_id AS CHAR) LIKE ? OR LOWER(p.product_name) LIKE ?) ");
        if (warehouseId != null && warehouseId > 0) {
            sqlTransfers.append("AND (t.source_warehouse_id = ? OR t.destination_warehouse_id = ?) ");
        }
        sqlTransfers.append("LIMIT 10");

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sqlTransfers.toString())) {
            stmt.setString(1, searchPattern);
            stmt.setString(2, searchPattern);
            stmt.setString(3, searchPattern);
            if (warehouseId != null && warehouseId > 0) {
                stmt.setInt(4, warehouseId);
                stmt.setInt(5, warehouseId);
            }
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Map<String, String> item = new HashMap<>();
                    item.put("type", "Transfer");
                    String trk = rs.getString("tracking_id") != null ? rs.getString("tracking_id") : ("TRF #" + rs.getInt("transfer_id"));
                    item.put("title", trk + " (" + rs.getString("product_name") + ")");
                    item.put("subtitle", "From: " + rs.getString("src") + " -> To: " + rs.getString("dst") + " | Status: " + rs.getString("status"));
                    item.put("link", "transfers");
                    transfers.add(item);
                }
            }
        } catch (Exception e) { e.printStackTrace(); }
        if (!transfers.isEmpty()) results.put("Transfers", transfers);

        // 4. Search Suppliers (Managers / Admin / Viewer only)
        if (includeSuppliers) {
            List<Map<String, String>> suppliers = new ArrayList<>();
            String sqlSuppliers = "SELECT supplier_id, supplier_name, email, phone FROM suppliers " +
                                  "WHERE LOWER(supplier_name) LIKE ? OR LOWER(email) LIKE ? OR LOWER(phone) LIKE ? LIMIT 10";
            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sqlSuppliers)) {
                stmt.setString(1, searchPattern);
                stmt.setString(2, searchPattern);
                stmt.setString(3, searchPattern);
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        Map<String, String> item = new HashMap<>();
                        item.put("type", "Supplier");
                        item.put("title", rs.getString("supplier_name"));
                        item.put("subtitle", "Email: " + rs.getString("email") + " | Phone: " + rs.getString("phone"));
                        item.put("link", "suppliers?supplierId=" + rs.getInt("supplier_id"));
                        suppliers.add(item);
                    }
                }
            } catch (Exception e) { e.printStackTrace(); }
            if (!suppliers.isEmpty()) results.put("Suppliers", suppliers);
        }

        return results;
    }
}
