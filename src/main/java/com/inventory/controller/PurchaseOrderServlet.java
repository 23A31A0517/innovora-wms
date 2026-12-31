package com.inventory.controller;

import com.inventory.model.Product;
import com.inventory.model.PurchaseOrder;
import com.inventory.model.Supplier;
import com.inventory.model.User;
import com.inventory.model.Warehouse;
import com.inventory.service.AuditLogService;
import com.inventory.service.ProductService;
import com.inventory.service.PurchaseOrderService;
import com.inventory.service.SupplierService;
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
import java.time.LocalDate;
import java.util.List;

@WebServlet("/orders")
public class PurchaseOrderServlet extends HttpServlet {

    private PurchaseOrderService purchaseOrderService;
    private SupplierService supplierService;
    private ProductService productService;
    private WarehouseService warehouseService;
    private AuditLogService auditLogService;

    @Override
    public void init() {
        purchaseOrderService = new PurchaseOrderService();
        supplierService = new SupplierService();
        productService = new ProductService();
        warehouseService = new WarehouseService();
        auditLogService = new AuditLogService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        User user = AccessControlUtil.getLoggedInUser(request);
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        if (!AccessControlUtil.isAdmin(user) && !AccessControlUtil.hasValidWarehouseAssignment(user)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Your account has no valid warehouse assignment.");
            return;
        }

        String statusFilter = request.getParameter("status");
        Integer scopeWarehouseId = AccessControlUtil.resolveScopeWarehouseId(user, parseOptionalInt(request.getParameter("warehouseId")));

        List<PurchaseOrder> orders = purchaseOrderService.findPurchaseOrders(scopeWarehouseId, statusFilter);
        List<Supplier> suppliers = supplierService.getAllSuppliers();
        List<Product> products = productService.getAllProducts();
        List<Warehouse> warehouses = warehouseService.getActiveWarehouses();

        request.setAttribute("orders", orders);
        request.setAttribute("suppliers", suppliers);
        request.setAttribute("products", products);
        request.setAttribute("warehouses", warehouses);
        request.setAttribute("paramStatus", statusFilter);
        request.setAttribute("canManageOrders", AccessControlUtil.canManagePurchaseOrders(user));
        request.setAttribute("activeNav", "orders");

        request.getRequestDispatcher("/WEB-INF/views/orders.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");
        User user = AccessControlUtil.getLoggedInUser(request);
        if (user == null) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Please log in.");
            return;
        }

        if (!AccessControlUtil.canManagePurchaseOrders(user)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN,
                    "Read-only oversight: only authorized Managers can process purchase orders.");
            return;
        }

        String action = request.getParameter("action");

        try {
            if ("createOrder".equals(action)) {
                int supplierId = Integer.parseInt(request.getParameter("supplierId"));
                int requestedWarehouseId = Integer.parseInt(request.getParameter("warehouseId"));
                int productId = Integer.parseInt(request.getParameter("productId"));
                int quantity = Integer.parseInt(request.getParameter("quantity"));
                double unitPrice = Double.parseDouble(request.getParameter("unitPrice"));
                String submitMode = request.getParameter("submitMode");
                String expectedDateStr = request.getParameter("expectedDate");
                String notes = request.getParameter("notes");

                if (!AccessControlUtil.canAccessWarehouse(user, requestedWarehouseId)) {
                    response.sendError(HttpServletResponse.SC_FORBIDDEN, "You cannot create an order for that warehouse.");
                    return;
                }

                LocalDate expectedDate = (expectedDateStr != null && !expectedDateStr.isBlank())
                        ? LocalDate.parse(expectedDateStr.trim()) : null;
                String initialStatus = "SUBMIT".equalsIgnoreCase(submitMode) ? "SUBMITTED" : "DRAFT";

                boolean success = purchaseOrderService.createPurchaseOrder(
                        supplierId, requestedWarehouseId, productId, quantity,
                        unitPrice, user.getUserId(), initialStatus, expectedDate, notes);

                if (success) {
                    auditLogService.log(user.getUserId(), user.getName(), "CREATE_PO", "PURCHASE_ORDER", null,
                            "Created PO (" + initialStatus + ") for warehouse #" + requestedWarehouseId + ", qty=" + quantity);
                    redirectMsg(request, response, "Purchase order created (" + initialStatus + ").", false);
                } else {
                    redirectMsg(request, response, "Purchase order creation failed. Verify fields.", true);
                }
                return;
            }

            int purchaseOrderId = Integer.parseInt(request.getParameter("purchaseOrderId"));
            PurchaseOrder existing = purchaseOrderService.getPurchaseOrderById(purchaseOrderId);
            if (existing == null || !AccessControlUtil.canAccessWarehouse(user, existing.getWarehouseId())) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN, "You cannot access or modify that purchase order.");
                return;
            }

            if ("editOrder".equals(action)) {
                int supplierId = Integer.parseInt(request.getParameter("supplierId"));
                int productId = Integer.parseInt(request.getParameter("productId"));
                int quantity = Integer.parseInt(request.getParameter("quantity"));
                double unitPrice = Double.parseDouble(request.getParameter("unitPrice"));
                String expectedDateStr = request.getParameter("expectedDate");
                String notes = request.getParameter("notes");
                LocalDate expectedDate = (expectedDateStr != null && !expectedDateStr.isBlank())
                        ? LocalDate.parse(expectedDateStr.trim()) : null;

                boolean success = purchaseOrderService.updateDraftPurchaseOrder(
                        purchaseOrderId, supplierId, productId, quantity, unitPrice, expectedDate, notes);
                if (success) {
                    auditLogService.log(user.getUserId(), user.getName(), "EDIT_PO", "PURCHASE_ORDER", purchaseOrderId,
                            "Updated draft PO #" + purchaseOrderId);
                    redirectMsg(request, response, "Draft purchase order updated.", false);
                } else {
                    redirectMsg(request, response, "Only draft purchase orders can be edited.", true);
                }
                return;
            }

            if ("submitOrder".equals(action)) {
                boolean success = purchaseOrderService.submitPurchaseOrder(purchaseOrderId);
                if (success) {
                    auditLogService.log(user.getUserId(), user.getName(), "SUBMIT_PO", "PURCHASE_ORDER", purchaseOrderId,
                            "Submitted PO #" + purchaseOrderId + " for approval");
                    redirectMsg(request, response, "Purchase order submitted for approval.", false);
                } else {
                    redirectMsg(request, response, "Order could not be submitted from its current status.", true);
                }
                return;
            }

            if ("approveOrder".equals(action)) {
                if (!AccessControlUtil.canApprovePurchaseOrder(user, existing.getCreatedBy())) {
                    response.sendError(HttpServletResponse.SC_FORBIDDEN,
                            "Segregation of duties violation: you cannot approve a purchase order you created.");
                    return;
                }
                boolean success = purchaseOrderService.approvePurchaseOrder(purchaseOrderId, user.getUserId());
                if (success) {
                    auditLogService.log(user.getUserId(), user.getName(), "APPROVE_PO", "PURCHASE_ORDER", purchaseOrderId,
                            "Approved PO #" + purchaseOrderId);
                    redirectMsg(request, response, "Purchase order approved.", false);
                } else {
                    redirectMsg(request, response, "Approval failed. Verify order state and creator.", true);
                }
                return;
            }

            if ("rejectOrder".equals(action)) {
                if (!AccessControlUtil.canApprovePurchaseOrder(user, existing.getCreatedBy())) {
                    response.sendError(HttpServletResponse.SC_FORBIDDEN,
                            "You cannot reject your own purchase order request.");
                    return;
                }
                String reason = request.getParameter("reason");
                boolean success = purchaseOrderService.rejectPurchaseOrder(purchaseOrderId, reason);
                if (success) {
                    auditLogService.log(user.getUserId(), user.getName(), "REJECT_PO", "PURCHASE_ORDER", purchaseOrderId,
                            "Rejected PO #" + purchaseOrderId + ": " + (reason != null ? reason : ""));
                    redirectMsg(request, response, "Purchase order rejected.", false);
                } else {
                    redirectMsg(request, response, "Rejection failed for current order status.", true);
                }
                return;
            }

            if ("cancelOrder".equals(action)) {
                boolean success = purchaseOrderService.cancelPurchaseOrder(purchaseOrderId);
                if (success) {
                    auditLogService.log(user.getUserId(), user.getName(), "CANCEL_PO", "PURCHASE_ORDER", purchaseOrderId,
                            "Cancelled PO #" + purchaseOrderId);
                    redirectMsg(request, response, "Purchase order cancelled.", false);
                } else {
                    redirectMsg(request, response, "Cannot cancel an order that is already received or closed.", true);
                }
                return;
            }


            redirectMsg(request, response, "Invalid purchase order action.", true);

        } catch (Exception e) {
            redirectMsg(request, response, "Invalid input parameters.", true);
        }
    }

    private Integer parseOptionalInt(String val) {
        if (val == null || val.trim().isEmpty()) return null;
        try {
            return Integer.parseInt(val.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }


    private void redirectMsg(HttpServletRequest req, HttpServletResponse resp, String msg, boolean isError) throws IOException {
        String param = isError ? "error=" : "message=";
        resp.sendRedirect(req.getContextPath() + "/orders?" + param + URLEncoder.encode(msg, StandardCharsets.UTF_8));
    }
}


