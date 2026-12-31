package com.inventory.dao;

import com.inventory.model.AuditLog;
import com.inventory.util.DBConnection;
import com.inventory.util.SchemaSupport;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * Append-only Audit Log DAO. Never exposes update or delete operations.
 */
public class AuditLogDAO {

    public List<AuditLog> getAllAuditLogs(int limit) {
        return searchAuditLogs(null, null, null, null, null, null, null, null, limit);
    }

    public List<AuditLog> searchAuditLogs(Integer userId, String action, String module, Integer warehouseId,
                                          Date fromDate, Date toDate, String reference, String severity, int limit) {
        List<AuditLog> logs = new ArrayList<>();

        try (Connection connection = DBConnection.getConnection()) {
            boolean hasModule = SchemaSupport.hasColumn(connection, "audit_logs", "module");
            boolean hasWh = SchemaSupport.hasColumn(connection, "audit_logs", "warehouse_id");
            boolean hasSev = SchemaSupport.hasColumn(connection, "audit_logs", "severity");
            boolean hasPrev = SchemaSupport.hasColumn(connection, "audit_logs", "previous_value");
            boolean hasNew = SchemaSupport.hasColumn(connection, "audit_logs", "new_value");

            StringBuilder sql = new StringBuilder();
            sql.append("SELECT al.log_id, al.user_id, al.user_name, al.action, al.entity_type, al.entity_id, al.description, al.created_at");
            if (hasModule) sql.append(", al.module");
            if (hasWh) sql.append(", al.warehouse_id, w.warehouse_name");
            if (hasSev) sql.append(", al.severity");
            if (hasPrev) sql.append(", al.previous_value");
            if (hasNew) sql.append(", al.new_value");
            sql.append(" FROM audit_logs al ");
            if (hasWh) {
                sql.append("LEFT JOIN warehouses w ON al.warehouse_id = w.warehouse_id ");
            }
            sql.append("WHERE 1=1 ");

            List<Object> params = new ArrayList<>();
            if (userId != null && userId > 0) {
                sql.append("AND al.user_id = ? ");
                params.add(userId);
            }
            if (action != null && !action.isBlank() && !"ALL".equalsIgnoreCase(action)) {
                sql.append("AND al.action LIKE ? ");
                params.add("%" + action.trim().toUpperCase() + "%");
            }
            if (module != null && !module.isBlank() && !"ALL".equalsIgnoreCase(module)) {
                if (hasModule) {
                    sql.append("AND COALESCE(al.module, al.entity_type) = ? ");
                } else {
                    sql.append("AND al.entity_type = ? ");
                }
                params.add(module.trim().toUpperCase());
            }
            if (warehouseId != null && warehouseId > 0 && hasWh) {
                sql.append("AND al.warehouse_id = ? ");
                params.add(warehouseId);
            }
            if (fromDate != null) {
                sql.append("AND DATE(al.created_at) >= ? ");
                params.add(fromDate);
            }
            if (toDate != null) {
                sql.append("AND DATE(al.created_at) <= ? ");
                params.add(toDate);
            }
            if (reference != null && !reference.isBlank()) {
                sql.append("AND (CAST(al.entity_id AS CHAR) LIKE ? OR al.description LIKE ? OR al.user_name LIKE ?) ");
                String pat = "%" + reference.trim() + "%";
                params.add(pat);
                params.add(pat);
                params.add(pat);
            }
            if (severity != null && !severity.isBlank() && !"ALL".equalsIgnoreCase(severity) && hasSev) {
                sql.append("AND al.severity = ? ");
                params.add(severity.trim().toUpperCase());
            }

            sql.append("ORDER BY al.log_id DESC LIMIT ?");
            params.add(limit > 0 ? Math.min(limit, 500) : 150);

            try (PreparedStatement statement = connection.prepareStatement(sql.toString())) {
                for (int i = 0; i < params.size(); i++) {
                    statement.setObject(i + 1, params.get(i));
                }
                try (ResultSet rs = statement.executeQuery()) {
                    while (rs.next()) {
                        AuditLog log = new AuditLog();
                        log.setLogId(rs.getInt("log_id"));
                        log.setUserId(rs.getObject("user_id", Integer.class));
                        log.setUserName(rs.getString("user_name"));
                        log.setAction(rs.getString("action"));
                        log.setEntityType(rs.getString("entity_type"));
                        log.setEntityId(rs.getObject("entity_id", Integer.class));
                        log.setDescription(rs.getString("description"));
                        if (rs.getTimestamp("created_at") != null) {
                            log.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                        }
                        if (hasModule) {
                            String mod = rs.getString("module");
                            log.setModule(mod != null ? mod : log.getEntityType());
                        } else {
                            log.setModule(log.getEntityType());
                        }
                        if (hasWh) {
                            log.setWarehouseId(rs.getObject("warehouse_id", Integer.class));
                            log.setWarehouseName(rs.getString("warehouse_name"));
                        }
                        if (hasSev) {
                            String sev = rs.getString("severity");
                            log.setSeverity(sev != null ? sev : "INFO");
                        }
                        if (hasPrev) log.setPreviousValue(rs.getString("previous_value"));
                        if (hasNew) log.setNewValue(rs.getString("new_value"));
                        logs.add(log);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return logs;
    }

    public boolean log(Integer userId, String userName, String action, String entityType, Integer entityId, String description) {
        return logExtended(userId, userName, action, entityType, entityType, entityId, null, "INFO", null, null, description);
    }

    public boolean logExtended(Integer userId, String userName, String action, String module, String entityType,
                               Integer entityId, Integer warehouseId, String severity,
                               String previousValue, String newValue, String description) {
        try (Connection connection = DBConnection.getConnection()) {
            boolean hasModule = SchemaSupport.hasColumn(connection, "audit_logs", "module");
            boolean hasWh = SchemaSupport.hasColumn(connection, "audit_logs", "warehouse_id");
            boolean hasSev = SchemaSupport.hasColumn(connection, "audit_logs", "severity");
            boolean hasPrev = SchemaSupport.hasColumn(connection, "audit_logs", "previous_value");
            boolean hasNew = SchemaSupport.hasColumn(connection, "audit_logs", "new_value");

            StringBuilder cols = new StringBuilder("user_id, user_name, action, entity_type, entity_id, description");
            StringBuilder vals = new StringBuilder("?, ?, ?, ?, ?, ?");
            if (hasModule) { cols.append(", module"); vals.append(", ?"); }
            if (hasWh) { cols.append(", warehouse_id"); vals.append(", ?"); }
            if (hasSev) { cols.append(", severity"); vals.append(", ?"); }
            if (hasPrev) { cols.append(", previous_value"); vals.append(", ?"); }
            if (hasNew) { cols.append(", new_value"); vals.append(", ?"); }

            String sql = "INSERT INTO audit_logs (" + cols + ") VALUES (" + vals + ")";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                int idx = 1;
                if (userId != null && userId > 0) statement.setInt(idx++, userId);
                else statement.setNull(idx++, Types.INTEGER);

                statement.setString(idx++, userName != null ? userName : "SYSTEM");
                statement.setString(idx++, action);
                statement.setString(idx++, entityType);

                if (entityId != null) statement.setInt(idx++, entityId);
                else statement.setNull(idx++, Types.INTEGER);

                statement.setString(idx++, description);

                if (hasModule) statement.setString(idx++, module != null ? module : entityType);
                if (hasWh) {
                    if (warehouseId != null && warehouseId > 0) statement.setInt(idx++, warehouseId);
                    else statement.setNull(idx++, Types.INTEGER);
                }
                if (hasSev) statement.setString(idx++, severity != null ? severity : "INFO");
                if (hasPrev) statement.setString(idx++, previousValue);
                if (hasNew) statement.setString(idx, newValue);

                return statement.executeUpdate() > 0;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
}
