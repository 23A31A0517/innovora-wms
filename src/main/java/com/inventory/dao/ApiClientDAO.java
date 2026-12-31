package com.inventory.dao;

import com.inventory.util.DBConnection;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class ApiClientDAO {

    public static class ApiClientInfo {
        public int clientId;
        public String clientName;
        public String clientIdentifier;
        public String role;

        public ApiClientInfo(int clientId, String clientName, String clientIdentifier, String role) {
            this.clientId = clientId;
            this.clientName = clientName;
            this.clientIdentifier = clientIdentifier;
            this.role = role;
        }
    }

    public ApiClientInfo validateApiKey(String rawApiKey) {
        if (rawApiKey == null || rawApiKey.trim().isEmpty()) {
            return null;
        }

        String hash = sha256Hex(rawApiKey.trim());
        String sql = "SELECT client_id, client_name, client_identifier, role FROM api_clients WHERE api_key_hash = ? AND status = TRUE";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, hash);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return new ApiClientInfo(
                            rs.getInt("client_id"),
                            rs.getString("client_name"),
                            rs.getString("client_identifier"),
                            rs.getString("role")
                    );
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    private static String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] encodedhash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder(2 * encodedhash.length);
            for (byte b : encodedhash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception e) {
            throw new RuntimeException("SHA-256 algorithm not available", e);
        }
    }
}
