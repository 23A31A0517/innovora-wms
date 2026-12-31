package com.inventory.util;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Runtime schema capability detector so DAOs safely adapt whether incremental
 * migration 003_wms_modernization.sql has been applied or only 001/002 exist.
 */
public final class SchemaSupport {

    private static final Map<String, Boolean> TABLE_CACHE = new ConcurrentHashMap<>();
    private static final Map<String, Boolean> COLUMN_CACHE = new ConcurrentHashMap<>();

    private SchemaSupport() {
    }

    public static boolean hasTable(Connection conn, String tableName) {
        if (conn == null || tableName == null) return false;
        String key = tableName.toLowerCase();
        return TABLE_CACHE.computeIfAbsent(key, k -> {
            try {
                DatabaseMetaData meta = conn.getMetaData();
                String catalog = conn.getCatalog();
                try (ResultSet rs = meta.getTables(catalog, null, k, new String[]{"TABLE"})) {
                    if (rs.next()) return true;
                }
                try (ResultSet rs = meta.getTables(catalog, null, k.toUpperCase(), new String[]{"TABLE"})) {
                    return rs.next();
                }
            } catch (Exception e) {
                return false;
            }
        });
    }

    public static boolean hasColumn(Connection conn, String tableName, String columnName) {
        if (conn == null || tableName == null || columnName == null) return false;
        String key = tableName.toLowerCase() + "." + columnName.toLowerCase();
        return COLUMN_CACHE.computeIfAbsent(key, k -> {
            try {
                DatabaseMetaData meta = conn.getMetaData();
                String catalog = conn.getCatalog();
                try (ResultSet rs = meta.getColumns(catalog, null, tableName.toLowerCase(), columnName.toLowerCase())) {
                    if (rs.next()) return true;
                }
                try (ResultSet rs = meta.getColumns(catalog, null, tableName.toUpperCase(), columnName.toUpperCase())) {
                    return rs.next();
                }
            } catch (Exception e) {
                return false;
            }
        });
    }

    public static void clearCache() {
        TABLE_CACHE.clear();
        COLUMN_CACHE.clear();
    }
}
