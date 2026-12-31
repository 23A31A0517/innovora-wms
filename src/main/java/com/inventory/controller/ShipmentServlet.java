package com.inventory.controller;

import com.inventory.model.PurchaseOrder;
import com.inventory.model.PurchaseOrderItem;
import com.inventory.model.Product;
import com.inventory.model.Shipment;
import com.inventory.model.ShipmentItem;
import com.inventory.model.Supplier;
import com.inventory.model.User;
import com.inventory.model.Warehouse;
import com.inventory.service.AuditLogService;
import com.inventory.service.PurchaseOrderService;
import com.inventory.service.ProductService;
import com.inventory.service.ShipmentService;
import com.inventory.service.SupplierService;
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
import java.sql.Date;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Comparator;
import java.util.stream.Collectors;

@WebServlet("/shipments")
public class ShipmentServlet extends HttpServlet {

    private ShipmentService shipmentService;
    private WarehouseService warehouseService;
    private SupplierService supplierService;
    private PurchaseOrderService purchaseOrderService;
    private ProductService productService;
    private UserService userService;
    private AuditLogService auditLogService;

    @Override
    public void init() {
        shipmentService = new ShipmentService();
        warehouseService = new WarehouseService();
        supplierService = new SupplierService();
        purchaseOrderService = new PurchaseOrderService();
        productService = new ProductService();
        userService = new UserService();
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

        try {
            Integer requestedWh = parseOptionalInt(request.getParameter("warehouseId"));
            Integer scopeWarehouseId = AccessControlUtil.resolveScopeWarehouseId(user, requestedWh);
            String type = request.getParameter("type");
            Integer supplierId = parseOptionalInt(request.getParameter("supplierId"));
            String status = request.getParameter("status");
            String expectedDateStr = request.getParameter("expectedDate");
            boolean delayedOnly = "true".equalsIgnoreCase(request.getParameter("delayed"));

            Date expectedDate = (expectedDateStr != null && !expectedDateStr.isBlank())
                    ? Date.valueOf(expectedDateStr.trim()) : null;

            List<Shipment> shipments = shipmentService.findShipments(
                    scopeWarehouseId, type, supplierId, status, expectedDate, delayedOnly);

            List<Warehouse> warehouses = warehouseService.getActiveWarehouses();
            List<Supplier> suppliers = supplierService.getAllSuppliers();
            Map<Integer, PurchaseOrder> eligibleOrdersById = new LinkedHashMap<>();
            String[] eligibleStatuses = {"APPROVED", "ORDERED", "PARTIALLY_RECEIVED"};

            for (String eligibleStatus : eligibleStatuses) {
                List<PurchaseOrder> matchingOrders =
                        purchaseOrderService.findPurchaseOrders(scopeWarehouseId, eligibleStatus);

                if (matchingOrders != null) {
                    for (PurchaseOrder po : matchingOrders) {
                        eligibleOrdersById.putIfAbsent(po.getPurchaseOrderId(), po);
                    }
                }
            }

            List<PurchaseOrder> candidateOrders = new ArrayList<>(eligibleOrdersById.values());
            candidateOrders.sort(Comparator.comparingInt(PurchaseOrder::getPurchaseOrderId).reversed());

            List<PurchaseOrder> openOrders = new ArrayList<>();
            Map<Integer, List<PurchaseOrderItem>> allocatableItemsByPo = new LinkedHashMap<>();

            for (PurchaseOrder po : candidateOrders) {
                List<PurchaseOrderItem> allocatableItems =
                        shipmentService.getAllocatablePurchaseOrderItems(
                                po.getPurchaseOrderId(), po.getWarehouseId());

                List<PurchaseOrderItem> remainingItems = allocatableItems == null
                        ? new ArrayList<>()
                        : allocatableItems.stream()
                                .filter(item -> item.getRemainingAllocatableQuantity() > 0)
                                .collect(Collectors.toList());

                if (!remainingItems.isEmpty()) {
                    openOrders.add(po);
                    allocatableItemsByPo.put(po.getPurchaseOrderId(), remainingItems);
                }
            }

            List<Product> activeProducts = productService.getActiveProducts();
            List<User> staffUsers = userService.getAllUsers().stream()
                    .filter(u -> u.isStatus() && "INVENTORY_STAFF".equals(u.getRole())
                            && (scopeWarehouseId == null || (u.getWarehouseId() != null && u.getWarehouseId().equals(scopeWarehouseId))))
                    .collect(Collectors.toList());

            request.setAttribute("shipments", shipments);
            request.setAttribute("warehouses", warehouses);
            request.setAttribute("suppliers", suppliers);
            request.setAttribute("openOrders", openOrders);
            request.setAttribute("allocatableItemsByPo", allocatableItemsByPo);
            request.setAttribute("activeProducts", activeProducts);
            request.setAttribute("staffUsers", staffUsers);
            request.setAttribute("canManageShipments", AccessControlUtil.canManageShipments(user));

            request.setAttribute("paramType", type);
            request.setAttribute("paramWarehouseId", scopeWarehouseId);
            request.setAttribute("paramSupplierId", supplierId);
            request.setAttribute("paramStatus", status);
            request.setAttribute("paramExpectedDate", expectedDateStr);
            request.setAttribute("paramDelayed", delayedOnly);
            request.setAttribute("activeNav", "shipments");

            request.getRequestDispatcher("/WEB-INF/views/shipments.jsp").forward(request, response);

        } catch (Exception e) {
            getServletContext().log("Error loading shipments", e);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Unable to load shipments.");
        }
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

        if (!AccessControlUtil.canManageShipments(user)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN,
                    "Read-only oversight: only authorized Managers can schedule or update shipments.");
            return;
        }

        String action = request.getParameter("action");

        try {
            if ("createShipment".equals(action)) {
                int warehouseId = parseRequiredPositiveInt(
                        request.getParameter("warehouseId"), "Warehouse");
                if (!AccessControlUtil.canAccessWarehouse(user, warehouseId)) {
                    response.sendError(HttpServletResponse.SC_FORBIDDEN, "Unauthorized warehouse scope.");
                    return;
                }

                String shipmentType = request.getParameter("shipmentType");
                if (shipmentType == null) {
                    throw new IllegalArgumentException("Shipment type is required.");
                }
                shipmentType = shipmentType.trim().toUpperCase(java.util.Locale.ROOT);
                if (!"INBOUND".equals(shipmentType) && !"OUTBOUND".equals(shipmentType)) {
                    throw new IllegalArgumentException("Invalid shipment type.");
                }

                String rawPoId = request.getParameter("purchaseOrderId");
                Integer poId = parseOptionalInt(rawPoId);
                if (rawPoId != null && !rawPoId.isBlank() && poId == null) {
                    throw new IllegalArgumentException("Invalid purchase order selection.");
                }

                Shipment shipment = new Shipment();
                shipment.setPurchaseOrderId(poId);
                shipment.setWarehouseId(warehouseId);
                shipment.setShipmentType(shipmentType);
                shipment.setStatus("INBOUND".equals(shipmentType) ? "EXPECTED" : "ORDER_ALLOCATED");
                shipment.setTrackingNumber(request.getParameter("trackingNumber"));
                shipment.setCarrier(request.getParameter("carrier"));
                shipment.setNotes(request.getParameter("notes"));

                String expectedDateStr = request.getParameter("expectedDate");
                if (expectedDateStr != null && !expectedDateStr.isBlank()) {
                    shipment.setExpectedDate(Date.valueOf(expectedDateStr.trim()));
                }
                String shippedDateStr = request.getParameter("shippedDate");
                if (shippedDateStr != null && !shippedDateStr.isBlank()) {
                    shipment.setShippedDate(Date.valueOf(shippedDateStr.trim()));
                }
                shipment.setAssignedTo(parseOptionalInt(request.getParameter("assignedTo")));
                shipment.setCreatedBy(user.getUserId());

                if ("INBOUND".equals(shipmentType)) {
                    String[] poLineValues = request.getParameterValues("purchaseOrderItemId[]");
                    String[] productValues = request.getParameterValues("productId[]");
                    String[] quantityValues = request.getParameterValues("expectedQuantity[]");

                    if (poLineValues == null || productValues == null || quantityValues == null
                            || poLineValues.length == 0
                            || poLineValues.length != productValues.length
                            || poLineValues.length != quantityValues.length) {
                        throw new IllegalArgumentException("Add at least one complete inbound shipment line.");
                    }

                    Map<Integer, PurchaseOrderItem> allocatableById = new LinkedHashMap<>();
                    if (poId != null) {
                        List<PurchaseOrderItem> allocatable =
                                shipmentService.getAllocatablePurchaseOrderItems(poId, warehouseId);
                        if (allocatable != null) {
                            for (PurchaseOrderItem line : allocatable) {
                                allocatableById.put(line.getPurchaseOrderItemId(), line);
                            }
                        }
                    }

                    List<com.inventory.model.ShipmentItem> shipmentItems = new ArrayList<>();
                    for (int i = 0; i < quantityValues.length; i++) {
                        int quantity = parseRequiredPositiveInt(
                                quantityValues[i], "Quantity on inbound line " + (i + 1));

                        com.inventory.model.ShipmentItem item =
                                new com.inventory.model.ShipmentItem();
                        item.setExpectedQuantity(quantity);

                        String poLineValue = poLineValues[i] == null ? "" : poLineValues[i].trim();
                        if (poId != null) {
                            int poLineId = parseRequiredPositiveInt(
                                    poLineValue, "Purchase-order line on row " + (i + 1));
                            PurchaseOrderItem poLine = allocatableById.get(poLineId);
                            if (poLine == null) {
                                throw new IllegalArgumentException(
                                        "The selected purchase-order line is not allocatable for this warehouse.");
                            }
                            if (quantity > poLine.getRemainingAllocatableQuantity()) {
                                throw new IllegalArgumentException(
                                        "Quantity exceeds the remaining allocatable amount for "
                                                + poLine.getProductName() + ".");
                            }
                            item.setPurchaseOrderItemId(poLineId);
                            item.setProductId(poLine.getProductId());
                        } else {
                            if (!poLineValue.isEmpty()) {
                                throw new IllegalArgumentException(
                                        "Standalone shipment lines cannot reference purchase-order lines.");
                            }
                            int productId = parseRequiredPositiveInt(
                                    productValues[i], "Product on inbound row " + (i + 1));
                            item.setProductId(productId);
                        }

                        shipmentItems.add(item);
                    }

                    shipment.setItems(shipmentItems);
                    shipmentService.createInboundShipment(shipment);
                } else {
                    // Preserve the existing outbound creation path.
                    shipmentService.createShipment(shipment);
                }

                auditLogService.log(user.getUserId(), user.getName(), "CREATE_SHIPMENT", "SHIPMENT", null,
                        "Scheduled " + shipmentType + " shipment for warehouse #" + warehouseId);

                redirectMsg(request, response, "Shipment scheduled successfully.", false);
                return;
            }

            int shipmentId = Integer.parseInt(request.getParameter("shipmentId"));
            Shipment existing = shipmentService.getShipmentById(shipmentId);
            if (existing == null || !AccessControlUtil.canAccessWarehouse(user, existing.getWarehouseId())) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN, "Unauthorized shipment access.");
                return;
            }

            if ("transitionStatus".equals(action)) {
                String targetStatus = request.getParameter("targetStatus");
                // Do not allow bypassing receiving verification via generic status jump
                if ("RECEIVED".equalsIgnoreCase(targetStatus)) {
                    redirectMsg(request, response, "Use the Receiving workflow to verify quantities before marking received.", true);
                    return;
                }
                Integer assignedTo = parseOptionalInt(request.getParameter("assignedTo"));
                boolean updated = shipmentService.transitionStatus(shipmentId, targetStatus, assignedTo);
                if (updated) {
                    auditLogService.log(user.getUserId(), user.getName(), "SHIPMENT_STATUS", "SHIPMENT", shipmentId,
                            "Shipment #" + shipmentId + " transitioned from " + existing.getStatus() + " to " + targetStatus);
                    redirectMsg(request, response, "Shipment #" + shipmentId + " updated to " + targetStatus + ".", false);
                } else {
                    redirectMsg(request, response, "Invalid shipment transition.", true);
                }
                return;
            }

            if ("assignStaff".equals(action)) {
                int staffId = Integer.parseInt(request.getParameter("assignedTo"));
                boolean ok = shipmentService.assignStaff(shipmentId, staffId);
                if (ok) {
                    auditLogService.log(user.getUserId(), user.getName(), "ASSIGN_SHIPMENT", "SHIPMENT", shipmentId,
                            "Assigned shipment #" + shipmentId + " to user #" + staffId);
                    redirectMsg(request, response, "Receiving/dispatch responsibility assigned.", false);
                } else {
                    redirectMsg(request, response, "Assignment requires migration 003 or valid staff ID.", true);
                }
                return;
            }

            redirectMsg(request, response, "Unknown shipment action.", true);
        } catch (IllegalArgumentException e) {
            redirectMsg(request, response, "Error processing shipment: " + e.getMessage(), true);
        } catch (Exception e) {
            getServletContext().log("Unexpected error processing shipment action: " + action, e);
            redirectMsg(request, response,
                    "Unable to process the shipment due to an internal error. Please try again.", true);
        }
    }


    private int parseRequiredPositiveInt(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
        try {
            int parsed = Integer.parseInt(value.trim());
            if (parsed <= 0) {
                throw new IllegalArgumentException(fieldName + " must be greater than zero.");
            }
            return parsed;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(fieldName + " must be a valid whole number.");
        }
    }
    private Integer parseOptionalInt(String value) {
        if (value == null || value.trim().isEmpty()) return null;
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void redirectMsg(HttpServletRequest req, HttpServletResponse resp, String msg, boolean err) throws IOException {
        resp.sendRedirect(req.getContextPath() + "/shipments?" + (err ? "error=" : "message=")
                + URLEncoder.encode(msg, StandardCharsets.UTF_8));
    }
}

