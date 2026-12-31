package com.inventory.service;

import com.inventory.dao.NotificationDAO;
import com.inventory.model.Notification;

import java.util.List;

public class NotificationService {

    private final NotificationDAO notificationDAO;

    public NotificationService() {
        notificationDAO = new NotificationDAO();
    }

    public List<Notification> getUserNotifications(int userId, String role, int limit) {
        return notificationDAO.getUserNotifications(userId, role, limit);
    }

    public int getUnreadCount(int userId, String role) {
        return notificationDAO.getUnreadCount(userId, role);
    }

    public boolean createNotification(Integer userId, String targetRole, String title, String message, String type) {
        return notificationDAO.createNotification(userId, targetRole, title, message, type);
    }

    public boolean markAsRead(int notificationId, int userId, String role) {
        return notificationDAO.markAsRead(notificationId, userId, role);
    }

    public boolean markAllAsRead(int userId, String role) {
        return notificationDAO.markAllAsRead(userId, role);
    }
}