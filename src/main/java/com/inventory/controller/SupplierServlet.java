package com.inventory.controller;

import com.inventory.model.PurchaseOrder;
import com.inventory.model.Supplier;
import com.inventory.model.User;
import com.inventory.service.AuditLogService;
import com.inventory.service.NotificationService;
import com.inventory.service.SupplierService;
import com.inventory.util.AccessControlUtil;
import com.inventory.dao.SupplierDAO;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@WebServlet("/suppliers")
public class SupplierServlet extends HttpServlet {

    private SupplierService supplierService;
    private AuditLogService auditLogService;
    private NotificationService notificationService;

    @Override
    public void init() {
        supplierService = new SupplierService();
        auditLogService = new AuditLogService();
        notificationService = new NotificationService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        User user = AccessControlUtil.getLoggedInUser(request);
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        List<Supplier> suppliers = supplierService.getAllSuppliers();
        request.setAttribute("suppliers", suppliers);
        request.setAttribute("canManageSuppliers", AccessControlUtil.canManageSuppliers(user));

        String profileIdStr = request.getParameter("supplierId");
        if (profileIdStr != null && !profileIdStr.trim().isEmpty()) {
            try {
                int supplierId = Integer.parseInt(profileIdStr.trim());
                Supplier selected = supplierService.getSupplierById(supplierId);
                if (selected != null) {
                    Integer scopeWh = AccessControlUtil.resolveScopeWarehouseId(user, null);
                    List<PurchaseOrder> history = supplierService.getSupplierPurchaseHistory(supplierId, scopeWh);
                    List<Map<String, Object>> suppliedProducts = supplierService.getSuppliedProducts(supplierId);
                    request.setAttribute("selectedSupplier", selected);
                    request.setAttribute("supplierHistory", history);
                    request.setAttribute("suppliedProducts", suppliedProducts);
                }
            } catch (NumberFormatException ignored) {}
        }

        request.setAttribute("activeNav", "suppliers");
        request.getRequestDispatcher("/WEB-INF/views/suppliers.jsp").forward(request, response);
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

        if (!AccessControlUtil.canManageSuppliers(user)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN,
                    "Only authorized Managers may submit supplier actions.");
            return;
        }

        String action = request.getParameter("action");

       if ("addSupplier".equals(action)) {
    Supplier supplier = new Supplier();

    supplier.setSupplierName(request.getParameter("supplierName"));
    supplier.setSupplierCode(request.getParameter("supplierCode"));
    supplier.setContactPerson(request.getParameter("contactPerson"));
    supplier.setEmail(request.getParameter("email"));
    supplier.setPhone(request.getParameter("phone"));
    supplier.setAddress(request.getParameter("address"));
    supplier.setPaymentTerms(request.getParameter("paymentTerms"));

    SupplierDAO.InsertResult result = supplierService.addSupplier(supplier);

    if (result == SupplierDAO.InsertResult.SUCCESS) {

        auditLogService.log(
                user.getUserId(),
                user.getName(),
                "CREATE_SUPPLIER",
                "SUPPLIER",
                supplier.getSupplierId(),
                "Registered supplier: " + supplier.getSupplierName()
        );

        response.sendRedirect(request.getContextPath() + "/suppliers?message="
                + URLEncoder.encode(
                        "Supplier added successfully.",
                        StandardCharsets.UTF_8
                ));

    } else {

        String errorMessage;

        switch (result) {
            case DUPLICATE_CODE:
                errorMessage = "This supplier code already exists. Use a different code.";
                break;

            case INVALID_INPUT:
                errorMessage = "Invalid supplier details. Check the supplier name and code.";
                break;

            default:
                errorMessage = "Unable to save supplier due to a database error.";
                break;
        }

        request.setAttribute("error", errorMessage);
        doGet(request, response);
    }

    return;
}

        if ("reportIssue".equals(action)) {
            String supplierIdStr = request.getParameter("supplierId");
            String issueSummary = request.getParameter("issueSummary");
            if (issueSummary == null || issueSummary.trim().isEmpty()) {
                request.setAttribute("error", "Issue summary is required.");
                doGet(request, response);
                return;
            }
            Integer supId = null;
            try { supId = Integer.parseInt(supplierIdStr); } catch (Exception ignored) {}

            auditLogService.log(user.getUserId(), user.getName(), "SUPPLIER_ISSUE", "SUPPLIER", supId,
                    "Reported supplier performance issue: " + issueSummary.trim());
            notificationService.createNotification(null, "ADMIN", "Supplier Issue Reported",
                    "Supplier #" + (supId != null ? supId : "?") + ": " + issueSummary.trim(), "WARNING");

            response.sendRedirect(request.getContextPath() + "/suppliers"
                    + (supId != null ? ("?supplierId=" + supId + "&") : "?")
                    + "message=" + URLEncoder.encode("Supplier performance issue logged for review.", StandardCharsets.UTF_8));
            return;
        }

        if ("requestMasterChange".equals(action)) {
            String supplierIdStr = request.getParameter("supplierId");
            String changeDetails = request.getParameter("changeDetails");
            if (changeDetails == null || changeDetails.trim().isEmpty()) {
                request.setAttribute("error", "Change request details are required.");
                doGet(request, response);
                return;
            }
            Integer supId = null;
            try { supId = Integer.parseInt(supplierIdStr); } catch (Exception ignored) {}

            auditLogService.log(user.getUserId(), user.getName(), "SUPPLIER_CHANGE_REQUEST", "SUPPLIER", supId,
                    "Requested supplier master-data change: " + changeDetails.trim());
            notificationService.createNotification(null, "ADMIN", "Supplier Master-Data Change Request",
                    "Requested by " + user.getName() + ": " + changeDetails.trim(), "SYSTEM");

            response.sendRedirect(request.getContextPath() + "/suppliers"
                    + (supId != null ? ("?supplierId=" + supId + "&") : "?")
                    + "message=" + URLEncoder.encode("Master-data change request submitted to Administrator.", StandardCharsets.UTF_8));
            return;
        }

        response.sendRedirect(request.getContextPath() + "/suppliers");
    }
}
