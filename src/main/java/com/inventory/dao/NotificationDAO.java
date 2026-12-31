package com.inventory.dao;

import com.inventory.model.Notification;
import com.inventory.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class NotificationDAO {

    public List<Notification> getUserNotifications(int userId, String role, int limit) {
        List<Notification> notifications = new ArrayList<>();

        String sql =
                "SELECT notification_id, user_id, target_role, title, message, type, is_read, created_at " +
                "FROM notifications " +
                "WHERE user_id = ? OR target_role = ? OR (user_id IS NULL AND target_role IS NULL) " +
                "ORDER BY notification_id DESC LIMIT ?";

        try (
            Connection connection = DBConnection.getConnection();
            PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setInt(1, userId);
            statement.setString(2, role);
            statement.setInt(3, limit > 0 ? limit : 20);

            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    Notification n = new Notification();
                    n.setNotificationId(rs.getInt("notification_id"));
                    n.setUserId(rs.getObject("user_id", Integer.class));
                    n.setTargetRole(rs.getString("target_role"));
                    n.setTitle(rs.getString("title"));
                    n.setMessage(rs.getString("message"));
                    n.setType(rs.getString("type"));
                    n.setRead(rs.getBoolean("is_read"));
                    if (rs.getTimestamp("created_at") != null) {
                        n.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                    }
                    notifications.add(n);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        return notifications;
    }

    public int getUnreadCount(int userId, String role) {
        String sql =
                "SELECT COUNT(*) FROM notifications " +
                "WHERE is_read = 0 AND (user_id = ? OR target_role = ? OR (user_id IS NULL AND target_role IS NULL))";

        try (
            Connection connection = DBConnection.getConnection();
            PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setInt(1, userId);
            statement.setString(2, role);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return 0;
    }

    public boolean createNotification(Integer userId, String targetRole, String title, String message, String type) {
        String sql = "INSERT INTO notifications (user_id, target_role, title, message, type) VALUES (?, ?, ?, ?, ?)";
        try (
            Connection connection = DBConnection.getConnection();
            PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            if (userId != null && userId > 0) {
                statement.setInt(1, userId);
            } else {
                statement.setNull(1, Types.INTEGER);
            }
            statement.setString(2, targetRole);
            statement.setString(3, title);
            statement.setString(4, message);
            statement.setString(5, type != null ? type : "SYSTEM");

            return statement.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean markAsRead(int notificationId, int userId, String role) {
        String sql = "UPDATE notifications SET is_read = 1 WHERE notification_id = ? AND (user_id = ? OR target_role = ? OR (user_id IS NULL AND target_role IS NULL))";
        try (
            Connection connection = DBConnection.getConnection();
            PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setInt(1, notificationId);
            statement.setInt(2, userId);
            statement.setString(3, role);
            return statement.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean markAllAsRead(int userId, String role) {
        String sql = "UPDATE notifications SET is_read = 1 WHERE is_read = 0 AND (user_id = ? OR target_role = ? OR (user_id IS NULL AND target_role IS NULL))";
        try (
            Connection connection = DBConnection.getConnection();
            PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setInt(1, userId);
            statement.setString(2, role);
            return statement.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
}