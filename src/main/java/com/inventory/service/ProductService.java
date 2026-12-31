
package com.inventory.service;

import com.inventory.dao.ProductDAO;
import com.inventory.model.Product;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

public class ProductService {

    private static final Pattern SKU_PATTERN =
            Pattern.compile("^[A-Za-z0-9][A-Za-z0-9._/-]{0,49}$");

    private static final BigDecimal MAX_PRICE =
            new BigDecimal("9999999999.99");

    private final ProductDAO productDAO;

    public ProductService() {
        this.productDAO = new ProductDAO();
    }

    public List<Product> getAllProducts() {
        return productDAO.getAllProducts();
    }

    public List<Product> getActiveProducts() {
        return productDAO.getActiveProducts();
    }

    public List<Product> searchProducts(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return getAllProducts();
        }

        return productDAO.searchProducts(keyword.trim());
    }

    public Product getProductById(int productId) {
        if (productId <= 0) {
            return null;
        }

        return productDAO.getProductById(productId);
    }

    public boolean addProduct(Product product) {
        if (!normalizeAndValidate(product)) {
            return false;
        }

        product.setStatus(true);
        return productDAO.insertProduct(product);
    }

    public boolean updateProduct(Product product) {
        if (product == null || product.getProductId() <= 0) {
            return false;
        }

        if (!normalizeAndValidate(product)) {
            return false;
        }

        return productDAO.updateProduct(product);
    }

    public boolean updateProductStatus(int productId, boolean status) {
        if (productId <= 0) {
            return false;
        }

        return productDAO.updateProductStatus(productId, status);
    }

    private boolean normalizeAndValidate(Product product) {
        if (product == null) {
            return false;
        }

        String sku = product.getSku();
        String name = product.getProductName();
        String category = product.getCategory();
        BigDecimal price = product.getPrice();

        if (sku == null) {
            return false;
        }

        sku = sku.trim();

        if (!SKU_PATTERN.matcher(sku).matches()) {
            return false;
        }

        if (name == null || name.trim().isEmpty()) {
            return false;
        }

        name = name.trim();

        if (name.length() > 150) {
            return false;
        }

        if (category != null) {
            category = category.trim();

            if (category.isEmpty()) {
                category = null;
            } else if (category.length() > 100) {
                return false;
            }
        }

        if (price == null || price.signum() < 0) {
            return false;
        }

        try {
            price = price.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException e) {
            return false;
        }

        if (price.compareTo(MAX_PRICE) > 0) {
            return false;
        }

        if (product.getMinimumStock() < 0) {
            return false;
        }

        product.setSku(sku.toUpperCase(Locale.ROOT));
        product.setProductName(name);
        product.setCategory(category);
        product.setPrice(price);

        return true;
    }
}

