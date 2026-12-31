package com.inventory.dao;

import com.inventory.model.Shipment;
import com.inventory.model.ShipmentItem;
import com.inventory.model.PurchaseOrderItem;
import com.inventory.util.DBConnection;
import com.inventory.util.SchemaSupport;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ShipmentDAO {

    public void createShipment(Shipment shipment) throws SQLException {
        try (Connection connection = DBConnection.getConnection()) {
            boolean hasExpected = SchemaSupport.hasColumn(connection, "shipments", "expected_date");
            boolean hasCarrier = SchemaSupport.hasColumn(connection, "shipments", "carrier");
            boolean hasAssignedTo = SchemaSupport.hasColumn(connection, "shipments", "assigned_to");
            boolean hasNotes = SchemaSupport.hasColumn(connection, "shipments", "notes");

            String statusToUse = resolveSchemaSafeStatus(connection, shipment.getStatus());

            StringBuilder cols = new StringBuilder(
                    "purchase_order_id, warehouse_id, shipment_type, status, tracking_number, shipped_date, delivered_date, created_by");
            StringBuilder vals = new StringBuilder("?, ?, ?, ?, ?, ?, ?, ?");

            if (hasExpected) {
                cols.append(", expected_date");
                vals.append(", ?");
            }
            if (hasCarrier) {
                cols.append(", carrier");
                vals.append(", ?");
            }
            if (hasAssignedTo) {
                cols.append(", assigned_to");
                vals.append(", ?");
            }
            if (hasNotes) {
                cols.append(", notes");
                vals.append(", ?");
            }

            String sql = "INSERT INTO shipments (" + cols + ") VALUES (" + vals + ")";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                int idx = 1;
                if (shipment.getPurchaseOrderId() == null) {
                    statement.setNull(idx++, Types.INTEGER);
                } else {
                    statement.setInt(idx++, shipment.getPurchaseOrderId());
                }

                statement.setInt(idx++, shipment.getWarehouseId());
                statement.setString(idx++, shipment.getShipmentType());
                statement.setString(idx++, statusToUse);
                statement.setString(idx++, shipment.getTrackingNumber());

                if (shipment.getShippedDate() == null) {
                    statement.setNull(idx++, Types.DATE);
                } else {
                    statement.setDate(idx++, shipment.getShippedDate());
                }

                if (shipment.getDeliveredDate() == null) {
                    statement.setNull(idx++, Types.DATE);
                } else {
                    statement.setDate(idx++, shipment.getDeliveredDate());
                }

                statement.setInt(idx++, shipment.getCreatedBy());

                if (hasExpected) {
                    if (shipment.getExpectedDate() == null) {
                        statement.setNull(idx++, Types.DATE);
                    } else {
                        statement.setDate(idx++, shipment.getExpectedDate());
                    }
                }
                if (hasCarrier) {
                    statement.setString(idx++, shipment.getCarrier());
                }
                if (hasAssignedTo) {
                    if (shipment.getAssignedTo() == null) {
                        statement.setNull(idx++, Types.INTEGER);
                    } else {
                        statement.setInt(idx++, shipment.getAssignedTo());
                    }
                }
                if (hasNotes) {
                    statement.setString(idx, shipment.getNotes());
                }

                statement.executeUpdate();
            }
        }
    }

    public int createInboundShipment(Shipment shipment) throws SQLException {
        if (shipment == null
                || !"INBOUND".equalsIgnoreCase(shipment.getShipmentType())
                || shipment.getWarehouseId() <= 0
                || shipment.getCreatedBy() <= 0
                || shipment.getItems() == null
                || shipment.getItems().isEmpty()) {
            throw new SQLException("Invalid inbound shipment or empty shipment lines.");
        }

        Integer purchaseOrderId = shipment.getPurchaseOrderId();
        if (purchaseOrderId != null && purchaseOrderId <= 0) {
            throw new SQLException("Invalid purchase order reference.");
        }

        boolean linkedToPO = purchaseOrderId != null;
        java.util.Set<Integer> submittedPOLineIds = new java.util.HashSet<>();
        java.util.Set<Integer> submittedStandaloneProductIds = new java.util.HashSet<>();

        try (Connection connection = DBConnection.getConnection()) {
            connection.setAutoCommit(false);

            try {
                java.util.Map<Integer, int[]> poLines = new java.util.HashMap<>();

                if (linkedToPO) {
                    String poSql =
                            "SELECT warehouse_id, status FROM purchase_orders " +
                            "WHERE purchase_order_id = ? FOR UPDATE";

                    try (PreparedStatement stmt = connection.prepareStatement(poSql)) {
                        stmt.setInt(1, purchaseOrderId);
                        try (ResultSet rs = stmt.executeQuery()) {
                            if (!rs.next()) {
                                throw new SQLException("Purchase order not found.");
                            }

                            if (rs.getInt("warehouse_id") != shipment.getWarehouseId()) {
                                throw new SQLException("Shipment warehouse does not match the purchase order.");
                            }

                            String poStatus = rs.getString("status");
                            if (!"APPROVED".equals(poStatus)
                                    && !"ORDERED".equals(poStatus)
                                    && !"PARTIALLY_RECEIVED".equals(poStatus)) {
                                throw new SQLException("Purchase order is not eligible for shipment allocation.");
                            }
                        }
                    }

                    String linesSql =
                            "SELECT purchase_order_item_id, product_id, quantity, " +
                            "COALESCE(received_quantity, 0) AS received_quantity " +
                            "FROM purchase_order_items " +
                            "WHERE purchase_order_id = ? ORDER BY purchase_order_item_id FOR UPDATE";

                    try (PreparedStatement stmt = connection.prepareStatement(linesSql)) {
                        stmt.setInt(1, purchaseOrderId);
                        try (ResultSet rs = stmt.executeQuery()) {
                            while (rs.next()) {
                                poLines.put(
                                        rs.getInt("purchase_order_item_id"),
                                        new int[] {
                                                rs.getInt("product_id"),
                                                rs.getInt("quantity"),
                                                rs.getInt("received_quantity")
                                        }
                                );
                            }
                        }
                    }

                    if (poLines.isEmpty()) {
                        throw new SQLException("Purchase order has no item lines.");
                    }
                }

                for (ShipmentItem item : shipment.getItems()) {
                    if (item == null || item.getProductId() <= 0
                            || item.getExpectedQuantity() <= 0) {
                        throw new SQLException("Every shipment line requires a valid product and positive quantity.");
                    }

                    Integer poItemId = item.getPurchaseOrderItemId();

                    if (linkedToPO) {
                        if (poItemId == null || poItemId <= 0
                                || !submittedPOLineIds.add(poItemId)) {
                            throw new SQLException("Each purchase-order shipment line must reference one unique PO item.");
                        }

                        int[] poLine = poLines.get(poItemId);
                        if (poLine == null) {
                            throw new SQLException("A shipment line references an item outside the selected purchase order.");
                        }

                        if (poLine[0] != item.getProductId()) {
                            throw new SQLException("Shipment product does not match its purchase-order line.");
                        }

                        int activeAllocated = 0;
                        String allocationSql =
                                "SELECT COALESCE(SUM(si.expected_quantity), 0) " +
                                "FROM shipment_items si " +
                                "JOIN shipments s ON s.shipment_id = si.shipment_id " +
                                "WHERE si.purchase_order_item_id = ? " +
                                "AND s.status NOT IN ('CANCELLED', 'RECEIVED')";

                        try (PreparedStatement stmt = connection.prepareStatement(allocationSql)) {
                            stmt.setInt(1, poItemId);
                            try (ResultSet rs = stmt.executeQuery()) {
                                if (rs.next()) {
                                    activeAllocated = rs.getInt(1);
                                }
                            }
                        }

                        int remaining = poLine[1] - poLine[2] - activeAllocated;
                        if (item.getExpectedQuantity() > remaining) {
                            throw new SQLException(
                                    "Shipment quantity exceeds the remaining allocatable quantity for PO item "
                                            + poItemId + ". Remaining: " + Math.max(0, remaining)
                            );
                        }
                    } else {
                        if (poItemId != null) {
                            throw new SQLException("Standalone shipment lines cannot reference purchase-order items.");
                        }

                        if (!submittedStandaloneProductIds.add(item.getProductId())) {
                            throw new SQLException("A standalone shipment cannot contain the same product more than once.");
                        }

                        String productSql =
                                "SELECT status FROM products WHERE product_id = ? FOR UPDATE";

                        try (PreparedStatement stmt = connection.prepareStatement(productSql)) {
                            stmt.setInt(1, item.getProductId());
                            try (ResultSet rs = stmt.executeQuery()) {
                                if (!rs.next() || !rs.getBoolean("status")) {
                                    throw new SQLException("Standalone shipment product does not exist or is inactive.");
                                }
                            }
                        }
                    }
                }

                String insertHeader =
                        "INSERT INTO shipments " +
                        "(purchase_order_id, warehouse_id, shipment_type, status, tracking_number, " +
                        "shipped_date, delivered_date, created_by, expected_date, carrier, assigned_to, notes) " +
                        "VALUES (?, ?, 'INBOUND', 'EXPECTED', ?, ?, ?, ?, ?, ?, ?, ?)";

                int shipmentId;

                try (PreparedStatement stmt = connection.prepareStatement(
                        insertHeader, Statement.RETURN_GENERATED_KEYS)) {

                    if (linkedToPO) {
                        stmt.setInt(1, purchaseOrderId);
                    } else {
                        stmt.setNull(1, Types.INTEGER);
                    }

                    stmt.setInt(2, shipment.getWarehouseId());
                    stmt.setString(3, shipment.getTrackingNumber());

                    if (shipment.getShippedDate() == null) {
                        stmt.setNull(4, Types.DATE);
                    } else {
                        stmt.setDate(4, shipment.getShippedDate());
                    }

                    if (shipment.getDeliveredDate() == null) {
                        stmt.setNull(5, Types.DATE);
                    } else {
                        stmt.setDate(5, shipment.getDeliveredDate());
                    }

                    stmt.setInt(6, shipment.getCreatedBy());

                    if (shipment.getExpectedDate() == null) {
                        stmt.setNull(7, Types.DATE);
                    } else {
                        stmt.setDate(7, shipment.getExpectedDate());
                    }

                    stmt.setString(8, shipment.getCarrier());

                    if (shipment.getAssignedTo() == null) {
                        stmt.setNull(9, Types.INTEGER);
                    } else {
                        stmt.setInt(9, shipment.getAssignedTo());
                    }

                    stmt.setString(10, shipment.getNotes());

                    if (stmt.executeUpdate() != 1) {
                        throw new SQLException("Could not create inbound shipment header.");
                    }

                    try (ResultSet keys = stmt.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Shipment ID was not generated.");
                        }
                        shipmentId = keys.getInt(1);
                    }
                }

                String insertLine =
                        "INSERT INTO shipment_items " +
                        "(shipment_id, purchase_order_item_id, product_id, expected_quantity) " +
                        "VALUES (?, ?, ?, ?)";

                try (PreparedStatement stmt = connection.prepareStatement(insertLine)) {
                    for (ShipmentItem item : shipment.getItems()) {
                        stmt.setInt(1, shipmentId);

                        if (item.getPurchaseOrderItemId() == null) {
                            stmt.setNull(2, Types.INTEGER);
                        } else {
                            stmt.setInt(2, item.getPurchaseOrderItemId());
                        }

                        stmt.setInt(3, item.getProductId());
                        stmt.setInt(4, item.getExpectedQuantity());

                        if (stmt.executeUpdate() != 1) {
                            throw new SQLException("Could not save every inbound shipment line.");
                        }
                    }
                }

                connection.commit();
                shipment.setShipmentId(shipmentId);
                return shipmentId;

            } catch (SQLException | RuntimeException ex) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    ex.addSuppressed(rollbackError);
                }

                if (ex instanceof SQLException) {
                    throw (SQLException) ex;
                }
                throw new SQLException("Inbound shipment creation failed.", ex);
            }
        }
    }

    public List<PurchaseOrderItem> getAllocatablePurchaseOrderItems(
            int purchaseOrderId, int warehouseId) throws SQLException {

        if (purchaseOrderId <= 0 || warehouseId <= 0) {
            throw new IllegalArgumentException("Valid purchase order and warehouse IDs are required.");
        }

        String sql =
                "SELECT poi.purchase_order_item_id, poi.purchase_order_id, " +
                "poi.product_id, p.product_name, p.sku, poi.quantity, " +
                "COALESCE(poi.received_quantity, 0) AS received_quantity, " +
                "COALESCE(alloc.allocated_quantity, 0) AS allocated_quantity " +
                "FROM purchase_orders po " +
                "JOIN purchase_order_items poi ON poi.purchase_order_id = po.purchase_order_id " +
                "LEFT JOIN products p ON p.product_id = poi.product_id " +
                "LEFT JOIN (" +
                "  SELECT si.purchase_order_item_id, SUM(si.expected_quantity) AS allocated_quantity " +
                "  FROM shipment_items si " +
                "  JOIN shipments s ON s.shipment_id = si.shipment_id " +
                "  WHERE s.status NOT IN ('CANCELLED', 'RECEIVED') " +
                "  GROUP BY si.purchase_order_item_id" +
                ") alloc ON alloc.purchase_order_item_id = poi.purchase_order_item_id " +
                "WHERE po.purchase_order_id = ? " +
                "AND po.warehouse_id = ? " +
                "AND po.status IN ('APPROVED', 'ORDERED', 'PARTIALLY_RECEIVED') " +
                "ORDER BY poi.purchase_order_item_id";

        List<PurchaseOrderItem> items = new ArrayList<>();

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, purchaseOrderId);
            statement.setInt(2, warehouseId);

            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    PurchaseOrderItem item = new PurchaseOrderItem();
                    item.setPurchaseOrderItemId(rs.getInt("purchase_order_item_id"));
                    item.setPurchaseOrderId(rs.getInt("purchase_order_id"));
                    item.setProductId(rs.getInt("product_id"));
                    item.setProductName(rs.getString("product_name"));
                    item.setSku(rs.getString("sku"));
                    item.setQuantity(rs.getInt("quantity"));
                    item.setReceivedQuantity(rs.getInt("received_quantity"));
                    item.setAllocatedQuantity(rs.getInt("allocated_quantity"));
                    items.add(item);
                }
            }
        }

        return items;
    }
    public List<Shipment> getAllShipments() throws SQLException {
    return findShipments(null, null, null, null, null, false);
}

    public Shipment getShipmentById(int shipmentId) throws SQLException {
    if (shipmentId <= 0) {
        return null;
    }

    List<Shipment> shipments = getAllShipments();

    for (Shipment shipment : shipments) {
        if (shipment.getShipmentId() == shipmentId) {
            return shipment;
        }
    }

    return null;
}

    public List<Shipment> findShipments(Integer warehouseId, String shipmentType, Integer supplierId,
                                        String status, Date expectedDate, boolean delayedOnly) throws SQLException {
        List<Shipment> shipments = new ArrayList<>();

        try (Connection connection = DBConnection.getConnection()) {
            boolean hasExpected = SchemaSupport.hasColumn(connection, "shipments", "expected_date");
            boolean hasReceivedDate = SchemaSupport.hasColumn(connection, "shipments", "received_date");
            boolean hasCarrier = SchemaSupport.hasColumn(connection, "shipments", "carrier");
            boolean hasAssignedTo = SchemaSupport.hasColumn(connection, "shipments", "assigned_to");
            boolean hasNotes = SchemaSupport.hasColumn(connection, "shipments", "notes");

            StringBuilder sql = new StringBuilder();
            sql.append("SELECT s.shipment_id, s.purchase_order_id, s.warehouse_id, w.warehouse_name, ");
            sql.append("s.shipment_type, s.status, s.tracking_number, s.shipped_date, s.delivered_date, ");
            sql.append("s.created_by, cu.name AS creator_name, s.created_at, ");
            sql.append("po.supplier_id, sup.supplier_name");
            if (hasExpected) sql.append(", s.expected_date");
            if (hasReceivedDate) sql.append(", s.received_date");
            if (hasCarrier) sql.append(", s.carrier");
            if (hasAssignedTo) sql.append(", s.assigned_to, au.name AS assigned_name");
            if (hasNotes) sql.append(", s.notes");

            sql.append(" FROM shipments s ");
            sql.append("LEFT JOIN warehouses w ON s.warehouse_id = w.warehouse_id ");
            sql.append("LEFT JOIN users cu ON s.created_by = cu.user_id ");
            sql.append("LEFT JOIN purchase_orders po ON s.purchase_order_id = po.purchase_order_id ");
            sql.append("LEFT JOIN suppliers sup ON po.supplier_id = sup.supplier_id ");
            if (hasAssignedTo) {
                sql.append("LEFT JOIN users au ON s.assigned_to = au.user_id ");
            }
            sql.append("WHERE 1=1 ");

            List<Object> params = new ArrayList<>();
            if (warehouseId != null && warehouseId > 0) {
                sql.append("AND s.warehouse_id = ? ");
                params.add(warehouseId);
            }
            if (shipmentType != null && !shipmentType.isBlank() && !"ALL".equalsIgnoreCase(shipmentType)) {
                sql.append("AND s.shipment_type = ? ");
                params.add(shipmentType.trim().toUpperCase());
            }
            if (supplierId != null && supplierId > 0) {
                sql.append("AND po.supplier_id = ? ");
                params.add(supplierId);
            }
            if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
                sql.append("AND s.status = ? ");
                params.add(status.trim().toUpperCase());
            }
            if (expectedDate != null) {
                if (hasExpected) {
                    sql.append("AND COALESCE(s.expected_date, s.delivered_date) = ? ");
                } else {
                    sql.append("AND s.delivered_date = ? ");
                }
                params.add(expectedDate);
            }
            if (delayedOnly) {
                String dateExpr = hasExpected ? "COALESCE(s.expected_date, s.delivered_date)" : "s.delivered_date";
                sql.append("AND s.status NOT IN ('RECEIVED', 'DELIVERED', 'PUTAWAY', 'DISPATCHED', 'CANCELLED') ");
                sql.append("AND ((").append(dateExpr).append(" IS NOT NULL AND ").append(dateExpr).append(" < CURDATE()) ");
                sql.append("OR (").append(dateExpr).append(" IS NULL AND s.shipped_date IS NOT NULL AND DATEDIFF(CURDATE(), s.shipped_date) > 7)) ");
            }

            sql.append("ORDER BY s.shipment_id DESC");

            try (PreparedStatement statement = connection.prepareStatement(sql.toString())) {
                for (int i = 0; i < params.size(); i++) {
                    statement.setObject(i + 1, params.get(i));
                }
                try (ResultSet rs = statement.executeQuery()) {
                    while (rs.next()) {
                        Shipment s = new Shipment();
                        s.setShipmentId(rs.getInt("shipment_id"));
                        s.setPurchaseOrderId(rs.getObject("purchase_order_id", Integer.class));
                        if (s.getPurchaseOrderId() != null) {
                            s.setPoNumber(String.format("PO-%05d", s.getPurchaseOrderId()));
                        }
                        s.setWarehouseId(rs.getInt("warehouse_id"));
                        s.setWarehouseName(rs.getString("warehouse_name"));
                        s.setShipmentType(rs.getString("shipment_type"));
                        s.setStatus(rs.getString("status"));
                        s.setTrackingNumber(rs.getString("tracking_number"));
                        s.setShippedDate(rs.getDate("shipped_date"));
                        s.setDeliveredDate(rs.getDate("delivered_date"));
                        s.setCreatedBy(rs.getInt("created_by"));
                        s.setCreatorName(rs.getString("creator_name"));
                        s.setCreatedAt(rs.getTimestamp("created_at"));
                        s.setSupplierId(rs.getObject("supplier_id", Integer.class));
                        s.setSupplierName(rs.getString("supplier_name"));

                        if (hasExpected) s.setExpectedDate(rs.getDate("expected_date"));
                        if (hasReceivedDate) s.setReceivedDate(rs.getDate("received_date"));
                        if (hasCarrier) s.setCarrier(rs.getString("carrier"));
                        if (hasAssignedTo) {
                            s.setAssignedTo(rs.getObject("assigned_to", Integer.class));
                            s.setAssignedToName(rs.getString("assigned_name"));
                        }
                        if (hasNotes) s.setNotes(rs.getString("notes"));

                        s.setDelayed(computeDelayed(s));
                        shipments.add(s);
                    }
                }
            }
        }
        return shipments;
    }

    public List<ShipmentItem> getShipmentItems(int shipmentId) throws SQLException {
    List<ShipmentItem> items = new ArrayList<>();

    if (shipmentId <= 0) {
        return items;
    }

    String sql =
            "SELECT si.shipment_item_id, si.shipment_id, " +
            "si.purchase_order_item_id, si.product_id, " +
            "p.product_name, p.sku, si.expected_quantity, si.created_at, " +
            "COALESCE(inspected.good_quantity, 0) AS inspected_good_quantity, " +
            "COALESCE(inspected.damaged_quantity, 0) AS inspected_damaged_quantity, " +
            "COALESCE(inspected.missing_quantity, 0) AS inspected_missing_quantity " +
            "FROM shipment_items si " +
            "JOIN products p ON p.product_id = si.product_id " +
            "LEFT JOIN (" +
            "    SELECT shipment_item_id, " +
            "           SUM(good_quantity) AS good_quantity, " +
            "           SUM(damaged_quantity) AS damaged_quantity, " +
            "           SUM(missing_quantity) AS missing_quantity " +
            "    FROM shipment_item_inspections " +
            "    GROUP BY shipment_item_id" +
            ") inspected ON inspected.shipment_item_id = si.shipment_item_id " +
            "WHERE si.shipment_id = ? " +
            "ORDER BY si.shipment_item_id";

    try (Connection connection = DBConnection.getConnection();
         PreparedStatement stmt = connection.prepareStatement(sql)) {

        stmt.setInt(1, shipmentId);

        try (ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                ShipmentItem item = new ShipmentItem();

                item.setShipmentItemId(rs.getInt("shipment_item_id"));
                item.setShipmentId(rs.getInt("shipment_id"));
                item.setPurchaseOrderItemId(
                        rs.getObject("purchase_order_item_id", Integer.class)
                );
                item.setProductId(rs.getInt("product_id"));
                item.setProductName(rs.getString("product_name"));
                item.setSku(rs.getString("sku"));
                item.setExpectedQuantity(rs.getInt("expected_quantity"));
                item.setCreatedAt(rs.getTimestamp("created_at"));

                item.setInspectedGoodQuantity(
                        rs.getInt("inspected_good_quantity")
                );
                item.setInspectedDamagedQuantity(
                        rs.getInt("inspected_damaged_quantity")
                );
                item.setInspectedMissingQuantity(
                        rs.getInt("inspected_missing_quantity")
                );

                items.add(item);
            }
        }
    }

    return items;
}

    public boolean updateShipmentStatus(
            int shipmentId,
            String expectedCurrentStatus,
            String shipmentType,
            String newStatus,
            Integer assignedTo) throws SQLException {

        if (shipmentId <= 0 || expectedCurrentStatus == null
                || shipmentType == null || newStatus == null) {
            return false;
        }

        String expected = expectedCurrentStatus.trim().toUpperCase();
        String type = shipmentType.trim().toUpperCase();
        String target = newStatus.trim().toUpperCase();

        if (!"INBOUND".equals(type) && !"OUTBOUND".equals(type)) {
            return false;
        }

        boolean validTransition = false;

        if ("INBOUND".equals(type)) {
            validTransition =
                    (("EXPECTED".equals(expected) || "CREATED".equals(expected))
                            && "IN_TRANSIT".equals(target))
                    || ("IN_TRANSIT".equals(expected) && "ARRIVED".equals(target))
                    || (("EXPECTED".equals(expected) || "CREATED".equals(expected)
                            || "IN_TRANSIT".equals(expected) || "ARRIVED".equals(expected))
                            && "CANCELLED".equals(target));
        } else {
            validTransition =
                    (("ORDER_ALLOCATED".equals(expected) || "CREATED".equals(expected))
                            && "PICKING".equals(target))
                    || ("PICKING".equals(expected) && "PACKING".equals(target))
                    || ("PACKING".equals(expected) && "READY_FOR_DISPATCH".equals(target))
                    || ("READY_FOR_DISPATCH".equals(expected) && "DISPATCHED".equals(target))
                    || ("DISPATCHED".equals(expected) && "DELIVERED".equals(target))
                    || (("ORDER_ALLOCATED".equals(expected) || "CREATED".equals(expected)
                            || "PICKING".equals(expected) || "PACKING".equals(expected)
                            || "READY_FOR_DISPATCH".equals(expected))
                            && "CANCELLED".equals(target));
        }

        if (!validTransition) {
            return false;
        }

        try (Connection connection = DBConnection.getConnection()) {
            boolean hasAssignedTo =
                    SchemaSupport.hasColumn(connection, "shipments", "assigned_to");

            StringBuilder sql = new StringBuilder("UPDATE shipments SET status = ?");

            if (hasAssignedTo && assignedTo != null && assignedTo > 0) {
                sql.append(", assigned_to = ?");
            }

            if ("DELIVERED".equals(target)) {
                sql.append(", delivered_date = COALESCE(delivered_date, CURDATE())");
            }

            sql.append(" WHERE shipment_id = ? AND shipment_type = ? AND status = ?");

            if ("CANCELLED".equals(target)) {
                sql.append(" AND status NOT IN ('RECEIVED', 'PUTAWAY', 'DELIVERED', 'CANCELLED')");
            }

            try (PreparedStatement stmt = connection.prepareStatement(sql.toString())) {
                int idx = 1;
                stmt.setString(idx++, target);

                if (hasAssignedTo && assignedTo != null && assignedTo > 0) {
                    stmt.setInt(idx++, assignedTo);
                }

                stmt.setInt(idx++, shipmentId);
                stmt.setString(idx++, type);
                stmt.setString(idx, expected);

                return stmt.executeUpdate() == 1;
            }
        }
    }

    public boolean assignStaff(int shipmentId, int userId) throws SQLException {
        try (Connection connection = DBConnection.getConnection()) {
            if (!SchemaSupport.hasColumn(connection, "shipments", "assigned_to")) {
                return false;
            }
            try (PreparedStatement stmt = connection.prepareStatement(
                    "UPDATE shipments SET assigned_to = ? WHERE shipment_id = ?")) {
                stmt.setInt(1, userId);
                stmt.setInt(2, shipmentId);
                return stmt.executeUpdate() > 0;
            }
        }
    }

    private boolean computeDelayed(Shipment s) {
        String st = s.getStatus();
        if ("RECEIVED".equals(st) || "DELIVERED".equals(st) || "PUTAWAY".equals(st)
                || "DISPATCHED".equals(st) || "CANCELLED".equals(st)) {
            return false;
        }
        Date due = s.getExpectedDate() != null ? s.getExpectedDate() : s.getDeliveredDate();
        if (due != null) {
            return due.toLocalDate().isBefore(LocalDate.now());
        }
        if (s.getShippedDate() != null) {
            return s.getShippedDate().toLocalDate().plusDays(7).isBefore(LocalDate.now());
        }
        return false;
    }

    private String resolveSchemaSafeStatus(Connection conn, String targetStatus) {
        if (targetStatus == null) return "CREATED";
        String upper = targetStatus.trim().toUpperCase();
        try (PreparedStatement stmt = conn.prepareStatement(
                "SELECT COLUMN_TYPE FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'shipments' AND column_name = 'status'");
             ResultSet rs = stmt.executeQuery()) {
            if (rs.next()) {
                String colType = rs.getString(1);
                if (colType != null && (colType.contains("'" + upper + "'") || colType.toLowerCase().contains("varchar"))) {
                    return upper;
                }
            }
        } catch (Exception ignored) {
        }

        // Fallback mapping to pre-003 enum ('CREATED','IN_TRANSIT','DELIVERED','CANCELLED')
        switch (upper) {
            case "EXPECTED":
            case "ORDER_ALLOCATED":
                return "CREATED";
            case "ARRIVED":
            case "RECEIVING":
            case "PARTIALLY_RECEIVED":
            case "PICKING":
            case "PACKING":
            case "READY_FOR_DISPATCH":
                return "IN_TRANSIT";
            case "RECEIVED":
            case "PUTAWAY":
            case "DISPATCHED":
                return "DELIVERED";
            default:
                return upper;
        }
    }

public boolean completePutaway(int shipmentId, int warehouseId) throws SQLException {
    if (shipmentId <= 0 || warehouseId <= 0) {
        return false;
    }

    try (Connection conn = DBConnection.getConnection()) {
        conn.setAutoCommit(false);

        try {
            // Lock and validate the inbound shipment.
            String shipmentSql =
                    "SELECT shipment_type, status FROM shipments " +
                    "WHERE shipment_id = ? AND warehouse_id = ? FOR UPDATE";

            try (PreparedStatement stmt = conn.prepareStatement(shipmentSql)) {
                stmt.setInt(1, shipmentId);
                stmt.setInt(2, warehouseId);

                try (ResultSet rs = stmt.executeQuery()) {
                    if (!rs.next()
                            || !"INBOUND".equals(rs.getString("shipment_type"))
                            || !"RECEIVED".equals(rs.getString("status"))) {
                        conn.rollback();
                        return false;
                    }
                }
            }

            // Every shipment item must have an inspection.
            String itemsSql =
                    "SELECT si.shipment_item_id, si.product_id, " +
                    "ins.good_quantity " +
                    "FROM shipment_items si " +
                    "LEFT JOIN shipment_item_inspections ins " +
                    "ON ins.shipment_item_id = si.shipment_item_id " +
                    "WHERE si.shipment_id = ? " +
                    "ORDER BY si.shipment_item_id FOR UPDATE";

            int itemCount = 0;

            try (PreparedStatement stmt = conn.prepareStatement(itemsSql)) {
                stmt.setInt(1, shipmentId);

                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        itemCount++;

                        int goodQty = rs.getInt("good_quantity");

                        if (rs.wasNull() || goodQty < 0) {
                            conn.rollback();
                            return false;
                        }

                        if (goodQty == 0) {
                            continue;
                        }

                        int productId = rs.getInt("product_id");

                        // Deduct only pending putaway stock.
                        String inventorySql =
                                "UPDATE inventory " +
                                "SET putaway_pending_quantity = " +
                                "putaway_pending_quantity - ? " +
                                "WHERE product_id = ? " +
                                "AND warehouse_id = ? " +
                                "AND putaway_pending_quantity >= ?";

                        try (PreparedStatement update =
                                     conn.prepareStatement(inventorySql)) {
                            update.setInt(1, goodQty);
                            update.setInt(2, productId);
                            update.setInt(3, warehouseId);
                            update.setInt(4, goodQty);

                            if (update.executeUpdate() != 1) {
                                conn.rollback();
                                return false;
                            }
                        }
                    }
                }
            }

            if (itemCount == 0) {
                conn.rollback();
                return false;
            }

            // Change shipment status only after all deductions succeed.
            String updateShipment =
                    "UPDATE shipments SET status = 'PUTAWAY' " +
                    "WHERE shipment_id = ? AND warehouse_id = ? " +
                    "AND shipment_type = 'INBOUND' AND status = 'RECEIVED'";

            try (PreparedStatement stmt =
                         conn.prepareStatement(updateShipment)) {
                stmt.setInt(1, shipmentId);
                stmt.setInt(2, warehouseId);

                if (stmt.executeUpdate() != 1) {
                    conn.rollback();
                    return false;
                }
            }

            conn.commit();
            return true;

        } catch (Exception e) {
            conn.rollback();

            if (e instanceof SQLException) {
                throw (SQLException) e;
            }

            throw new SQLException("Putaway completion failed.", e);

        } finally {
            conn.setAutoCommit(true);
        }
    }
}

}
