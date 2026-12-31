package com.inventory.controller;

import com.inventory.model.Product;
import com.inventory.model.StockTransaction;
import com.inventory.model.User;
import com.inventory.model.Warehouse;
import com.inventory.service.ProductService;
import com.inventory.service.StockTransactionService;
import com.inventory.service.WarehouseService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.util.List;

@WebServlet("/stock-transactions")
public class StockTransactionServlet extends HttpServlet {

    private StockTransactionService stockTransactionService;
    private ProductService productService;
    private WarehouseService warehouseService;

    @Override
    public void init() {
        stockTransactionService = new StockTransactionService();
        productService = new ProductService();
        warehouseService = new WarehouseService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        User user = (session != null) ? (User) session.getAttribute("loggedInUser") : null;
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        List<StockTransaction> transactions = stockTransactionService.getAllTransactions();
        List<Product> products = productService.getAllProducts();
        List<Warehouse> warehouses = warehouseService.getActiveWarehouses();

        // Warehouse scoping for non-admin; Staff view their own activity ("My Activity")
        if (!"ADMIN".equals(user.getRole()) && user.getWarehouseId() != null) {
            boolean staffOnly = "INVENTORY_STAFF".equals(user.getRole()) && !"all".equalsIgnoreCase(request.getParameter("scope"));
            transactions = transactions.stream()
                    .filter(t -> t.getWarehouseId() == user.getWarehouseId()
                            && (!staffOnly || t.getPerformedBy() == user.getUserId()))
                    .toList();
        }

        request.setAttribute("transactions", transactions);
        request.setAttribute("products", products);
        request.setAttribute("warehouses", warehouses);

        request.getRequestDispatcher("/WEB-INF/views/stock-transactions.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");
        HttpSession session = request.getSession(false);
        User user = (session != null) ? (User) session.getAttribute("loggedInUser") : null;

        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        if ("VIEWER".equals(user.getRole()) || "INVENTORY_STAFF".equals(user.getRole())) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Unauthorized: Only Managers and Administrators may record manual stock transactions.");
            return;
        }

        String action = request.getParameter("action");

        try {
            int productId = Integer.parseInt(request.getParameter("productId"));
            int warehouseId = Integer.parseInt(request.getParameter("warehouseId"));
            int quantity = Integer.parseInt(request.getParameter("quantity"));

            // Enforce warehouse scoping: staff/manager can only record for their assigned warehouse
            if (!"ADMIN".equals(user.getRole()) && user.getWarehouseId() != null && user.getWarehouseId() != warehouseId) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN, "Unauthorized warehouse access");
                return;
            }

            // Secure: PerformedBy ALWAYS comes from authenticated session user
            int performedBy = user.getUserId();

            if ("stockIn".equals(action)) {
                boolean success = stockTransactionService.stockIn(productId, warehouseId, quantity, performedBy);
                if (success) {
                    response.sendRedirect(request.getContextPath() + "/stock-transactions?message=Stock+received+successfully");
                    return;
                } else {
                    request.setAttribute("error", "Failed to record Stock In.");
                }
            } else if ("stockOut".equals(action)) {
                String reason = request.getParameter("reason");
                boolean success = stockTransactionService.processTransaction(
                        productId, warehouseId, "STOCK_OUT", quantity, null, "MANUAL",
                        (reason != null && !reason.trim().isEmpty()) ? reason.trim() : "Manual Stock Out",
                        performedBy
                );
                if (success) {
                    response.sendRedirect(request.getContextPath() + "/stock-transactions?message=Stock+issue+recorded+successfully");
                    return;
                } else {
                    request.setAttribute("error", "Failed to record Stock Out. Verify available stock.");
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            request.setAttribute("error", "Invalid transaction inputs: " + e.getMessage());
        }

        doGet(request, response);
    }
}
