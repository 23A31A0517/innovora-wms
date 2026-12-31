
package com.inventory.controller;

import com.inventory.model.Product;
import com.inventory.service.ProductService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;

@WebServlet("/products")
public class ProductServlet extends HttpServlet {

    private ProductService productService;

    @Override
    public void init() {
        productService = new ProductService();
    }

    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");

        try {
            String action = request.getParameter("action");

            if ("search".equals(action)) {
                String keyword = request.getParameter("keyword");

                request.setAttribute("products",
                        productService.searchProducts(keyword));
                request.setAttribute("searchKeyword", keyword);

            } else if ("edit".equals(action)) {
                int productId = parsePositiveId(request.getParameter("id"));

                Product product = productService.getProductById(productId);

                if (product == null) {
                    request.setAttribute("error", "Product not found.");
                } else {
                    request.setAttribute("editProduct", product);
                }

                request.setAttribute("products", productService.getAllProducts());

            } else {
                request.setAttribute("products", productService.getAllProducts());
            }

            request.getRequestDispatcher(
                    "/WEB-INF/views/products.jsp"
            ).forward(request, response);

        } catch (IllegalArgumentException e) {
            request.setAttribute("error", "Invalid product ID.");
            loadProductsAndForward(request, response);

        } catch (IllegalStateException e) {
            getServletContext().log("Unable to load products.", e);
            response.sendError(
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "Unable to load products right now."
            );
        }
    }

    @Override
    protected void doPost(HttpServletRequest request,
                          HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");

        String action = request.getParameter("action");

        try {
            if ("addProduct".equals(action)) {
                Product product = createProductFromRequest(request);

                if (product == null) {
                    showFormError(request, response,
                            "Invalid product details. Check SKU, name, price and minimum stock.");
                    return;
                }

                if (productService.addProduct(product)) {
                    redirectWithMessage(request, response, "Product added successfully.");
                } else {
                    showFormError(request, response,
                            "Unable to add product. The SKU may already exist.");
                }

            } else if ("updateProduct".equals(action)) {
                int productId = parsePositiveId(
                        request.getParameter("productId"));

                Product product = createProductFromRequest(request);

                if (product == null) {
                    showFormError(request, response,
                            "Invalid product details. Check SKU, name, price and minimum stock.");
                    return;
                }

                if (productService.getProductById(productId) == null) {
                    showFormError(request, response, "Product not found.");
                    return;
                }

                product.setProductId(productId);

                if (productService.updateProduct(product)) {
                    redirectWithMessage(request, response, "Product updated successfully.");
                } else {
                    showFormError(request, response,
                            "Unable to update product. The SKU may already exist.");
                }

            } else if ("toggleStatus".equals(action)) {
                int productId = parsePositiveId(
                        request.getParameter("productId"));

                String statusValue = request.getParameter("status");

                if (!"true".equalsIgnoreCase(statusValue)
                        && !"false".equalsIgnoreCase(statusValue)) {
                    showFormError(request, response, "Invalid product status.");
                    return;
                }

                boolean status = Boolean.parseBoolean(statusValue);

                if (productService.updateProductStatus(productId, status)) {
                    redirectWithMessage(request, response,
                            status ? "Product activated successfully."
                                   : "Product deactivated successfully.");
                } else {
                    showFormError(request, response,
                            "Unable to update product status. Product may not exist.");
                }

            } else {
                showFormError(request, response, "Invalid product action.");
            }

        } catch (IllegalArgumentException e) {
            showFormError(request, response, "Invalid product information.");

        } catch (IllegalStateException e) {
            getServletContext().log("Product operation failed.", e);
            response.sendError(
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "The product operation could not be completed. Please try again."
            );
        }
    }

    private Product createProductFromRequest(HttpServletRequest request) {
        try {
            String sku = request.getParameter("sku");
            String productName = request.getParameter("productName");
            String category = request.getParameter("category");
            String priceValue = request.getParameter("price");
            String minimumStockValue = request.getParameter("minimumStock");

            if (sku == null || productName == null
                    || priceValue == null || minimumStockValue == null) {
                return null;
            }

            BigDecimal price = new BigDecimal(priceValue.trim());
            int minimumStock = Integer.parseInt(minimumStockValue.trim());

            if (price.signum() < 0 || minimumStock < 0) {
                return null;
            }

            Product product = new Product();
            product.setSku(sku);
            product.setProductName(productName);
            product.setCategory(category);
            product.setPrice(price);
            product.setMinimumStock(minimumStock);
            product.setStatus(true);

            return product;

        } catch (NumberFormatException e) {
            return null;
        }
    }

    private int parsePositiveId(String value) {
        try {
            int id = Integer.parseInt(value);
            if (id <= 0) {
                throw new IllegalArgumentException("Invalid ID");
            }
            return id;
        } catch (NumberFormatException | NullPointerException e) {
            throw new IllegalArgumentException("Invalid ID");
        }
    }

    private void redirectWithMessage(HttpServletRequest request,
                                     HttpServletResponse response,
                                     String message) throws IOException {
        response.sendRedirect(
                request.getContextPath() + "/products?message=" +
                java.net.URLEncoder.encode(message, "UTF-8")
        );
    }

    private void showFormError(HttpServletRequest request,
                               HttpServletResponse response,
                               String message)
            throws ServletException, IOException {
        request.setAttribute("error", message);
        loadProductsAndForward(request, response);
    }

    private void loadProductsAndForward(HttpServletRequest request,
                                        HttpServletResponse response)
            throws ServletException, IOException {

        List<Product> products = productService.getAllProducts();
        request.setAttribute("products", products);

        request.getRequestDispatcher(
                "/WEB-INF/views/products.jsp"
        ).forward(request, response);
    }
}
