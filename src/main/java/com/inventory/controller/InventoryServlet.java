package com.inventory.controller;

import com.inventory.model.Inventory;
import com.inventory.model.User;
import com.inventory.model.Warehouse;
import com.inventory.service.AuditLogService;
import com.inventory.service.InventoryService;
import com.inventory.service.WarehouseService;
import com.inventory.util.AccessControlUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.util.List;

@WebServlet("/inventory")
public class InventoryServlet extends HttpServlet {

    private InventoryService inventoryService;
    private WarehouseService warehouseService;
    private AuditLogService auditLogService;

    @Override
    public void init() {
        inventoryService = new InventoryService();
        warehouseService = new WarehouseService();
        auditLogService = new AuditLogService();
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

        String keyword = request.getParameter("query");
        String warehouseStr = request.getParameter("warehouseId");
        String stockStatus = request.getParameter("stockStatus");

        int warehouseId = 0;
        if (!"ADMIN".equals(user.getRole()) && user.getWarehouseId() != null) {
            // Enforce warehouse scoping for non-admin
            warehouseId = user.getWarehouseId();
        } else if (warehouseStr != null && !warehouseStr.trim().isEmpty()) {
            try {
                warehouseId = Integer.parseInt(warehouseStr.trim());
            } catch (NumberFormatException ignored) {}
        }

        List<Inventory> inventoryList = inventoryService.searchInventory(keyword, warehouseId, stockStatus);
        List<Warehouse> warehouses = warehouseService.getActiveWarehouses();

        request.setAttribute("inventoryList", inventoryList);
        request.setAttribute("warehouses", warehouses);
        request.setAttribute("paramQuery", keyword);
        request.setAttribute("paramWarehouseId", warehouseId);
        request.setAttribute("paramStockStatus", stockStatus);

        request.getRequestDispatcher("/WEB-INF/views/inventory.jsp").forward(request, response);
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

        String role = user.getRole();
        if ("VIEWER".equals(role) || "INVENTORY_STAFF".equals(role)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Unauthorized: Only Managers and Admins can adjust stock balances.");
            return;
        }

        String action = request.getParameter("action");

        if ("adjustStock".equals(action)) {
            try {
                int productId = Integer.parseInt(request.getParameter("productId"));
                int warehouseId = Integer.parseInt(request.getParameter("warehouseId"));
                int quantityChange = Integer.parseInt(request.getParameter("quantityChange"));
                String reason = request.getParameter("reason");

                if (!"ADMIN".equals(role) && user.getWarehouseId() != null && user.getWarehouseId() != warehouseId) {
                    response.sendError(HttpServletResponse.SC_FORBIDDEN, "Unauthorized warehouse adjustment");
                    return;
                }

                if (reason == null || reason.trim().isEmpty()) {
                    request.setAttribute("error", "Stock adjustment requires a documented reason.");
                    doGet(request, response);
                    return;
                }

                boolean success = inventoryService.adjustStock(productId, warehouseId, quantityChange, reason, user.getUserId());
                if (success) {
                    auditLogService.logExtended(user.getUserId(), user.getName(), "STOCK_ADJUSTMENT", "INVENTORY", "PRODUCT",
                            productId, warehouseId, "WARNING", null, (quantityChange > 0 ? "+" : "") + quantityChange,
                            "Inventory adjusted for product #" + productId + ": " + reason.trim());
                    response.sendRedirect(request.getContextPath() + "/inventory?message=Stock+adjusted+successfully");
                    return;
                } else {
                    request.setAttribute("error", "Failed to adjust stock. Resulting on-hand stock cannot be negative or violate active reservations.");
                }
            } catch (NumberFormatException e) {
                request.setAttribute("error", "Invalid numeric values provided.");
            }
        }

        doGet(request, response);
    }
}
