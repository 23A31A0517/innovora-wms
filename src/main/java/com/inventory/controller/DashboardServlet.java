package com.inventory.controller;

import com.inventory.model.RecentActivity;
import com.inventory.model.User;
import com.inventory.model.Warehouse;
import com.inventory.model.WarehouseTask;
import com.inventory.service.DashboardService;
import com.inventory.service.WarehouseService;
import com.inventory.util.AccessControlUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Map;

@WebServlet("/dashboard")
public class DashboardServlet extends HttpServlet {

    private DashboardService dashboardService;
    private WarehouseService warehouseService;

    @Override
    public void init() {
        dashboardService = new DashboardService();
        warehouseService = new WarehouseService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        User user = AccessControlUtil.getLoggedInUser(request);
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        String role = AccessControlUtil.normalizeRole(user);
        if (!AccessControlUtil.isValidRole(role)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN,
                    "Your role is not authorized to access the dashboard.");
            return;
        }

        boolean isAdmin = AccessControlUtil.isAdmin(user);
        Integer warehouseId = user.getWarehouseId();

        if (!isAdmin) {
            if (warehouseId == null || warehouseId <= 0) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN,
                        "Your account is not assigned to a warehouse.");
                return;
            }
            Warehouse assignedWarehouse = warehouseService.getWarehouseById(warehouseId);
            if (assignedWarehouse == null) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN,
                        "Your assigned warehouse could not be verified.");
                return;
            }
            request.setAttribute("assignedWarehouse", assignedWarehouse);
        }

        request.setAttribute("activeNav", "dashboard");

        try {
            if (isAdmin) {
                Map<String, Long> inventorySummary = dashboardService.getInventorySummary(null);
                Map<String, Integer> poBreakdown = dashboardService.getPendingPurchaseOrderBreakdown(null);
                Map<String, Integer> inboundBreakdown = dashboardService.getInboundShipmentBreakdown(null);
                List<Map<String, Object>> alerts = dashboardService.getOperationalAlerts(null);
                List<Map<String, Object>> warehouseSummaries = dashboardService.getWarehouseSummaries();

                request.setAttribute("totalOnHand", inventorySummary.get("onHand"));
                request.setAttribute("totalReserved", inventorySummary.get("reserved"));
                request.setAttribute("totalAvailable", inventorySummary.get("available"));
                request.setAttribute("poBreakdown", poBreakdown);
                request.setAttribute("inboundBreakdown", inboundBreakdown);
                request.setAttribute("operationalAlerts", alerts);
                request.setAttribute("warehouseSummaries", warehouseSummaries);

                request.getRequestDispatcher("/WEB-INF/views/dashboard-admin.jsp").forward(request, response);
                return;
            }

            if (AccessControlUtil.isManager(user)) {
                Map<String, Integer> poBreakdown = dashboardService.getPendingPurchaseOrderBreakdown(warehouseId);
                int activeSuppliers = dashboardService.getActiveSuppliersCount();
                Map<String, Integer> inboundBreakdown = dashboardService.getInboundShipmentBreakdown(warehouseId);
                int delayedShipments = dashboardService.getDelayedShipmentsCount(warehouseId);

                List<Map<String, Object>> actionablePOs = dashboardService.getActionablePurchaseOrders(warehouseId);
                List<Map<String, Object>> incomingSchedule = dashboardService.getUpcomingInboundSchedule(warehouseId);
                List<Map<String, Object>> operationalAlerts = dashboardService.getOperationalAlerts(warehouseId);

                request.setAttribute("poBreakdown", poBreakdown);
                request.setAttribute("activeSuppliers", activeSuppliers);
                request.setAttribute("inboundBreakdown", inboundBreakdown);
                request.setAttribute("delayedShipments", delayedShipments);
                request.setAttribute("actionablePOs", actionablePOs);
                request.setAttribute("incomingSchedule", incomingSchedule);
                request.setAttribute("operationalAlerts", operationalAlerts);

                request.getRequestDispatcher("/WEB-INF/views/dashboard-manager.jsp").forward(request, response);
                return;
            }

            if (AccessControlUtil.isStaff(user)) {
                Map<String, Integer> workSummary = dashboardService.getStaffWorkSummary(warehouseId, user.getUserId());
                List<WarehouseTask> taskQueue = dashboardService.getStaffTaskQueue(warehouseId, user.getUserId());

                request.setAttribute("workSummary", workSummary);
                request.setAttribute("taskQueue", taskQueue);

                request.getRequestDispatcher("/WEB-INF/views/dashboard-staff.jsp").forward(request, response);
                return;
            }

            // VIEWER: Read-only scoped warehouse overview
            Map<String, Long> inventorySummary = dashboardService.getInventorySummary(warehouseId);
            request.setAttribute("totalOnHand", inventorySummary.get("onHand"));
            request.setAttribute("totalReserved", inventorySummary.get("reserved"));
            request.setAttribute("totalAvailable", inventorySummary.get("available"));
            request.setAttribute("lowStockItems", dashboardService.getLowStockItems(warehouseId));
            request.setAttribute("pendingTransfers", dashboardService.getPendingTransfers(warehouseId));
            request.setAttribute("pendingCounts", dashboardService.getPendingCounts(warehouseId));
            request.setAttribute("pendingOrders", dashboardService.getPendingOrders(warehouseId));
            List<RecentActivity> recentActivities = dashboardService.getRecentActivities(warehouseId);
            request.setAttribute("recentActivities", recentActivities);

            request.getRequestDispatcher("/WEB-INF/views/dashboard.jsp").forward(request, response);

        } catch (RuntimeException e) {
            getServletContext().log("Failed to load dashboard for user ID: " + user.getUserId(), e);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "The dashboard could not be loaded. Please try again.");
        }
    }
}
