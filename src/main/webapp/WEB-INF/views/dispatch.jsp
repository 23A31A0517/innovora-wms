<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List" %>
<%@ page import="com.inventory.model.OrderReservation" %>
<%@ page import="com.inventory.model.Shipment" %>
<%@ page import="com.inventory.model.Transfer" %>
<%@ page import="com.inventory.util.CsrfUtil" %>
<%@ page import="com.inventory.util.HtmlUtil" %>
<%
    request.setAttribute("activeNav", "dispatch");
    List<OrderReservation> reservations = (List<OrderReservation>) request.getAttribute("reservations");
    List<Transfer> outboundTransfers = (List<Transfer>) request.getAttribute("outboundTransfers");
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
    <title>Dispatch | Innovora WMS</title>
    <link rel="stylesheet" href="<%= cp %>/css/style.css">
</head>
<body>
<div class="app-shell">
    <%@ include file="/WEB-INF/views/layout/sidebar.jspf" %>
    <main class="main-content">
        <%@ include file="/WEB-INF/views/layout/header.jspf" %>
        <div class="content-container">

            <div class="breadcrumb-bar">
                <a href="<%= cp %>/dashboard">My Dashboard</a><span>/</span><span>Dispatch</span>
            </div>

            <div class="page-header">
                <div class="page-title-group">
                    <h1>Outbound Dispatch</h1>
                    <p>Confirm dispatch for packed orders, inter-warehouse transfers, and outbound shipments.</p>
                </div>
            </div>

            <% if (errorParam != null && !errorParam.isEmpty()) { %>
                <div class="alert-toast error"><span><%= HtmlUtil.escape(errorParam) %></span></div>
            <% } %>
            <% if (message != null && !message.isEmpty()) { %>
                <div class="alert-toast success"><span><%= HtmlUtil.escape(message) %></span></div>
            <% } %>

            <!-- Outbound Shipments Ready for Dispatch -->
            <div class="data-card">
                <div class="card-header-bar">
                    <div class="card-header-title">Outbound Shipments Ready for Dispatch</div>
                    <span class="badge badge-info"><%= outboundShipments != null ? outboundShipments.size() : 0 %> Shipments</span>
                </div>
                <div class="table-responsive">
                    <table class="invora-table">
                        <thead>
                            <tr><th>Shipment ID</th><th>Tracking</th><th>Carrier</th><th>Status</th><th>Action</th></tr>
                        </thead>
                        <tbody>
                            <% if (outboundShipments != null && !outboundShipments.isEmpty()) { %>
                                <% for (Shipment s : outboundShipments) { %>
                                <tr>
                                    <td style="font-weight:700;">#<%= s.getShipmentId() %></td>
                                    <td><%= s.getTrackingNumber() != null ? HtmlUtil.escape(s.getTrackingNumber()) : "-" %></td>
                                    <td><%= s.getCarrier() != null ? HtmlUtil.escape(s.getCarrier()) : "-" %></td>
                                    <td><span class="badge badge-info"><%= HtmlUtil.escape(s.getStatus().replace("_", " ")) %></span></td>
                                    <td>
                                        <form method="post" action="<%= cp %>/dispatch" style="margin:0;">
                                            <input type="hidden" name="csrfToken" value="<%= csrf %>" />
                                            <input type="hidden" name="action" value="advanceOutbound" />
                                            <input type="hidden" name="shipmentId" value="<%= s.getShipmentId() %>" />
                                            <input type="hidden" name="targetStatus" value="DISPATCHED" />
                                            <button type="submit" class="btn btn-primary btn-sm">Confirm Dispatch</button>
                                        </form>
                                    </td>
                                </tr>
                                <% } %>
                            <% } else { %>
                                <tr><td colspan="5" class="empty-state-box">No outbound shipments staged for dispatch.</td></tr>
                            <% } %>
                        </tbody>
                    </table>
                </div>
            </div>

            <!-- Outbound Transfers -->
            <div class="data-card">
                <div class="card-header-bar">
                    <div class="card-header-title">Outbound Inter-Warehouse Transfers</div>
                    <span class="badge badge-info"><%= outboundTransfers != null ? outboundTransfers.size() : 0 %> Transfers</span>
                </div>
                <div class="table-responsive">
                    <table class="invora-table">
                        <thead>
                            <tr><th>Tracking ID</th><th>Product</th><th>Destination</th><th>Quantity</th><th>Status</th><th>Action</th></tr>
                        </thead>
                        <tbody>
                            <% if (outboundTransfers != null && !outboundTransfers.isEmpty()) { %>
                                <% for (Transfer t : outboundTransfers) { %>
                                <tr>
                                    <td style="font-weight:700;"><%= HtmlUtil.escape(t.getTrackingId()) %></td>
                                    <td><%= HtmlUtil.escape(t.getProductName()) %></td>
                                    <td><%= HtmlUtil.escape(t.getDestinationWarehouseName()) %></td>
                                    <td style="font-weight:700;"><%= t.getQuantity() %></td>
                                    <td><span class="badge badge-warning"><%= HtmlUtil.escape(t.getStatus()) %></span></td>
                                    <td>
                                        <form method="post" action="<%= cp %>/dispatch" style="margin:0;">
                                            <input type="hidden" name="csrfToken" value="<%= csrf %>" />
                                            <input type="hidden" name="action" value="dispatchTransfer" />
                                            <input type="hidden" name="transferId" value="<%= t.getTransferId() %>" />
                                            <button type="submit" class="btn btn-primary btn-sm">Dispatch Transfer</button>
                                        </form>
                                    </td>
                                </tr>
                                <% } %>
                            <% } else { %>
                                <tr><td colspan="6" class="empty-state-box">No outbound transfers awaiting dispatch.</td></tr>
                            <% } %>
                        </tbody>
                    </table>
                </div>
            </div>

            <!-- Reserved Orders -->
            <div class="data-card">
                <div class="card-header-bar">
                    <div class="card-header-title">Reserved Orders Ready to Ship</div>
                    <span class="badge badge-info"><%= reservations != null ? reservations.size() : 0 %> Orders</span>
                </div>
                <div class="table-responsive">
                    <table class="invora-table">
                        <thead>
                            <tr><th>Order Reference</th><th>Notes</th><th>Status</th><th>Action</th></tr>
                        </thead>
                        <tbody>
                            <% if (reservations != null && !reservations.isEmpty()) { %>
                                <% for (OrderReservation r : reservations) { %>
                                <tr>
                                    <td style="font-weight:700;"><%= HtmlUtil.escape(r.getOrderReference()) %></td>
                                    <td><%= r.getNotes() != null ? HtmlUtil.escape(r.getNotes()) : "-" %></td>
                                    <td><span class="badge badge-warning"><%= HtmlUtil.escape(r.getStatus()) %></span></td>
                                    <td>
                                        <form method="post" action="<%= cp %>/dispatch" style="margin:0;">
                                            <input type="hidden" name="csrfToken" value="<%= csrf %>" />
                                            <input type="hidden" name="action" value="dispatchReservation" />
                                            <input type="hidden" name="orderReference" value="<%= HtmlUtil.escape(r.getOrderReference()) %>" />
                                            <button type="submit" class="btn btn-primary btn-sm">Dispatch Order</button>
                                        </form>
                                    </td>
                                </tr>
                                <% } %>
                            <% } else { %>
                                <tr><td colspan="4" class="empty-state-box">No reserved orders awaiting dispatch.</td></tr>
                            <% } %>
                        </tbody>
                    </table>
                </div>
            </div>

        </div>
    </main>
</div>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
