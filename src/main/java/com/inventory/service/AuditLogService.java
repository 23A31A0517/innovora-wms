package com.inventory.service;

import com.inventory.dao.AuditLogDAO;
import com.inventory.model.AuditLog;

import java.sql.Date;
import java.util.List;

public class AuditLogService {

    private final AuditLogDAO auditLogDAO;

    public AuditLogService() {
        this.auditLogDAO = new AuditLogDAO();
    }

    public AuditLogService(AuditLogDAO auditLogDAO) {
        this.auditLogDAO = auditLogDAO;
    }

    public List<AuditLog> getAllAuditLogs(int limit) {
        return auditLogDAO.getAllAuditLogs(limit);
    }

    public List<AuditLog> searchAuditLogs(Integer userId, String action, String module, Integer warehouseId,
                                          Date fromDate, Date toDate, String reference, String severity, int limit) {
        return auditLogDAO.searchAuditLogs(userId, action, module, warehouseId, fromDate, toDate, reference, severity, limit);
    }

    public boolean log(Integer userId, String userName, String action, String entityType, Integer entityId, String description) {
        return auditLogDAO.log(userId, userName, action, entityType, entityId, description);
    }

    public boolean logExtended(Integer userId, String userName, String action, String module, String entityType,
                               Integer entityId, Integer warehouseId, String severity,
                               String previousValue, String newValue, String description) {
        return auditLogDAO.logExtended(userId, userName, action, module, entityType, entityId,
                warehouseId, severity, previousValue, newValue, description);
    }
}
