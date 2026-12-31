<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List" %>
<%@ page import="com.inventory.model.OrderReservation" %>
<%@ page import="com.inventory.model.OrderReservationItem" %>
<%@ page import="com.inventory.model.Shipment" %>
<%@ page import="com.inventory.util.CsrfUtil" %>
<%@ page import="com.inventory.util.HtmlUtil" %>
<%
    request.setAttribute("activeNav", "picking");
    List<OrderReservation> reservations = (List<OrderReservation>) request.getAttribute("reservations");
    List<Shipment> outboundShipments = (List<Shipment>) request.getAttribute("outboundShipments");
    String message = request.getParameter("message");
    String errorParam = request.getParameter("error");
    String csrf = CsrfUtil.getOrGenerateToken(session);
    String cp = request.getContextPath();
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Picking &amp; Packing | Innovora WMS</title>
    <link rel="stylesheet" href="<%= cp %>/css/style.css">
</head>
<body>
<div class="app-shell">
    <%@ include file="/WEB-INF/views/layout/sidebar.jspf" %>
    <main class="main-content">
        <%@ include file="/WEB-INF/views/layout/header.jspf" %>
        <div class="content-container">

            <div class="breadcrumb-bar">
                <a href="<%= cp %>/dashboard">My Dashboard</a><span>/</span><span>Picking &amp; Packing</span>
            </div>

            <div class="page-header">
                <div class="page-title-group">
                    <h1>Picking &amp; Packing</h1>
                    <p>Confirm picked quantities for reserved orders and stage outbound shipments for dispatch.</p>
                </div>
            </div>

            <% if (errorParam != null && !errorParam.isEmpty()) { %>
                <div class="alert-toast error"><span><%= HtmlUtil.escape(errorParam) %></span></div>
            <% } %>
            <% if (message != null && !message.isEmpty()) { %>
                <div class="alert-toast success"><span><%= HtmlUtil.escape(message) %></span></div>
            <% } %>

            <!-- Allocated Reservations -->
            <div class="data-card">
                <div class="card-header-bar">
                    <div class="card-header-title">Allocated Orders Ready to Pick &amp; Pack</div>
                    <span class="badge badge-info"><%= reservations != null ? reservations.size() : 0 %> Reserved</span>
                </div>
                <div class="table-responsive">
                    <table class="invora-table">
                        <thead>
                            <tr>
                                <th>Order Reference</th>
                                <th>Items &amp; Quantities</th>
                                <th>Notes</th>
                                <th>Status</th>
                                <th>Action</th>
                            </tr>
                        </thead>
                        <tbody>
                            <% if (reservations != null && !reservations.isEmpty()) { %>
                                <% for (OrderReservation r : reservations) { %>
                                <tr>
                                    <td style="font-weight:700;color:var(--text-primary);"><%= HtmlUtil.escape(r.getOrderReference()) %></td>
                                    <td>
                                        <% if (r.getItems() != null && !r.getItems().isEmpty()) {
                                            for (OrderReservationItem item : r.getItems()) { %>
                                            <div><%= HtmlUtil.escape(item.getProductName()) %> (<%= HtmlUtil.escape(item.getSku()) %>): <strong><%= item.getQuantity() %> units</strong></div>
                                        <% } } else { %>
                                            Allocated items
                                        <% } %>
                                    </td>
                                    <td><%= r.getNotes() != null ? HtmlUtil.escape(r.getNotes()) : "-" %></td>
                                    <td><span class="badge badge-warning"><%= HtmlUtil.escape(r.getStatus()) %></span></td>
                                    <td>
                                        <form method="post" action="<%= cp %>/picking" style="margin:0;">
                                            <input type="hidden" name="csrfToken" value="<%= csrf %>" />
                                            <input type="hidden" name="action" value="dispatchReservation" />
                                            <input type="hidden" name="orderReference" value="<%= HtmlUtil.escape(r.getOrderReference()) %>" />
                                            <button type="submit" class="btn btn-primary btn-sm">Confirm Picked &amp; Dispatch</button>
                                        </form>
                                    </td>
                                </tr>
                                <% } %>
                            <% } else { %>
                                <tr><td colspan="5" class="empty-state-box">No reserved orders currently awaiting picking.</td></tr>
                            <% } %>
                        </tbody>
                    </table>
                </div>
            </div>

            <!-- Outbound Shipments in Picking/Packing -->
            <div class="data-card">
                <div class="card-header-bar">
                    <div class="card-header-title">Outbound Shipments (Picking / Packing Stage)</div>
                    <span class="badge badge-info"><%= outboundShipments != null ? outboundShipments.size() : 0 %> Shipments</span>
                </div>
                <div class="table-responsive">
                    <table class="invora-table">
                        <thead>
                            <tr>
                                <th>Shipment ID</th>
                                <th>Tracking</th>
                                <th>Status</th>
                                <th>Next Step</th>
                            </tr>
                        </thead>
                        <tbody>
                            <% if (outboundShipments != null && !outboundShipments.isEmpty()) { %>
                                <% for (Shipment s : outboundShipments) {
                                    String st = s.getStatus();
                                %>
                                <tr>
                                    <td style="font-weight:700;">#<%= s.getShipmentId() %></td>
                                    <td><%= s.getTrackingNumber() != null ? HtmlUtil.escape(s.getTrackingNumber()) : "-" %></td>
                                    <td><span class="badge badge-info"><%= HtmlUtil.escape(st.replace("_", " ")) %></span></td>
                                    <td>
                                        <div style="display:flex;gap:6px;">
                                            <% if ("ORDER_ALLOCATED".equals(st) || "CREATED".equals(st)) { %>
                                            <form method="post" action="<%= cp %>/picking" style="margin:0;">
                                                <input type="hidden" name="csrfToken" value="<%= csrf %>" />
                                                <input type="hidden" name="action" value="advanceOutbound" />
                                                <input type="hidden" name="shipmentId" value="<%= s.getShipmentId() %>" />
                                                <input type="hidden" name="targetStatus" value="PICKING" />
                                                <button type="submit" class="btn btn-secondary btn-sm">Start Picking</button>
                                            </form>
                                            <% } %>
                                            <% if ("PICKING".equals(st)) { %>
                                            <form method="post" action="<%= cp %>/picking" style="margin:0;">
                                                <input type="hidden" name="csrfToken" value="<%= csrf %>" />
                                                <input type="hidden" name="action" value="advanceOutbound" />
                                                <input type="hidden" name="shipmentId" value="<%= s.getShipmentId() %>" />
                                                <input type="hidden" name="targetStatus" value="PACKING" />
                                                <button type="submit" class="btn btn-secondary btn-sm">Complete Packing</button>
                                            </form>
                                            <% } %>
                                            <% if ("PACKING".equals(st)) { %>
                                            <form method="post" action="<%= cp %>/picking" style="margin:0;">
                                                <input type="hidden" name="csrfToken" value="<%= csrf %>" />
                                                <input type="hidden" name="action" value="advanceOutbound" />
                                                <input type="hidden" name="shipmentId" value="<%= s.getShipmentId() %>" />
                                                <input type="hidden" name="targetStatus" value="READY_FOR_DISPATCH" />
                                                <button type="submit" class="btn btn-primary btn-sm">Ready for Dispatch</button>
                                            </form>
                                            <% } %>
                                        </div>
                                    </td>
                                </tr>
                                <% } %>
                            <% } else { %>
                                <tr><td colspan="4" class="empty-state-box">No outbound shipments in picking or packing.</td></tr>
                            <% } %>
                        </tbody>
                    </table>
                </div>
            </div>

        </div>
    </main>
</div>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
