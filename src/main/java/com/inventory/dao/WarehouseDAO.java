package com.inventory.dao;

import com.inventory.model.Warehouse;
import com.inventory.util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class WarehouseDAO {

    public List<Warehouse> getAllWarehouses() {
        List<Warehouse> warehouses = new ArrayList<>();
        String sql = "SELECT warehouse_id, warehouse_name, location, status, created_at FROM warehouses ORDER BY warehouse_id";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {

            while (rs.next()) {
                Warehouse w = new Warehouse();
                w.setWarehouseId(rs.getInt("warehouse_id"));
                w.setWarehouseName(rs.getString("warehouse_name"));
                w.setLocation(rs.getString("location"));
                w.setStatus(rs.getBoolean("status"));
                if (rs.getTimestamp("created_at") != null) {
                    w.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                }
                warehouses.add(w);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return warehouses;
    }

    public List<Warehouse> getActiveWarehouses() {
        List<Warehouse> warehouses = new ArrayList<>();
        String sql = "SELECT warehouse_id, warehouse_name, location, status, created_at FROM warehouses WHERE status = TRUE ORDER BY warehouse_id";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {

            while (rs.next()) {
                Warehouse w = new Warehouse();
                w.setWarehouseId(rs.getInt("warehouse_id"));
                w.setWarehouseName(rs.getString("warehouse_name"));
                w.setLocation(rs.getString("location"));
                w.setStatus(rs.getBoolean("status"));
                if (rs.getTimestamp("created_at") != null) {
                    w.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                }
                warehouses.add(w);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return warehouses;
    }

    public Warehouse getWarehouseById(int warehouseId) {
        String sql = "SELECT warehouse_id, warehouse_name, location, status, created_at FROM warehouses WHERE warehouse_id = ?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, warehouseId);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    Warehouse w = new Warehouse();
                    w.setWarehouseId(rs.getInt("warehouse_id"));
                    w.setWarehouseName(rs.getString("warehouse_name"));
                    w.setLocation(rs.getString("location"));
                    w.setStatus(rs.getBoolean("status"));
                    if (rs.getTimestamp("created_at") != null) {
                        w.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                    }
                    return w;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    public boolean createWarehouse(Warehouse warehouse) {
        String sql = "INSERT INTO warehouses (warehouse_name, location, status) VALUES (?, ?, ?)";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, warehouse.getWarehouseName().trim());
            statement.setString(2, warehouse.getLocation().trim());
            statement.setBoolean(3, warehouse.isStatus());

            int affected = statement.executeUpdate();
            if (affected > 0) {
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (keys.next()) {
                        warehouse.setWarehouseId(keys.getInt(1));
                    }
                }
                return true;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean updateWarehouse(Warehouse warehouse) {
        String sql = "UPDATE warehouses SET warehouse_name = ?, location = ?, status = ? WHERE warehouse_id = ?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, warehouse.getWarehouseName().trim());
            statement.setString(2, warehouse.getLocation().trim());
            statement.setBoolean(3, warehouse.isStatus());
            statement.setInt(4, warehouse.getWarehouseId());

            return statement.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }
}
