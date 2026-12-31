package com.inventory.controller;

import com.inventory.model.ReportSummary;
import com.inventory.model.User;
import com.inventory.model.Warehouse;
import com.inventory.service.ReportService;
import com.inventory.service.WarehouseService;
import com.inventory.util.AccessControlUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Date;
import java.util.List;

@WebServlet("/reports")
public class ReportServlet extends HttpServlet {

    private ReportService reportService;
    private WarehouseService warehouseService;

    @Override
    public void init() {
        reportService = new ReportService();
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

        try {
            Integer requestedWh = null;
            String whParam = request.getParameter("warehouseId");
            if (whParam != null && !whParam.isBlank()) {
                try { requestedWh = Integer.parseInt(whParam.trim()); } catch (NumberFormatException ignored) {}
            }
            Integer scopeWarehouseId = AccessControlUtil.resolveScopeWarehouseId(user, requestedWh);

            Date fromDate = parseDate(request.getParameter("fromDate"));
            Date toDate = parseDate(request.getParameter("toDate"));

            ReportSummary summary = reportService.getReportSummary(scopeWarehouseId, fromDate, toDate);

            if ("csv".equalsIgnoreCase(request.getParameter("export"))) {
                exportCsv(response, summary);
                return;
            }

            List<Warehouse> warehouses = warehouseService.getActiveWarehouses();
            request.setAttribute("summary", summary);
            request.setAttribute("warehouses", warehouses);
            request.setAttribute("paramWarehouseId", scopeWarehouseId);
            request.setAttribute("paramFromDate", request.getParameter("fromDate"));
            request.setAttribute("paramToDate", request.getParameter("toDate"));
            request.setAttribute("activeNav", "reports");

            request.getRequestDispatcher("/WEB-INF/views/reports.jsp").forward(request, response);

        } catch (Exception e) {
            getServletContext().log("Error loading reports", e);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Unable to load operational reports.");
        }
    }

    private Date parseDate(String val) {
        if (val == null || val.trim().isEmpty()) return null;
        try { return Date.valueOf(val.trim()); } catch (IllegalArgumentException e) { return null; }
    }

    private void exportCsv(HttpServletResponse response, ReportSummary summary) throws IOException {
        response.setContentType("text/csv; charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=\"innovora-operational-report.csv\"");
        PrintWriter out = response.getWriter();
        out.println("Metric,Value");
        out.println("Active Product SKUs," + summary.getTotalProducts());
        out.println("Total Inventory (On-Hand Units)," + summary.getTotalInventoryUnits());
        out.println("Reserved Stock (Units)," + summary.getReservedUnits());
        out.println("Available Stock (Units)," + summary.getAvailableUnits());
        out.println("Low-Stock Locations (Current Snapshot)," + summary.getLowStockProducts());
        out.println("Inbound Stock Units," + summary.getStockInUnits());
        out.println("Outbound Stock Units," + summary.getStockOutUnits());
        out.println("Total Purchase Orders," + summary.getTotalPurchaseOrders());
        out.println("Pending Purchase Orders," + summary.getPendingPurchaseOrders());
        out.println("Completed Purchase Orders," + summary.getCompletedPurchaseOrders());
        out.println("Total Transfers," + summary.getTotalTransfers());
        out.println("Inbound Shipments Total," + summary.getInboundShipmentsTotal());
        out.println("Inbound Shipments Received," + summary.getInboundShipmentsReceived());
        out.println("Inbound Shipments Putaway Completed," + summary.getInboundShipmentsPutaway());
        out.println("Outbound Shipments Total," + summary.getOutboundShipmentsTotal());
        out.println("Outbound Shipments Delivered," + summary.getOutboundShipmentsDelivered());
        out.println("Delayed Shipments," + summary.getDelayedShipments());
        out.println("Completed Stock Counts," + summary.getCompletedStockCounts());
        out.println("Stock Count Accuracy (%)," + summary.getStockCountAccuracyPct());
        out.println("Open Receiving Discrepancies (Current Snapshot)," + summary.getOpenDiscrepancies());
        out.println("Pending Warehouse Tasks (Current Snapshot)," + summary.getPendingTasksCount());
        out.flush();
    }
}
