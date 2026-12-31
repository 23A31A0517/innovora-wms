package com.inventory.dao;

import com.inventory.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class IntegrationEventDAO {

    public static class EventRecord {
        public int eventId;
        public String idempotencyKey;
        public String status;
        public String responsePayload;

        public EventRecord(int eventId, String idempotencyKey, String status, String responsePayload) {
            this.eventId = eventId;
            this.idempotencyKey = idempotencyKey;
            this.status = status;
            this.responsePayload = responsePayload;
        }
    }

    public EventRecord getEventByIdempotencyKey(String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.trim().isEmpty()) return null;

        String sql = "SELECT event_id, idempotency_key, status, response_payload FROM integration_events WHERE idempotency_key = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, idempotencyKey.trim());
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return new EventRecord(
                            rs.getInt("event_id"),
                            rs.getString("idempotency_key"),
                            rs.getString("status"),
                            rs.getString("response_payload")
                    );
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    public boolean recordEvent(String idempotencyKey, String sourceSystem, String eventType, String payload, String status, String responsePayload) {
        if (idempotencyKey == null || idempotencyKey.trim().isEmpty()) return false;

        String sql = "INSERT INTO integration_events (idempotency_key, source_system, event_type, payload, status, response_payload, processed_at) " +
                     "VALUES (?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP) " +
                     "ON DUPLICATE KEY UPDATE status = VALUES(status), response_payload = VALUES(response_payload), processed_at = CURRENT_TIMESTAMP";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, idempotencyKey.trim());
            stmt.setString(2, sourceSystem != null ? sourceSystem : "EXTERNAL");
            stmt.setString(3, eventType != null ? eventType : "TRANSACTION");
            stmt.setString(4, payload);
            stmt.setString(5, status != null ? status : "PROCESSED");
            stmt.setString(6, responsePayload);

            return stmt.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
}
