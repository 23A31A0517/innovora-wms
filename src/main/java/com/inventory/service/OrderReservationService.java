package com.inventory.service;

import com.inventory.dao.OrderReservationDAO;
import com.inventory.model.OrderReservation;
import com.inventory.model.OrderReservationItem;

import java.util.List;

public class OrderReservationService {

    private final OrderReservationDAO orderReservationDAO;

    public OrderReservationService() {
        this.orderReservationDAO = new OrderReservationDAO();
    }

    public OrderReservationService(OrderReservationDAO orderReservationDAO) {
        this.orderReservationDAO = orderReservationDAO;
    }

    public List<OrderReservation> getAllReservations(Integer warehouseId) {
        return orderReservationDAO.getAllReservations(warehouseId);
    }

    public OrderReservation findByOrderReference(String orderReference) {
        return orderReservationDAO.findByOrderReference(orderReference);
    }

    public boolean createReservation(String orderReference, int warehouseId, List<OrderReservationItem> items, String notes, int performedBy) {
        return orderReservationDAO.createReservation(orderReference, warehouseId, items, notes, performedBy);
    }

    public boolean dispatchReservation(String orderReference, int performedBy) {
        return orderReservationDAO.dispatchReservation(orderReference, performedBy);
    }

    public boolean cancelReservation(String orderReference, int performedBy) {
        return orderReservationDAO.cancelReservation(orderReference, performedBy);
    }

    public boolean recordPosSale(String receiptNumber, int warehouseId, int productId, int quantity, int performedBy) {
        return orderReservationDAO.recordPosSale(receiptNumber, warehouseId, productId, quantity, performedBy);
    }
}
