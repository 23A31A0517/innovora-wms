package com.inventory.controller;

import com.inventory.model.StockCount;
import com.inventory.model.User;
import com.inventory.model.Warehouse;
import com.inventory.service.AuditLogService;
import com.inventory.service.StockCountService;
import com.inventory.service.WarehouseService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.util.List;

@WebServlet("/stock-counts")
public class StockCountServlet extends HttpServlet {

    private StockCountService stockCountService;
    private WarehouseService warehouseService;
    private AuditLogService auditLogService;

    @Override
    public void init() {
        stockCountService = new StockCountService();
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

        Integer scopedWarehouseId = "ADMIN".equals(user.getRole()) ? null : user.getWarehouseId();
        List<StockCount> counts = stockCountService.getAllStockCounts(scopedWarehouseId);
        List<Warehouse> warehouses = warehouseService.getActiveWarehouses();

        String countIdStr = request.getParameter("countId");
        if (countIdStr != null && !countIdStr.trim().isEmpty()) {
            try {
                int countId = Integer.parseInt(countIdStr.trim());
                StockCount activeCount = stockCountService.getStockCountById(countId);
                request.setAttribute("activeCount", activeCount);
            } catch (NumberFormatException ignored) {}
        }

        request.setAttribute("counts", counts);
        request.setAttribute("warehouses", warehouses);

        request.getRequestDispatcher("/WEB-INF/views/stock-counts.jsp").forward(request, response);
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

        if ("VIEWER".equals(user.getRole())) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Viewers cannot manage stock counts.");
            return;
        }

        String action = request.getParameter("action");

        try {
            if ("startCount".equals(action)) {
                int warehouseId = Integer.parseInt(request.getParameter("warehouseId"));
                String notes = request.getParameter("notes");

                if (!"ADMIN".equals(user.getRole()) && user.getWarehouseId() != null && user.getWarehouseId() != warehouseId) {
                    response.sendError(HttpServletResponse.SC_FORBIDDEN, "Unauthorized warehouse count");
                    return;
                }

                int countId = stockCountService.startStockCount(warehouseId, user.getUserId(), notes);
                if (countId > 0) {
                    response.sendRedirect(request.getContextPath() + "/stock-counts?countId=" + countId + "&message=Stock+count+session+started");
                    return;
                } else {
                    request.setAttribute("error", "Failed to start stock count session.");
                }

            } else if ("recordCount".equals(action)) {
                int countId = Integer.parseInt(request.getParameter("countId"));
                int productId = Integer.parseInt(request.getParameter("productId"));
                int countedQuantity = Integer.parseInt(request.getParameter("countedQuantity"));

                boolean success = stockCountService.recordItemCounts(countId, productId, countedQuantity);
                if (success) {
                    response.sendRedirect(request.getContextPath() + "/stock-counts?countId=" + countId + "&message=Count+recorded");
                    return;
                } else {
                    request.setAttribute("error", "Failed to record counted quantity.");
                }

            } else if ("reconcile".equals(action)) {
                int countId = Integer.parseInt(request.getParameter("countId"));

                StockCount targetCount = stockCountService.getStockCountById(countId);
                if (targetCount == null || (!"ADMIN".equals(user.getRole()) && user.getWarehouseId() != null && targetCount.getWarehouseId() != user.getWarehouseId())) {
                    response.sendError(HttpServletResponse.SC_FORBIDDEN, "Unauthorized stock count reconciliation.");
                    return;
                }
                boolean success = stockCountService.reconcileAndAdjust(countId, user.getUserId());
                if (success) {
                    auditLogService.logExtended(user.getUserId(), user.getName(), "RECONCILE_STOCK_COUNT", "STOCK_COUNT", "STOCK_COUNT",
                            countId, targetCount.getWarehouseId(), "WARNING", "IN_PROGRESS", "COMPLETED",
                            "Reconciled stock count #" + countId);
                    response.sendRedirect(request.getContextPath() + "/stock-counts?countId=" + countId + "&message=Stock+reconciliation+and+adjustments+completed");
                    return;
                } else {
                    request.setAttribute("error", "Reconciliation failed. Check session status.");
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            request.setAttribute("error", "Error: " + e.getMessage());
        }

        doGet(request, response);
    }
}
