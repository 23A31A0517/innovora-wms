package com.inventory.service;

import com.inventory.dao.UserDAO;
import com.inventory.model.User;
import com.inventory.util.PasswordUtil;

import java.util.List;

public class UserService {

    private final UserDAO userDAO;

    public UserService() {
        this.userDAO = new UserDAO();
    }

    public UserService(UserDAO userDAO) {
        this.userDAO = userDAO;
    }

    public User authenticate(String email, String password) {
        if (email == null || password == null) {
            return null;
        }

        email = email.trim();
        if (email.isEmpty() || password.isEmpty()) {
            return null;
        }

        User user = userDAO.findByEmail(email);
        if (user == null || !user.isStatus()) {
            return null;
        }

        // Verify password with BCrypt / legacy support
        if (!PasswordUtil.checkPassword(password, user.getPassword())) {
            return null;
        }

        // Transparent upgrade from legacy plaintext to BCrypt
        if (!PasswordUtil.isBCrypt(user.getPassword())) {
            try {
                String newHash = PasswordUtil.hashPassword(password);
                userDAO.updatePasswordHash(user.getUserId(), newHash);
                user.setPassword(newHash);
            } catch (Exception e) {
                // Log and continue, authentication still succeeded
                System.err.println("Warning: Could not transparently upgrade password to BCrypt for user " + user.getUserId());
            }
        }

        return user;
    }

    public List<User> getAllUsers() {
        return userDAO.getAllUsers();
    }

    public User findById(int userId) {
        return userDAO.findById(userId);
    }

    public boolean createUser(String name, String email, String password, String role, Integer warehouseId, boolean status) {
        if (name == null || name.trim().isEmpty() ||
            email == null || email.trim().isEmpty() ||
            password == null || password.length() < 6 ||
            role == null || role.trim().isEmpty()) {
            return false;
        }

        // Check if email already taken
        if (userDAO.findByEmail(email.trim()) != null) {
            return false;
        }

        User user = new User();
        user.setName(name.trim());
        user.setEmail(email.trim().toLowerCase());
        user.setPassword(password);
        user.setRole(role.trim());
        user.setWarehouseId(warehouseId);
        user.setStatus(status);

        return userDAO.createUser(user);
    }

    public boolean updateUser(int userId, String name, String email, String role, Integer warehouseId, boolean status) {
        if (userId <= 0 || name == null || name.trim().isEmpty() ||
            email == null || email.trim().isEmpty() ||
            role == null || role.trim().isEmpty()) {
            return false;
        }

        User existing = userDAO.findById(userId);
        if (existing == null) {
            return false;
        }

        // If email changed, ensure new email is unique
        User emailUser = userDAO.findByEmail(email.trim());
        if (emailUser != null && emailUser.getUserId() != userId) {
            return false;
        }

        existing.setName(name.trim());
        existing.setEmail(email.trim().toLowerCase());
        existing.setRole(role.trim());
        existing.setWarehouseId(warehouseId);
        existing.setStatus(status);

        return userDAO.updateUser(existing);
    }

    public boolean resetPassword(int userId, String newPassword) {
        if (userId <= 0 || newPassword == null || newPassword.length() < 6) {
            return false;
        }
        String hashed = PasswordUtil.hashPassword(newPassword);
        return userDAO.updatePasswordHash(userId, hashed);
    }

    public boolean changePassword(int userId, String currentPassword, String newPassword, String confirmPassword) {
        if (userId <= 0 || currentPassword == null || newPassword == null || confirmPassword == null) {
            return false;
        }

        currentPassword = currentPassword.trim();
        if (currentPassword.isEmpty() || newPassword.isEmpty() || confirmPassword.isEmpty()) {
            return false;
        }

        if (!newPassword.equals(confirmPassword)) {
            return false;
        }

        if (newPassword.length() < 6) {
            return false;
        }

        if (currentPassword.equals(newPassword)) {
            return false;
        }

        return userDAO.updatePassword(userId, currentPassword, newPassword);
    }
}
