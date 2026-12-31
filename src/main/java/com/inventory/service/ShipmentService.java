package com.inventory.service;

import com.inventory.dao.ShipmentDAO;
import com.inventory.model.Shipment;
import com.inventory.model.PurchaseOrderItem;
import com.inventory.model.ShipmentItem;
import java.sql.Date;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ShipmentService {

    private static final Set<String> VALID_STATUSES = new HashSet<>(Arrays.asList(
            "CREATED", "EXPECTED", "IN_TRANSIT", "ARRIVED", "RECEIVING",
            "PARTIALLY_RECEIVED", "RECEIVED", "PUTAWAY",
            "ORDER_ALLOCATED", "PICKING", "PACKING", "READY_FOR_DISPATCH",
            "DISPATCHED", "DELIVERED", "CANCELLED"
    ));

    private final ShipmentDAO shipmentDAO;

    public ShipmentService() {
        this.shipmentDAO = new ShipmentDAO();
    }

    public ShipmentService(ShipmentDAO shipmentDAO) {
        this.shipmentDAO = shipmentDAO;
    }

    public void createShipment(Shipment shipment) throws SQLException {
        if (shipment == null) {
            throw new IllegalArgumentException("Shipment cannot be null");
        }
        if (shipment.getWarehouseId() <= 0) {
            throw new IllegalArgumentException("Warehouse ID must be greater than 0");
        }
        if (shipment.getCreatedBy() <= 0) {
            throw new IllegalArgumentException("Created By must be greater than 0");
        }
        if (shipment.getShipmentType() == null || shipment.getShipmentType().isBlank()) {
            throw new IllegalArgumentException("Shipment type is required");
        }
        String type = shipment.getShipmentType().trim().toUpperCase();
        if (!"INBOUND".equals(type) && !"OUTBOUND".equals(type)) {
            throw new IllegalArgumentException("Invalid shipment type");
        }
        shipment.setShipmentType(type);

        if (shipment.getStatus() == null || shipment.getStatus().isBlank()) {
            shipment.setStatus("INBOUND".equals(type) ? "EXPECTED" : "ORDER_ALLOCATED");
        }
        if (!VALID_STATUSES.contains(shipment.getStatus())) {
            throw new IllegalArgumentException("Invalid shipment status");
        }

        if ("INBOUND".equals(type)) {
            throw new IllegalArgumentException(
                    "Inbound shipments must be created with shipment item lines."
            );
        }

        shipmentDAO.createShipment(shipment);
    }

    public int createInboundShipment(Shipment shipment) throws SQLException {
        if (shipment == null) {
            throw new IllegalArgumentException("Shipment cannot be null.");
        }

        if (shipment.getShipmentType() == null
                || !"INBOUND".equalsIgnoreCase(shipment.getShipmentType().trim())) {
            throw new IllegalArgumentException("Only inbound shipments can use this method.");
        }

        if (shipment.getWarehouseId() <= 0 || shipment.getCreatedBy() <= 0) {
            throw new IllegalArgumentException("Valid warehouse and creator are required.");
        }

        if (shipment.getItems() == null || shipment.getItems().isEmpty()) {
            throw new IllegalArgumentException("At least one inbound shipment item is required.");
        }

        shipment.setShipmentType("INBOUND");
        shipment.setStatus("EXPECTED");

        return shipmentDAO.createInboundShipment(shipment);
    }

    public List<PurchaseOrderItem> getAllocatablePurchaseOrderItems(
            int purchaseOrderId, int warehouseId) throws SQLException {

        if (purchaseOrderId <= 0 || warehouseId <= 0) {
            throw new IllegalArgumentException("Valid purchase order and warehouse IDs are required.");
        }

        return shipmentDAO.getAllocatablePurchaseOrderItems(purchaseOrderId, warehouseId);
    }

    public List<Shipment> getAllShipments() throws SQLException {
        return shipmentDAO.getAllShipments();
    }

    public List<Shipment> findShipments(Integer warehouseId, String shipmentType, Integer supplierId,
                                        String status, Date expectedDate, boolean delayedOnly) throws SQLException {
        return shipmentDAO.findShipments(warehouseId, shipmentType, supplierId, status, expectedDate, delayedOnly);
    }

    public Shipment getShipmentById(int shipmentId) throws SQLException {
        return shipmentDAO.getShipmentById(shipmentId);
    }
    public List<ShipmentItem> getShipmentItems(int shipmentId) throws SQLException {
    if (shipmentId <= 0) {
        throw new IllegalArgumentException("Valid shipment ID is required.");
    }

    return shipmentDAO.getShipmentItems(shipmentId);
}

    public boolean transitionStatus(int shipmentId, String targetStatus, Integer assignedTo)
            throws SQLException {

        if (shipmentId <= 0 || targetStatus == null) {
            return false;
        }

        String target = targetStatus.trim().toUpperCase();
        if (!VALID_STATUSES.contains(target)) {
            return false;
        }

        Shipment existing = shipmentDAO.getShipmentById(shipmentId);
        if (existing == null || existing.getStatus() == null
                || existing.getShipmentType() == null) {
            return false;
        }

        String current = existing.getStatus().trim().toUpperCase();
        String type = existing.getShipmentType().trim().toUpperCase();

        if ("CANCELLED".equals(current) || "DELIVERED".equals(current)
                || "PUTAWAY".equals(current) || "RECEIVED".equals(current)) {
            return false;
        }

        if ("CANCELLED".equals(target)) {
            return shipmentDAO.updateShipmentStatus(
                    shipmentId, current, type, target, assignedTo);
        }

        boolean allowed = false;

        if ("INBOUND".equals(type)) {
            allowed = ("EXPECTED".equals(current) || "CREATED".equals(current))
                    && "IN_TRANSIT".equals(target);

            allowed = allowed || ("IN_TRANSIT".equals(current)
                    && "ARRIVED".equals(target));

        } else if ("OUTBOUND".equals(type)) {
            allowed = ("ORDER_ALLOCATED".equals(current) || "CREATED".equals(current))
                    && "PICKING".equals(target);

            allowed = allowed || ("PICKING".equals(current)
                    && "PACKING".equals(target));

            allowed = allowed || ("PACKING".equals(current)
                    && "READY_FOR_DISPATCH".equals(target));

            allowed = allowed || ("READY_FOR_DISPATCH".equals(current)
                    && "DISPATCHED".equals(target));

            allowed = allowed || ("DISPATCHED".equals(current)
                    && "DELIVERED".equals(target));
        }

        if (!allowed) {
            return false;
        }

        return shipmentDAO.updateShipmentStatus(
                shipmentId, current, type, target, assignedTo);
    }

    public boolean assignStaff(int shipmentId, int userId) throws SQLException {
        if (shipmentId <= 0 || userId <= 0) return false;
        return shipmentDAO.assignStaff(shipmentId, userId);
    }
    public boolean completePutaway(int shipmentId, int warehouseId) throws SQLException {
    if (shipmentId <= 0 || warehouseId <= 0) {
        return false;
    }

    return shipmentDAO.completePutaway(shipmentId, warehouseId);
}
}


