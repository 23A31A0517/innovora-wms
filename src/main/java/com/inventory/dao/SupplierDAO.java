
package com.inventory.dao;

import com.inventory.model.PurchaseOrder;
import com.inventory.model.Supplier;
import com.inventory.util.DBConnection;
import com.inventory.util.SchemaSupport;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SupplierDAO {

    public enum InsertResult {
        SUCCESS,
        DUPLICATE_CODE,
        INVALID_INPUT,
        DATABASE_ERROR
    }

    public List<Supplier> getAllSuppliers() {
        List<Supplier> suppliers = new ArrayList<>();

        try (Connection connection = DBConnection.getConnection()) {
            boolean hasCode = SchemaSupport.hasColumn(connection, "suppliers", "supplier_code");
            boolean hasContact = SchemaSupport.hasColumn(connection, "suppliers", "contact_person");
            boolean hasTerms = SchemaSupport.hasColumn(connection, "suppliers", "payment_terms");
            boolean hasStatus = SchemaSupport.hasColumn(connection, "suppliers", "status");
            boolean hasNotes = SchemaSupport.hasColumn(connection, "suppliers", "notes");

            StringBuilder sql = new StringBuilder();
            sql.append("SELECT s.supplier_id, s.supplier_name, s.email, s.phone, s.address");

            if (hasCode) sql.append(", s.supplier_code");
            if (hasContact) sql.append(", s.contact_person");
            if (hasTerms) sql.append(", s.payment_terms");
            if (hasStatus) sql.append(", s.status");
            if (hasNotes) sql.append(", s.notes");

            sql.append(", COUNT(po.purchase_order_id) AS total_orders");
            sql.append(", SUM(CASE WHEN po.status = 'RECEIVED' THEN 1 ELSE 0 END) AS completed_orders");
            sql.append(" FROM suppliers s");
            sql.append(" LEFT JOIN purchase_orders po ON s.supplier_id = po.supplier_id");
            sql.append(" GROUP BY s.supplier_id, s.supplier_name, s.email, s.phone, s.address");

            if (hasCode) sql.append(", s.supplier_code");
            if (hasContact) sql.append(", s.contact_person");
            if (hasTerms) sql.append(", s.payment_terms");
            if (hasStatus) sql.append(", s.status");
            if (hasNotes) sql.append(", s.notes");

            sql.append(" ORDER BY s.supplier_id");

            try (PreparedStatement statement = connection.prepareStatement(sql.toString());
                 ResultSet rs = statement.executeQuery()) {

                while (rs.next()) {
                    Supplier supplier = new Supplier();

                    supplier.setSupplierId(rs.getInt("supplier_id"));
                    supplier.setSupplierName(rs.getString("supplier_name"));
                    supplier.setEmail(rs.getString("email"));
                    supplier.setPhone(rs.getString("phone"));
                    supplier.setAddress(rs.getString("address"));

                    String supplierCode = hasCode
                            ? rs.getString("supplier_code")
                            : null;

                    supplier.setSupplierCode(
                            supplierCode != null && !supplierCode.isBlank()
                                    ? supplierCode
                                    : String.format("SUP-%04d", supplier.getSupplierId())
                    );

                    if (hasContact) {
                        supplier.setContactPerson(rs.getString("contact_person"));
                    }

                    if (hasTerms) {
                        supplier.setPaymentTerms(rs.getString("payment_terms"));
                    }

                    if (hasStatus) {
                        supplier.setStatus(rs.getBoolean("status"));
                    }

                    if (hasNotes) {
                        supplier.setNotes(rs.getString("notes"));
                    }

                    supplier.setTotalOrders(rs.getInt("total_orders"));
                    supplier.setCompletedOrders(rs.getInt("completed_orders"));

                    suppliers.add(supplier);
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return suppliers;
    }

    public Supplier getSupplierById(int supplierId) {
        if (supplierId <= 0) {
            return null;
        }

        for (Supplier supplier : getAllSuppliers()) {
            if (supplier.getSupplierId() == supplierId) {
                return supplier;
            }
        }

        return null;
    }

    public List<PurchaseOrder> getSupplierPurchaseHistory(
            int supplierId,
            Integer warehouseId) {

        List<PurchaseOrder> history = new ArrayList<>();

        if (supplierId <= 0) {
            return history;
        }

        String sql =
                "SELECT po.purchase_order_id, po.supplier_id, po.warehouse_id, " +
                "w.warehouse_name, po.status, po.created_at " +
                "FROM purchase_orders po " +
                "LEFT JOIN warehouses w ON po.warehouse_id = w.warehouse_id " +
                "WHERE po.supplier_id = ? ";

        if (warehouseId != null && warehouseId > 0) {
            sql += "AND po.warehouse_id = ? ";
        }

        sql += "ORDER BY po.purchase_order_id DESC LIMIT 20";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, supplierId);

            if (warehouseId != null && warehouseId > 0) {
                stmt.setInt(2, warehouseId);
            }

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    PurchaseOrder po = new PurchaseOrder();

                    po.setPurchaseOrderId(rs.getInt("purchase_order_id"));
                    po.setPoNumber(String.format("PO-%05d", po.getPurchaseOrderId()));
                    po.setSupplierId(rs.getInt("supplier_id"));
                    po.setWarehouseId(rs.getInt("warehouse_id"));
                    po.setWarehouseName(rs.getString("warehouse_name"));
                    po.setStatus(rs.getString("status"));

                    if (rs.getTimestamp("created_at") != null) {
                        po.setCreatedAt(
                                rs.getTimestamp("created_at").toLocalDateTime()
                        );
                    }

                    history.add(po);
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return history;
    }

    public List<Map<String, Object>> getSuppliedProducts(int supplierId) {
        List<Map<String, Object>> products = new ArrayList<>();

        if (supplierId <= 0) {
            return products;
        }

        String sql =
                "SELECT p.product_id, p.sku, p.product_name, p.category, " +
                "SUM(poi.quantity) AS total_ordered, " +
                "MAX(poi.unit_price) AS last_price " +
                "FROM purchase_order_items poi " +
                "JOIN purchase_orders po " +
                "ON poi.purchase_order_id = po.purchase_order_id " +
                "JOIN products p ON poi.product_id = p.product_id " +
                "WHERE po.supplier_id = ? " +
                "GROUP BY p.product_id, p.sku, p.product_name, p.category " +
                "ORDER BY p.product_name";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, supplierId);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> row = new HashMap<>();

                    row.put("productId", rs.getInt("product_id"));
                    row.put("sku", rs.getString("sku"));
                    row.put("productName", rs.getString("product_name"));
                    row.put("category", rs.getString("category"));
                    row.put("totalOrdered", rs.getInt("total_ordered"));
                    row.put("lastPrice", rs.getBigDecimal("last_price"));

                    products.add(row);
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return products;
    }

    public InsertResult insertSupplier(Supplier supplier) {

        if (supplier == null
                || supplier.getSupplierName() == null
                || supplier.getSupplierName().trim().isEmpty()) {
            return InsertResult.INVALID_INPUT;
        }

        String supplierName = supplier.getSupplierName().trim();

        String supplierCode = supplier.getSupplierCode();

        if (supplierCode != null) {
            supplierCode = supplierCode.trim();

            if (supplierCode.isEmpty()) {
                supplierCode = null;
            } else if (supplierCode.length() > 40) {
                return InsertResult.INVALID_INPUT;
            }
        }

        try (Connection connection = DBConnection.getConnection()) {

            boolean originalAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);

            try {
                boolean hasCode = SchemaSupport.hasColumn(
                        connection, "suppliers", "supplier_code"
                );

                boolean hasContact = SchemaSupport.hasColumn(
                        connection, "suppliers", "contact_person"
                );

                boolean hasTerms = SchemaSupport.hasColumn(
                        connection, "suppliers", "payment_terms"
                );

                if (!hasCode && supplierCode != null) {
                    connection.rollback();
                    return InsertResult.INVALID_INPUT;
                }

                StringBuilder columns = new StringBuilder(
                        "supplier_name, email, phone, address"
                );

                StringBuilder values = new StringBuilder("?, ?, ?, ?");

                if (hasCode) {
                    columns.append(", supplier_code");
                    values.append(", ?");
                }

                if (hasContact) {
                    columns.append(", contact_person");
                    values.append(", ?");
                }

                if (hasTerms) {
                    columns.append(", payment_terms");
                    values.append(", ?");
                }

                String sql = "INSERT INTO suppliers (" + columns
                        + ") VALUES (" + values + ")";

                int supplierId;

                try (PreparedStatement statement = connection.prepareStatement(
                        sql, Statement.RETURN_GENERATED_KEYS)) {

                    int index = 1;

                    statement.setString(index++, supplierName);
                    statement.setString(index++, supplier.getEmail());
                    statement.setString(index++, supplier.getPhone());
                    statement.setString(index++, supplier.getAddress());

                    if (hasCode) {
                        statement.setString(index++, supplierCode);
                    }

                    if (hasContact) {
                        statement.setString(index++, supplier.getContactPerson());
                    }

                    if (hasTerms) {
                        statement.setString(index, supplier.getPaymentTerms());
                    }

                    int rowsInserted = statement.executeUpdate();

                    if (rowsInserted != 1) {
                        connection.rollback();
                        return InsertResult.DATABASE_ERROR;
                    }

                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (!keys.next()) {
                            connection.rollback();
                            return InsertResult.DATABASE_ERROR;
                        }

                        supplierId = keys.getInt(1);

                        if (keys.wasNull() || supplierId <= 0) {
                            connection.rollback();
                            return InsertResult.DATABASE_ERROR;
                        }
                    }
                }

                String finalSupplierCode = supplierCode;

                if (hasCode && finalSupplierCode == null) {
                    finalSupplierCode = String.format("SUP-%04d", supplierId);
                }

                if (hasCode) {
                    String updateSql =
                            "UPDATE suppliers SET supplier_code = ? " +
                            "WHERE supplier_id = ?";

                    try (PreparedStatement update = connection.prepareStatement(updateSql)) {
                        update.setString(1, finalSupplierCode);
                        update.setInt(2, supplierId);

                        if (update.executeUpdate() != 1) {
                            connection.rollback();
                            return InsertResult.DATABASE_ERROR;
                        }
                    }
                }

                connection.commit();

                supplier.setSupplierId(supplierId);
                supplier.setSupplierName(supplierName);

                if (hasCode) {
                    supplier.setSupplierCode(finalSupplierCode);
                }

                return InsertResult.SUCCESS;

            } catch (SQLException | RuntimeException e) {

                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }

                if (e instanceof SQLException sqlException
                        && sqlException.getErrorCode() == 1062) {
                    return InsertResult.DUPLICATE_CODE;
                }

                e.printStackTrace();
                return InsertResult.DATABASE_ERROR;

            } finally {
                try {
                    connection.setAutoCommit(originalAutoCommit);
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }

        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                return InsertResult.DUPLICATE_CODE;
            }

            e.printStackTrace();
            return InsertResult.DATABASE_ERROR;
        }
    }
}
