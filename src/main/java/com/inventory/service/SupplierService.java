
package com.inventory.service;

import com.inventory.dao.SupplierDAO;
import com.inventory.model.PurchaseOrder;
import com.inventory.model.Supplier;

import java.util.List;
import java.util.Map;

public class SupplierService {

    private final SupplierDAO supplierDAO;

    public SupplierService() {
        this.supplierDAO = new SupplierDAO();
    }

    public SupplierService(SupplierDAO supplierDAO) {
        this.supplierDAO = supplierDAO;
    }

    public List<Supplier> getAllSuppliers() {
        return supplierDAO.getAllSuppliers();
    }

    public Supplier getSupplierById(int supplierId) {
        return supplierDAO.getSupplierById(supplierId);
    }

    public List<PurchaseOrder> getSupplierPurchaseHistory(
            int supplierId,
            Integer warehouseId) {
        return supplierDAO.getSupplierPurchaseHistory(supplierId, warehouseId);
    }

    public List<Map<String, Object>> getSuppliedProducts(int supplierId) {
        return supplierDAO.getSuppliedProducts(supplierId);
    }

    public SupplierDAO.InsertResult addSupplier(Supplier supplier) {

        if (supplier == null
                || supplier.getSupplierName() == null
                || supplier.getSupplierName().trim().isEmpty()) {
            return SupplierDAO.InsertResult.INVALID_INPUT;
        }

        supplier.setSupplierName(supplier.getSupplierName().trim());

        String supplierCode = supplier.getSupplierCode();

        if (supplierCode != null) {
            supplierCode = supplierCode.trim();

            if (supplierCode.isEmpty()) {
                supplierCode = null;
            } else if (supplierCode.length() > 40) {
                return SupplierDAO.InsertResult.INVALID_INPUT;
            }

            supplier.setSupplierCode(supplierCode);
        }

        return supplierDAO.insertSupplier(supplier);
    }
}
