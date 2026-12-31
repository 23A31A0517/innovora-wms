package com.inventory.util;

import com.inventory.model.User;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Centralized Role-Based Access Control (RBAC) and Warehouse Scoping Utility.
 * Single source of truth for route authorization, warehouse boundaries, and action permissions.
 */
public final class AccessControlUtil {

    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_WAREHOUSE_MANAGER = "WAREHOUSE_MANAGER";
    public static final String ROLE_PURCHASE_MANAGER = "PURCHASE_MANAGER";
    public static final String ROLE_INVENTORY_STAFF = "INVENTORY_STAFF";
    public static final String ROLE_VIEWER = "VIEWER";

    private static final Set<String> ALL_VALID_ROLES = new HashSet<>(Arrays.asList(
            ROLE_ADMIN,
            ROLE_WAREHOUSE_MANAGER,
            ROLE_PURCHASE_MANAGER,
            ROLE_INVENTORY_STAFF,
            ROLE_VIEWER
    ));

    private AccessControlUtil() {
    }

    public static User getLoggedInUser(HttpServletRequest request) {
        if (request == null) return null;
        HttpSession session = request.getSession(false);
        if (session == null) return null;
        Object obj = session.getAttribute("loggedInUser");
        return (obj instanceof User) ? (User) obj : null;
    }

    public static String normalizeRole(User user) {
        if (user == null || user.getRole() == null) return "";
        return user.getRole().trim().toUpperCase();
    }

    public static boolean isValidRole(String role) {
        return role != null && ALL_VALID_ROLES.contains(role.trim().toUpperCase());
    }

    public static boolean isAdmin(User user) {
        return ROLE_ADMIN.equals(normalizeRole(user));
    }

    public static boolean isManager(User user) {
        String role = normalizeRole(user);
        return ROLE_WAREHOUSE_MANAGER.equals(role) || ROLE_PURCHASE_MANAGER.equals(role);
    }

    public static boolean isWarehouseManager(User user) {
        return ROLE_WAREHOUSE_MANAGER.equals(normalizeRole(user));
    }

    public static boolean isPurchaseManager(User user) {
        return ROLE_PURCHASE_MANAGER.equals(normalizeRole(user));
    }

    public static boolean isStaff(User user) {
        return ROLE_INVENTORY_STAFF.equals(normalizeRole(user));
    }

    public static boolean isViewer(User user) {
        return ROLE_VIEWER.equals(normalizeRole(user));
    }

    public static boolean isReadOnlyHttpMethod(String method) {
        if (method == null) return false;
        String m = method.trim().toUpperCase();
        return "GET".equals(m) || "HEAD".equals(m);
    }

    /**
     * Checks whether the user is permitted to access the given warehouse ID.
     * ADMIN has global access; all other roles require a matching assigned warehouse.
     */
    public static boolean canAccessWarehouse(User user, int warehouseId) {
        if (user == null || warehouseId <= 0) return false;
        if (isAdmin(user)) return true;
        Integer assigned = user.getWarehouseId();
        return assigned != null && assigned > 0 && assigned == warehouseId;
    }

    /**
     * Resolves the effective warehouse scope for queries.
     * Returns null only for ADMIN when no specific warehouse filter is requested.
     */
    public static Integer resolveScopeWarehouseId(User user, Integer requestedWarehouseId) {
        if (user == null) return -1;
        if (isAdmin(user)) {
            return (requestedWarehouseId != null && requestedWarehouseId > 0) ? requestedWarehouseId : null;
        }
        return (user.getWarehouseId() != null && user.getWarehouseId() > 0) ? user.getWarehouseId() : -1;
    }

    public static boolean hasValidWarehouseAssignment(User user) {
        if (user == null) return false;
        if (isAdmin(user)) return true;
        return user.getWarehouseId() != null && user.getWarehouseId() > 0;
    }

    /**
     * Centralized route-level authorization check invoked by AuthorizationFilter.
     */
    public static boolean isRouteAuthorized(User user, String path, String method) {
        if (user == null || path == null) return false;

        String role = normalizeRole(user);
        if (!isValidRole(role)) return false;

        boolean readOnly = isReadOnlyHttpMethod(method);

        // VIEWER is strictly read-only on all routes
        if (ROLE_VIEWER.equals(role) && !readOnly) {
            return false;
        }

        // Universal personal/utility routes
        if (path.startsWith("/profile")
                || path.startsWith("/change-password")
                || path.startsWith("/support")
                || path.startsWith("/search")) {
            return true;
        }

        // Dashboard (all valid roles land on their role-specific workspace)
        if ("/dashboard".equals(path)) {
            return readOnly;
        }

        // System Settings (ADMIN only)
        if (path.startsWith("/settings")) {
            return ROLE_ADMIN.equals(role);
        }

        // User Access Administration (ADMIN only)
        if (path.startsWith("/admin")) {
            return ROLE_ADMIN.equals(role);
        }

        // System Audit Logs (ADMIN only, append-only read)
        if (path.startsWith("/audit-logs")) {
            return ROLE_ADMIN.equals(role) && readOnly;
        }

        // Purchase Orders: ADMIN has read-only oversight; Managers handle operations
        if (path.startsWith("/orders")) {
            if (ROLE_ADMIN.equals(role) || ROLE_VIEWER.equals(role)) {
                return readOnly;
            }
            return ROLE_WAREHOUSE_MANAGER.equals(role) || ROLE_PURCHASE_MANAGER.equals(role);
        }

        // Suppliers: Managers manage directory; ADMIN & VIEWER have read-only oversight
        if (path.startsWith("/suppliers")) {
            if (ROLE_ADMIN.equals(role) || ROLE_VIEWER.equals(role)) {
                return readOnly;
            }
            return ROLE_WAREHOUSE_MANAGER.equals(role) || ROLE_PURCHASE_MANAGER.equals(role);
        }

        // Shipments: ADMIN & VIEWER have read-only oversight; Managers coordinate shipments
        if (path.startsWith("/shipments")) {
            if (ROLE_ADMIN.equals(role) || ROLE_VIEWER.equals(role)) {
                return readOnly;
            }
            return ROLE_WAREHOUSE_MANAGER.equals(role) || ROLE_PURCHASE_MANAGER.equals(role);
        }

        // Operational Reports: ADMIN, Managers, VIEWER (read-only)
        if (path.startsWith("/reports")) {
            return readOnly && (ROLE_ADMIN.equals(role)
                    || ROLE_WAREHOUSE_MANAGER.equals(role)
                    || ROLE_PURCHASE_MANAGER.equals(role)
                    || ROLE_VIEWER.equals(role));
        }

        // Business Inventory / Inventory Lookup: Staff & Viewer are read-only; Admin & Warehouse Manager can adjust
        if (path.startsWith("/inventory")) {
            if (ROLE_ADMIN.equals(role) || ROLE_WAREHOUSE_MANAGER.equals(role)) {
                return true;
            }
            if (ROLE_INVENTORY_STAFF.equals(role) || ROLE_PURCHASE_MANAGER.equals(role) || ROLE_VIEWER.equals(role)) {
                return readOnly;
            }
            return false;
        }

        // Products: Admin & Warehouse Manager can manage; Staff, Purchase Manager, Viewer read-only
        if (path.startsWith("/products")) {
            if (ROLE_ADMIN.equals(role) || ROLE_WAREHOUSE_MANAGER.equals(role)) {
                return true;
            }
            return readOnly;
        }

        // Stock Transactions / My Activity: Admin & Warehouse Manager can write; Staff & Viewer read-only
        if (path.startsWith("/stock-transactions")) {
            if (ROLE_ADMIN.equals(role) || ROLE_WAREHOUSE_MANAGER.equals(role)) {
                return true;
            }
            if (ROLE_INVENTORY_STAFF.equals(role) || ROLE_VIEWER.equals(role)) {
                return readOnly;
            }
            return false;
        }

        // Transfers: Admin, Warehouse Manager, Inventory Staff
        if (path.startsWith("/transfers")) {
            return ROLE_ADMIN.equals(role)
                    || ROLE_WAREHOUSE_MANAGER.equals(role)
                    || ROLE_INVENTORY_STAFF.equals(role);
        }

        // Stock Counts: Admin, Warehouse Manager, Inventory Staff
        if (path.startsWith("/stock-counts")) {
            return ROLE_ADMIN.equals(role)
                    || ROLE_WAREHOUSE_MANAGER.equals(role)
                    || ROLE_INVENTORY_STAFF.equals(role);
        }

        // Staff Workspace Execution Modules: My Tasks, Receiving, Putaway, Picking & Packing, Dispatch
        if (path.startsWith("/tasks")
                || path.startsWith("/receiving")
                || path.startsWith("/putaway")
                || path.startsWith("/picking")
                || path.startsWith("/dispatch")) {
            return ROLE_INVENTORY_STAFF.equals(role) || ROLE_WAREHOUSE_MANAGER.equals(role);
        }

        return false;
    }

    // Fine-grained domain action helpers
    public static boolean canApprovePurchaseOrder(User user, int orderCreatedBy) {
        if (user == null) return false;
        if (!isManager(user)) return false;
        // Segregation of duties: creator cannot approve their own purchase order request
        return user.getUserId() != orderCreatedBy;
    }

    public static boolean canManagePurchaseOrders(User user) {
        return isManager(user);
    }

    public static boolean canManageSuppliers(User user) {
        return isManager(user);
    }

    public static boolean canManageShipments(User user) {
        return isManager(user);
    }

    public static boolean canAdjustInventory(User user) {
        String role = normalizeRole(user);
        return ROLE_ADMIN.equals(role) || ROLE_WAREHOUSE_MANAGER.equals(role);
    }
}
