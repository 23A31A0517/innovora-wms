package com.inventory.service;

import com.inventory.dao.TransferDAO;
import com.inventory.model.Transfer;

import java.util.List;

public class TransferService {

    private final TransferDAO transferDAO;

    public TransferService() {
        this.transferDAO = new TransferDAO();
    }

    public TransferService(TransferDAO transferDAO) {
        this.transferDAO = transferDAO;
    }

    public List<Transfer> getAllTransfers() {
        return transferDAO.getAllTransfers(null);
    }

    public List<Transfer> getAllTransfers(Integer warehouseId) {
        return transferDAO.getAllTransfers(warehouseId);
    }

    public Transfer getTransferById(int transferId) {
        return transferDAO.getTransferById(transferId);
    }

    public boolean createTransfer(int productId, int sourceWarehouseId, int destinationWarehouseId, int quantity, int transferredBy, String trackingId) {
        return transferDAO.createTransfer(productId, sourceWarehouseId, destinationWarehouseId, quantity, transferredBy, trackingId);
    }

    public boolean approveTransfer(int transferId, int approvedBy) {
        return transferDAO.approveTransfer(transferId, approvedBy);
    }

    public boolean dispatchTransfer(int transferId, int dispatchedBy) {
        return transferDAO.dispatchTransfer(transferId, dispatchedBy);
    }

    public boolean receiveTransfer(int transferId, int receivedBy) {
        return transferDAO.receiveTransfer(transferId, receivedBy);
    }

    public boolean cancelTransfer(int transferId, int cancelledBy) {
        return transferDAO.cancelTransfer(transferId, cancelledBy);
    }
}
