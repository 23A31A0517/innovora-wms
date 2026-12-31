
package com.inventory.dao;

import com.inventory.model.Product;
import com.inventory.util.DBConnection;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ProductDAO {

    private static final String SELECT_COLUMNS =
            "product_id, sku, product_name, category, price, minimum_stock, status";

    public List<Product> getAllProducts() {
        String sql = "SELECT " + SELECT_COLUMNS +
                     " FROM products ORDER BY product_id DESC";

        List<Product> products = new ArrayList<>();

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                products.add(mapProduct(resultSet));
            }

            return products;

        } catch (SQLException e) {
            throw databaseError("load products", e);
        }
    }

    public List<Product> getActiveProducts() {
        String sql = "SELECT " + SELECT_COLUMNS +
                     " FROM products WHERE status = TRUE ORDER BY product_name, sku";

        List<Product> products = new ArrayList<>();

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                products.add(mapProduct(resultSet));
            }

            return products;

        } catch (SQLException e) {
            throw databaseError("load active products", e);
        }
    }

    public List<Product> searchProducts(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return getAllProducts();
        }

        String search = keyword.trim()
                .replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");

        String sql = "SELECT " + SELECT_COLUMNS +
                " FROM products " +
                "WHERE sku LIKE ? ESCAPE '!' " +
                "OR product_name LIKE ? ESCAPE '!' " +
                "OR category LIKE ? ESCAPE '!' " +
                "ORDER BY product_id DESC";

        List<Product> products = new ArrayList<>();
        String searchValue = "%" + search + "%";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, searchValue);
            statement.setString(2, searchValue);
            statement.setString(3, searchValue);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    products.add(mapProduct(resultSet));
                }
            }

            return products;

        } catch (SQLException e) {
            throw databaseError("search products", e);
        }
    }

    public Product getProductById(int productId) {
        String sql = "SELECT " + SELECT_COLUMNS +
                     " FROM products WHERE product_id = ?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, productId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapProduct(resultSet);
                }
                return null;
            }

        } catch (SQLException e) {
            throw databaseError("load product", e);
        }
    }

    public boolean insertProduct(Product product) {
        String sql = "INSERT INTO products " +
                "(sku, product_name, category, price, minimum_stock, status) " +
                "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, product.getSku());
            statement.setString(2, product.getProductName());
            statement.setString(3, product.getCategory());
            statement.setBigDecimal(4, product.getPrice());
            statement.setInt(5, product.getMinimumStock());
            statement.setBoolean(6, product.isStatus());

            return statement.executeUpdate() == 1;

        } catch (SQLException e) {
            if (isDuplicateSku(e)) {
                return false;
            }
            throw databaseError("create product", e);
        }
    }

    public boolean updateProduct(Product product) {
        String sql = "UPDATE products SET " +
                "sku = ?, product_name = ?, category = ?, " +
                "price = ?, minimum_stock = ? " +
                "WHERE product_id = ?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, product.getSku());
            statement.setString(2, product.getProductName());
            statement.setString(3, product.getCategory());
            statement.setBigDecimal(4, product.getPrice());
            statement.setInt(5, product.getMinimumStock());
            statement.setInt(6, product.getProductId());

            return statement.executeUpdate() == 1;

        } catch (SQLException e) {
            if (isDuplicateSku(e)) {
                return false;
            }
            throw databaseError("update product", e);
        }
    }

    public boolean updateProductStatus(int productId, boolean status) {
        String sql = "UPDATE products SET status = ? WHERE product_id = ?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setBoolean(1, status);
            statement.setInt(2, productId);

            return statement.executeUpdate() == 1;

        } catch (SQLException e) {
            throw databaseError("update product status", e);
        }
    }

    private Product mapProduct(ResultSet resultSet) throws SQLException {
        Product product = new Product();

        product.setProductId(resultSet.getInt("product_id"));
        product.setSku(resultSet.getString("sku"));
        product.setProductName(resultSet.getString("product_name"));
        product.setCategory(resultSet.getString("category"));

        BigDecimal price = resultSet.getBigDecimal("price");
        product.setPrice(price);

        product.setMinimumStock(resultSet.getInt("minimum_stock"));
        product.setStatus(resultSet.getBoolean("status"));

        return product;
    }

    private boolean isDuplicateSku(SQLException exception) {
        SQLException current = exception;

        while (current != null) {
            if (current.getErrorCode() == 1062) {
                return true;
            }
            current = current.getNextException();
        }

        return false;
    }

    private IllegalStateException databaseError(
            String operation, SQLException cause) {

        return new IllegalStateException(
                "Database error while attempting to " + operation + ".",
                cause
        );
    }
}

