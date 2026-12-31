package com.inventory.controller;

import com.inventory.model.OrderReservation;
import com.inventory.model.Product;
import com.inventory.model.PurchaseOrder;
import com.inventory.model.Shipment;
import com.inventory.model.Transfer;
import com.inventory.model.User;
import com.inventory.model.WarehouseTask;
import com.inventory.service.AuditLogService;
import com.inventory.service.DashboardService;
import com.inventory.service.OrderReservationService;
import com.inventory.service.ProductService;
import com.inventory.service.PurchaseOrderService;
import com.inventory.service.ShipmentService;
import com.inventory.service.StaffOperationsService;
import com.inventory.service.TransferService;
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
import java.util.stream.Collectors;

@WebServlet(urlPatterns = {"/tasks", "/receiving", "/putaway", "/picking", "/dispatch"})
public class StaffOperationsServlet extends HttpServlet {

    private DashboardService dashboardService;
    private ShipmentService shipmentService;
    private PurchaseOrderService purchaseOrderService;
    private OrderReservationService reservationService;
    private TransferService transferService;
    private ProductService productService;
    private StaffOperationsService staffOperationsService;
    private AuditLogService auditLogService;

    @Override
    public void init() {
        dashboardService = new DashboardService();
        shipmentService = new ShipmentService();
        purchaseOrderService = new PurchaseOrderService();
        reservationService = new OrderReservationService();
        transferService = new TransferService();
        productService = new ProductService();
        staffOperationsService = new StaffOperationsService();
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
        if (user.getWarehouseId() == null || user.getWarehouseId() <= 0) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Assigned warehouse required.");
            return;
        }

        int warehouseId = user.getWarehouseId();
        String path = request.getServletPath();

        try {
            if ("/tasks".equals(path)) {
                List<WarehouseTask> tasks = dashboardService.getStaffTaskQueue(warehouseId, user.getUserId());
                request.setAttribute("tasks", tasks);
                request.setAttribute("activeNav", "tasks");
                request.getRequestDispatcher("/WEB-INF/views/staff-tasks.jsp").forward(request, response);
                return;
            }

            if ("/receiving".equals(path)) {
    List<Shipment> inboundShipments = shipmentService
            .findShipments(warehouseId, "INBOUND", null, null, null, false)
            .stream()
            .filter(s -> !"RECEIVED".equals(s.getStatus())
                    && !"PUTAWAY".equals(s.getStatus())
                    && !"DELIVERED".equals(s.getStatus())
                    && !"CANCELLED".equals(s.getStatus()))
            .collect(Collectors.toList());

    // Load the individual product lines for every inbound shipment.
    for (Shipment shipment : inboundShipments) {
        shipment.setItems(
                shipmentService.getShipmentItems(shipment.getShipmentId()));
    }

    request.setAttribute("inboundShipments", inboundShipments);
    request.setAttribute("activeNav", "receiving");

    request.getRequestDispatcher(
            "/WEB-INF/views/receiving.jsp").forward(request, response);
    return;
}

            if ("/putaway".equals(path)) {
                List<Shipment> putawayShipments = shipmentService.findShipments(warehouseId, "INBOUND", null, null, null, false)
                        .stream()
                        .filter(s -> "RECEIVED".equals(s.getStatus()) || "DELIVERED".equals(s.getStatus()))
                        .collect(Collectors.toList());
                request.setAttribute("putawayShipments", putawayShipments);
                request.setAttribute("activeNav", "putaway");
                request.getRequestDispatcher("/WEB-INF/views/putaway.jsp").forward(request, response);
                return;
            }

            if ("/picking".equals(path)) {
                List<OrderReservation> reservations = reservationService.getAllReservations(warehouseId)
                        .stream()
                        .filter(r -> "RESERVED".equals(r.getStatus()))
                        .map(r -> {
                            OrderReservation detailed = reservationService.findByOrderReference(r.getOrderReference());
                            return detailed != null ? detailed : r;
                        })
                        .collect(Collectors.toList());
                List<Shipment> outboundShipments = shipmentService.findShipments(warehouseId, "OUTBOUND", null, null, null, false)
                        .stream()
                        .filter(s -> "ORDER_ALLOCATED".equals(s.getStatus()) || "CREATED".equals(s.getStatus())
                                || "PICKING".equals(s.getStatus()) || "PACKING".equals(s.getStatus()))
                        .collect(Collectors.toList());

                request.setAttribute("reservations", reservations);
                request.setAttribute("outboundShipments", outboundShipments);
                request.setAttribute("activeNav", "picking");
                request.getRequestDispatcher("/WEB-INF/views/picking.jsp").forward(request, response);
                return;
            }

            if ("/dispatch".equals(path)) {
                List<OrderReservation> reservations = reservationService.getAllReservations(warehouseId)
                        .stream()
                        .filter(r -> "RESERVED".equals(r.getStatus()))
                        .collect(Collectors.toList());
                List<Transfer> outboundTransfers = transferService.getAllTransfers(warehouseId)
                        .stream()
                        .filter(t -> t.getSourceWarehouseId() == warehouseId
                                && ("APPROVED".equals(t.getStatus()) || "CREATED".equals(t.getStatus())))
                        .collect(Collectors.toList());
                List<Shipment> outboundShipments = shipmentService.findShipments(warehouseId, "OUTBOUND", null, null, null, false)
                        .stream()
                        .filter(s -> !"DISPATCHED".equals(s.getStatus()) && !"DELIVERED".equals(s.getStatus())
                                && !"CANCELLED".equals(s.getStatus()))
                        .collect(Collectors.toList());

                request.setAttribute("reservations", reservations);
                request.setAttribute("outboundTransfers", outboundTransfers);
                request.setAttribute("outboundShipments", outboundShipments);
                request.setAttribute("activeNav", "dispatch");
                request.getRequestDispatcher("/WEB-INF/views/dispatch.jsp").forward(request, response);
            }
        } catch (Exception e) {
            getServletContext().log("Error in staff operations", e);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Unable to load operational queue.");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");
        User user = AccessControlUtil.getLoggedInUser(request);
        if (user == null || user.getWarehouseId() == null || user.getWarehouseId() <= 0) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Warehouse assignment required.");
            return;
        }

        int warehouseId = user.getWarehouseId();
        String path = request.getServletPath();
        String action = request.getParameter("action");

        try {
            if ("completeTask".equals(action)) {
                int taskId = Integer.parseInt(request.getParameter("taskId"));
                boolean ok = staffOperationsService.updateExplicitTaskStatus(taskId, warehouseId, "COMPLETED");
                if (ok) {
                    auditLogService.logExtended(user.getUserId(), user.getName(), "COMPLETE_TASK", "TASK", "WAREHOUSE_TASK",
                            taskId, warehouseId, "INFO", "PENDING", "COMPLETED", "Staff completed task #" + taskId);
                }
                redirect(request, response, path, ok ? "Task marked completed." : "Unable to update task.", !ok);
                return;
            }

            if ("inspectShipmentItem".equals(action)) {
    int shipmentId = Integer.parseInt(request.getParameter("shipmentId"));
    int shipmentItemId = Integer.parseInt(request.getParameter("shipmentItemId"));

    int goodQty = parseNonNegative(request.getParameter("goodQuantity"));
    int damagedQty = parseNonNegative(request.getParameter("damagedQuantity"));
    int missingQty = parseNonNegative(request.getParameter("missingQuantity"));

    String notes = request.getParameter("notes");

    boolean ok = staffOperationsService.inspectShipmentItem(
            shipmentItemId,
            warehouseId,
            goodQty,
            damagedQty,
            missingQty,
            notes,
            user.getUserId());

    if (ok) {
        auditLogService.logExtended(
                user.getUserId(),
                user.getName(),
                "INSPECT_SHIPMENT_ITEM",
                "RECEIVING",
                "SHIPMENT",
                shipmentId,
                warehouseId,
                (damagedQty > 0 || missingQty > 0) ? "WARNING" : "INFO",
                "PENDING_INSPECTION",
                "INSPECTED",
                "Inspected shipment item #" + shipmentItemId
                        + ": good=" + goodQty
                        + ", damaged=" + damagedQty
                        + ", missing=" + missingQty);

        redirect(request, response, "/receiving",
                "Shipment item #" + shipmentItemId + " inspected successfully.", false);
    } else {
        redirect(request, response, "/receiving",
                "Inspection failed. Check quantities, shipment status and purchase-order allocation.", true);
    }
    return;
}

            if ("completePutaway".equals(action)) {
                int shipmentId = Integer.parseInt(request.getParameter("shipmentId"));
                String binLocation = request.getParameter("binLocation");
                Shipment s = shipmentService.getShipmentById(shipmentId);
                if (s == null || s.getWarehouseId() != warehouseId) {
                    response.sendError(HttpServletResponse.SC_FORBIDDEN, "Unauthorized warehouse shipment.");
                    return;
                }
                boolean ok = shipmentService.completePutaway(shipmentId,user.getWarehouseId());
                if (ok) {
                    auditLogService.logExtended(user.getUserId(), user.getName(), "COMPLETE_PUTAWAY", "PUTAWAY", "SHIPMENT",
                            shipmentId, warehouseId, "INFO", s.getStatus(), "PUTAWAY",
                            "Putaway completed for Shipment #" + shipmentId + (binLocation != null && !binLocation.isBlank() ? (" -> Bin " + binLocation.trim()) : ""));
                    redirect(request, response, "/putaway", "Putaway completed for Shipment #" + shipmentId + ".", false);
                } else {
                    redirect(request, response, "/putaway", "Unable to complete putaway for current shipment status.", true);
                }
                return;
            }

            if ("advanceOutbound".equals(action)) {
                int shipmentId = Integer.parseInt(request.getParameter("shipmentId"));
                String targetStatus = request.getParameter("targetStatus");
                Shipment s = shipmentService.getShipmentById(shipmentId);
                if (s == null || s.getWarehouseId() != warehouseId) {
                    response.sendError(HttpServletResponse.SC_FORBIDDEN, "Unauthorized warehouse shipment.");
                    return;
                }
                if (!"PICKING".equals(targetStatus) && !"PACKING".equals(targetStatus)
                        && !"READY_FOR_DISPATCH".equals(targetStatus) && !"DISPATCHED".equals(targetStatus)) {
                    redirect(request, response, path, "Unsupported outbound transition.", true);
                    return;
                }
                boolean ok = shipmentService.transitionStatus(shipmentId, targetStatus, user.getUserId());
                if (ok) {
                    auditLogService.logExtended(user.getUserId(), user.getName(), "OUTBOUND_" + targetStatus, "OUTBOUND", "SHIPMENT",
                            shipmentId, warehouseId, "INFO", s.getStatus(), targetStatus,
                            "Shipment #" + shipmentId + " updated to " + targetStatus);
                    redirect(request, response, path, "Shipment #" + shipmentId + " updated to " + targetStatus + ".", false);
                } else {
                    redirect(request, response, path, "Unable to update shipment status.", true);
                }
                return;
            }

            if ("dispatchReservation".equals(action)) {
                String orderReference = request.getParameter("orderReference");
                OrderReservation res = reservationService.findByOrderReference(orderReference);
                if (res == null || res.getWarehouseId() != warehouseId) {
                    response.sendError(HttpServletResponse.SC_FORBIDDEN, "Unauthorized warehouse reservation.");
                    return;
                }
                boolean ok = reservationService.dispatchReservation(orderReference, user.getUserId());
                if (ok) {
                    auditLogService.logExtended(user.getUserId(), user.getName(), "DISPATCH_ORDER", "DISPATCH", "ORDER_RESERVATION",
                            res.getReservationId(), warehouseId, "INFO", "RESERVED", "DISPATCHED",
                            "Dispatched reserved order " + orderReference);
                    redirect(request, response, path, "Order " + orderReference + " picked & dispatched.", false);
                } else {
                    redirect(request, response, path, "Dispatch failed for order " + orderReference + ".", true);
                }
                return;
            }

            if ("dispatchTransfer".equals(action)) {
                int transferId = Integer.parseInt(request.getParameter("transferId"));
                Transfer t = transferService.getTransferById(transferId);
                if (t == null || t.getSourceWarehouseId() != warehouseId) {
                    response.sendError(HttpServletResponse.SC_FORBIDDEN, "Unauthorized source warehouse transfer.");
                    return;
                }
                boolean ok = transferService.dispatchTransfer(transferId, user.getUserId());
                if (ok) {
                    auditLogService.logExtended(user.getUserId(), user.getName(), "DISPATCH_TRANSFER", "DISPATCH", "TRANSFER",
                            transferId, warehouseId, "INFO", t.getStatus(), "IN_TRANSIT",
                            "Dispatched transfer #" + transferId);
                    redirect(request, response, "/dispatch", "Transfer #" + transferId + " dispatched.", false);
                } else {
                    redirect(request, response, "/dispatch", "Unable to dispatch transfer #" + transferId + ".", true);
                }
                return;
            }

            redirect(request, response, path, "Unsupported operation.", true);
        } catch (Exception e) {
            redirect(request, response, path, "Operation failed: " + e.getMessage(), true);
        }
    }

    private Integer parseOptionalInt(String v) {
        if (v == null || v.trim().isEmpty()) return null;
        try { return Integer.parseInt(v.trim()); } catch (NumberFormatException e) { return null; }
    }

    private int parseNonNegative(String v) {
        Integer n = parseOptionalInt(v);
        return (n != null && n >= 0) ? n : 0;
    }

    private void redirect(HttpServletRequest req, HttpServletResponse resp, String path, String msg, boolean err) throws IOException {
        resp.sendRedirect(req.getContextPath() + path + "?" + (err ? "error=" : "message=")
                + URLEncoder.encode(msg, StandardCharsets.UTF_8));
    }
}
