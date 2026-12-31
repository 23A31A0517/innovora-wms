package com.inventory.controller;

import com.inventory.model.User;
import com.inventory.model.Warehouse;
import com.inventory.service.AuditLogService;
import com.inventory.service.UserService;
import com.inventory.service.WarehouseService;
import com.inventory.util.AccessControlUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

@WebServlet("/admin")
public class AdminServlet extends HttpServlet {

    private UserService userService;
    private WarehouseService warehouseService;
    private AuditLogService auditLogService;

    @Override
    public void init() {
        userService = new UserService();
        warehouseService = new WarehouseService();
        auditLogService = new AuditLogService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        List<User> users = userService.getAllUsers();
        List<Warehouse> warehouses = warehouseService.getAllWarehouses();

        request.setAttribute("users", users);
        request.setAttribute("warehouses", warehouses);
        request.setAttribute("activeNav", "admin");

        request.getRequestDispatcher("/WEB-INF/views/admin.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");
        User adminUser = AccessControlUtil.getLoggedInUser(request);

        if (adminUser == null || !AccessControlUtil.isAdmin(adminUser)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Admin permission required");
            return;
        }

        String action = request.getParameter("action");

        try {
            if ("createUser".equals(action)) {
                String name = request.getParameter("name");
                String email = request.getParameter("email");
                String password = request.getParameter("password");
                String role = request.getParameter("role");
                Integer warehouseId = parseWarehouseId(request.getParameter("warehouseId"));
                boolean status = "1".equals(request.getParameter("status")) || "true".equalsIgnoreCase(request.getParameter("status"));

                if (!AccessControlUtil.isValidRole(role)) {
                    request.setAttribute("error", "Invalid role selected.");
                    doGet(request, response);
                    return;
                }
                if (!AccessControlUtil.ROLE_ADMIN.equals(role) && (warehouseId == null || warehouseId <= 0)) {
                    request.setAttribute("error", "Non-admin users must be assigned to a warehouse.");
                    doGet(request, response);
                    return;
                }

                boolean success = userService.createUser(name, email, password, role, warehouseId, status);
                if (success) {
                    auditLogService.logExtended(adminUser.getUserId(), adminUser.getName(), "CREATE_USER", "USER", "USER",
                            null, warehouseId, "INFO", null, role + " (Active=" + status + ")",
                            "Created user: " + email + " (" + role + ")");
                    response.sendRedirect(request.getContextPath() + "/admin?message="
                            + URLEncoder.encode("User created successfully", StandardCharsets.UTF_8));
                    return;
                } else {
                    request.setAttribute("error", "Failed to create user. Ensure email is unique and password has at least 6 characters.");
                }

            } else if ("updateUser".equals(action)) {
                int userId = Integer.parseInt(request.getParameter("userId"));
                String name = request.getParameter("name");
                String email = request.getParameter("email");
                String role = request.getParameter("role");
                Integer warehouseId = parseWarehouseId(request.getParameter("warehouseId"));
                boolean status = "1".equals(request.getParameter("status")) || "true".equalsIgnoreCase(request.getParameter("status"));

                if (!AccessControlUtil.isValidRole(role)) {
                    request.setAttribute("error", "Invalid role selected.");
                    doGet(request, response);
                    return;
                }

                // Prevent self-demotion or self-deactivation
                if (adminUser.getUserId() == userId && (!AccessControlUtil.ROLE_ADMIN.equals(role) || !status)) {
                    request.setAttribute("error", "You cannot demote or deactivate your own administrator account.");
                    doGet(request, response);
                    return;
                }

                if (!AccessControlUtil.ROLE_ADMIN.equals(role) && (warehouseId == null || warehouseId <= 0)) {
                    request.setAttribute("error", "Non-admin users must be assigned to a warehouse.");
                    doGet(request, response);
                    return;
                }

                User existing = userService.findById(userId);
                String prevState = existing != null
                        ? (existing.getRole() + " | WH=" + existing.getWarehouseId() + " | Active=" + existing.isStatus())
                        : "UNKNOWN";
                String newState = role + " | WH=" + warehouseId + " | Active=" + status;

                boolean success = userService.updateUser(userId, name, email, role, warehouseId, status);
                if (success) {
                    auditLogService.logExtended(adminUser.getUserId(), adminUser.getName(), "UPDATE_USER", "USER", "USER",
                            userId, warehouseId, "WARNING", prevState, newState,
                            "Updated user access for " + email);
                    response.sendRedirect(request.getContextPath() + "/admin?message="
                            + URLEncoder.encode("User updated successfully", StandardCharsets.UTF_8));
                    return;
                } else {
                    request.setAttribute("error", "Failed to update user. Please verify user details.");
                }

            } else if ("toggleUserStatus".equals(action)) {
                int userId = Integer.parseInt(request.getParameter("userId"));
                boolean targetStatus = "1".equals(request.getParameter("status")) || "true".equalsIgnoreCase(request.getParameter("status"));

                if (adminUser.getUserId() == userId && !targetStatus) {
                    request.setAttribute("error", "You cannot deactivate your own active administrator account.");
                    doGet(request, response);
                    return;
                }

                User target = userService.findById(userId);
                if (target != null) {
                    String prev = target.isStatus() ? "ACTIVE" : "DISABLED";
                    String next = targetStatus ? "ACTIVE" : "DISABLED";
                    boolean ok = userService.updateUser(userId, target.getName(), target.getEmail(),
                            target.getRole(), target.getWarehouseId(), targetStatus);
                    if (ok) {
                        auditLogService.logExtended(adminUser.getUserId(), adminUser.getName(),
                                targetStatus ? "ACTIVATE_USER" : "DEACTIVATE_USER", "USER", "USER",
                                userId, target.getWarehouseId(), "WARNING", prev, next,
                                (targetStatus ? "Activated" : "Deactivated") + " user account: " + target.getEmail());
                        response.sendRedirect(request.getContextPath() + "/admin?message="
                                + URLEncoder.encode("User status updated.", StandardCharsets.UTF_8));
                        return;
                    }
                }
                request.setAttribute("error", "Failed to update user status.");

            } else if ("resetPassword".equals(action)) {
                int userId = Integer.parseInt(request.getParameter("userId"));
                String newPassword = request.getParameter("newPassword");

                boolean success = userService.resetPassword(userId, newPassword);
                if (success) {
                    auditLogService.logExtended(adminUser.getUserId(), adminUser.getName(), "RESET_PASSWORD", "USER", "USER",
                            userId, null, "WARNING", null, null,
                            "Administrator reset password for user ID #" + userId);
                    response.sendRedirect(request.getContextPath() + "/admin?message="
                            + URLEncoder.encode("Password reset successfully", StandardCharsets.UTF_8));
                    return;
                } else {
                    request.setAttribute("error", "Password reset failed. Password must be at least 6 characters.");
                }

            } else if ("createWarehouse".equals(action)) {
                String name = request.getParameter("warehouseName");
                String location = request.getParameter("location");
                boolean status = "1".equals(request.getParameter("status")) || "true".equalsIgnoreCase(request.getParameter("status"));

                boolean success = warehouseService.createWarehouse(name, location, status);
                if (success) {
                    auditLogService.logExtended(adminUser.getUserId(), adminUser.getName(), "CREATE_WAREHOUSE", "WAREHOUSE", "WAREHOUSE",
                            null, null, "INFO", null, name + " (" + location + ")",
                            "Created warehouse: " + name + " in " + location);
                    response.sendRedirect(request.getContextPath() + "/admin?message="
                            + URLEncoder.encode("Warehouse created successfully", StandardCharsets.UTF_8));
                    return;
                } else {
                    request.setAttribute("error", "Failed to create warehouse. Name and location are required.");
                }
            }

        } catch (Exception e) {
            getServletContext().log("Admin action failed", e);
            request.setAttribute("error", "Unable to complete administrative action. Please verify inputs.");
        }

        doGet(request, response);
    }

    private Integer parseWarehouseId(String warehouseStr) {
        if (warehouseStr != null && !warehouseStr.trim().isEmpty() && !"-1".equals(warehouseStr.trim())) {
            return Integer.parseInt(warehouseStr.trim());
        }
        return null;
    }
}
