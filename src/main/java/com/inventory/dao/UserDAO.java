package com.inventory.dao;

import com.inventory.model.User;
import com.inventory.util.DBConnection;
import com.inventory.util.PasswordUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class UserDAO {

    public List<User> getAllUsers() {
        List<User> users = new ArrayList<>();
        String sql = "SELECT user_id, name, email, password, role, warehouse_id, status, created_at FROM users ORDER BY user_id";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                users.add(mapUser(resultSet));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return users;
    }

    public User findByEmail(String email) {
        if (email == null) return null;
        String sql = "SELECT user_id, name, email, password, role, warehouse_id, status, created_at FROM users WHERE email = ?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, email.trim());
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapUser(resultSet);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    public User findById(int userId) {
        String sql = "SELECT user_id, name, email, password, role, warehouse_id, status, created_at FROM users WHERE user_id = ?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapUser(resultSet);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    public boolean createUser(User user) {
        String sql = "INSERT INTO users (name, email, password, role, warehouse_id, status) VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, user.getName());
            statement.setString(2, user.getEmail().trim().toLowerCase());
            // Ensure password stored is hashed
            String hashed = PasswordUtil.isBCrypt(user.getPassword()) ? user.getPassword() : PasswordUtil.hashPassword(user.getPassword());
            statement.setString(3, hashed);
            statement.setString(4, user.getRole());

            if (user.getWarehouseId() != null && user.getWarehouseId() > 0) {
                statement.setInt(5, user.getWarehouseId());
            } else {
                statement.setNull(5, Types.INTEGER);
            }

            statement.setBoolean(6, user.isStatus());

            int affected = statement.executeUpdate();
            if (affected > 0) {
                try (ResultSet generatedKeys = statement.getGeneratedKeys()) {
                    if (generatedKeys.next()) {
                        user.setUserId(generatedKeys.getInt(1));
                    }
                }
                return true;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean updateUser(User user) {
        String sql = "UPDATE users SET name = ?, email = ?, role = ?, warehouse_id = ?, status = ? WHERE user_id = ?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, user.getName());
            statement.setString(2, user.getEmail().trim().toLowerCase());
            statement.setString(3, user.getRole());

            if (user.getWarehouseId() != null && user.getWarehouseId() > 0) {
                statement.setInt(4, user.getWarehouseId());
            } else {
                statement.setNull(4, Types.INTEGER);
            }

            statement.setBoolean(5, user.isStatus());
            statement.setInt(6, user.getUserId());

            return statement.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean updatePasswordHash(int userId, String newHash) {
        String sql = "UPDATE users SET password = ? WHERE user_id = ?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, newHash);
            statement.setInt(2, userId);

            return statement.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean updatePassword(int userId, String currentPassword, String newPassword) {
        User user = findById(userId);
        if (user == null || !user.isStatus()) {
            return false;
        }

        if (!PasswordUtil.checkPassword(currentPassword, user.getPassword())) {
            return false;
        }

        String newHash = PasswordUtil.hashPassword(newPassword);
        return updatePasswordHash(userId, newHash);
    }

    private User mapUser(ResultSet resultSet) throws Exception {
        User user = new User();
        user.setUserId(resultSet.getInt("user_id"));
        user.setName(resultSet.getString("name"));
        user.setEmail(resultSet.getString("email"));
        user.setPassword(resultSet.getString("password"));
        user.setRole(resultSet.getString("role"));
        user.setWarehouseId(resultSet.getObject("warehouse_id", Integer.class));
        user.setStatus(resultSet.getBoolean("status"));

        if (resultSet.getTimestamp("created_at") != null) {
            user.setCreatedAt(resultSet.getTimestamp("created_at").toLocalDateTime());
        }
        return user;
    }
}
