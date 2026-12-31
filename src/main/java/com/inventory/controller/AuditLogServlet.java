package com.inventory.controller;

import com.inventory.model.AuditLog;
import com.inventory.model.User;
import com.inventory.model.Warehouse;
import com.inventory.service.AuditLogService;
import com.inventory.service.UserService;
import com.inventory.service.WarehouseService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.Date;
import java.util.List;

@WebServlet("/audit-logs")
public class AuditLogServlet extends HttpServlet {

    private AuditLogService auditLogService;
    private UserService userService;
    private WarehouseService warehouseService;

    @Override
    public void init() {
        auditLogService = new AuditLogService();
        userService = new UserService();
        warehouseService = new WarehouseService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        Integer userId = parseIntOrNull(request.getParameter("userId"));
        String action = request.getParameter("actionFilter");
        String module = request.getParameter("module");
        Integer warehouseId = parseIntOrNull(request.getParameter("warehouseId"));
        Date fromDate = parseDateOrNull(request.getParameter("fromDate"));
        Date toDate = parseDateOrNull(request.getParameter("toDate"));
        String reference = request.getParameter("reference");
        String severity = request.getParameter("severity");

        List<AuditLog> logs = auditLogService.searchAuditLogs(
                userId, action, module, warehouseId, fromDate, toDate, reference, severity, 200);
        List<User> users = userService.getAllUsers();
        List<Warehouse> warehouses = warehouseService.getAllWarehouses();

        request.setAttribute("logs", logs);
        request.setAttribute("users", users);
        request.setAttribute("warehouses", warehouses);
        request.setAttribute("paramUserId", userId);
        request.setAttribute("paramAction", action);
        request.setAttribute("paramModule", module);
        request.setAttribute("paramWarehouseId", warehouseId);
        request.setAttribute("paramFromDate", request.getParameter("fromDate"));
        request.setAttribute("paramToDate", request.getParameter("toDate"));
        request.setAttribute("paramReference", reference);
        request.setAttribute("paramSeverity", severity);
        request.setAttribute("activeNav", "audit-logs");

        request.getRequestDispatcher("/WEB-INF/views/audit-logs.jsp").forward(request, response);
    }

    private Integer parseIntOrNull(String v) {
        if (v == null || v.trim().isEmpty()) return null;
        try { return Integer.parseInt(v.trim()); } catch (NumberFormatException e) { return null; }
    }

    private Date parseDateOrNull(String v) {
        if (v == null || v.trim().isEmpty()) return null;
        try { return Date.valueOf(v.trim()); } catch (IllegalArgumentException e) { return null; }
    }
}
