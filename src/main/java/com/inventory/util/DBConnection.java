
package com.inventory.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Centralized database connectivity for Innovora WMS.
 * Credentials must be supplied through environment variables
 * or JVM system properties. No default database credentials.
 */
public final class DBConnection {

    private static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/inventory_warehouse"
            + "?useSSL=false"
            + "&allowPublicKeyRetrieval=true"
            + "&serverTimezone=UTC";

    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new ExceptionInInitializerError(
                    "MySQL JDBC Driver not found in classpath: " + e.getMessage()
            );
        }
    }

    private DBConnection() {
        // Utility class
    }

    public static Connection getConnection() throws SQLException {

        String url = getConfig("DB_URL", "db.url", DEFAULT_URL);
        String user = getConfig("DB_USER", "db.user", null);
        String password = getConfig("DB_PASSWORD", "db.password", null);

        if (user == null || password == null) {
            throw new SQLException(
                    "Database credentials are not configured. "
                    + "Set DB_USER and DB_PASSWORD environment variables "
                    + "or db.user and db.password JVM properties."
            );
        }

        return DriverManager.getConnection(url, user, password);
    }

    private static String getConfig(
            String envKey,
            String propertyKey,
            String defaultValue
    ) throws SQLException {

        String value = System.getenv(envKey);

        if (value != null && !value.isBlank()) {
            return value;
        }

        value = System.getProperty(propertyKey);

        if (value != null && !value.isBlank()) {
            return value;
        }

        if (defaultValue != null && !defaultValue.isBlank()) {
            return defaultValue;
        }

        return null;
    }
}
