<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List" %>
<%@ page import="com.inventory.model.Shipment" %>
<%@ page import="com.inventory.util.CsrfUtil" %>
<%@ page import="com.inventory.util.HtmlUtil" %>
<%
    request.setAttribute("activeNav", "putaway");
    List<Shipment> putawayShipments = (List<Shipment>) request.getAttribute("putawayShipments");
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
    <title>Putaway | Innovora WMS</title>
    <link rel="stylesheet" href="<%= cp %>/css/style.css">
</head>
<body>
<div class="app-shell">
    <%@ include file="/WEB-INF/views/layout/sidebar.jspf" %>
    <main class="main-content">
        <%@ include file="/WEB-INF/views/layout/header.jspf" %>
        <div class="content-container">

            <div class="breadcrumb-bar">
                <a href="<%= cp %>/dashboard">My Dashboard</a><span>/</span><span>Putaway</span>
            </div>

            <div class="page-header">
                <div class="page-title-group">
                    <h1>Putaway</h1>
                    <p>Assign storage locations and confirm putaway for received inbound shipments.</p>
                </div>
            </div>

            <% if (errorParam != null && !errorParam.isEmpty()) { %>
                <div class="alert-toast error"><span><%= HtmlUtil.escape(errorParam) %></span></div>
            <% } %>
            <% if (message != null && !message.isEmpty()) { %>
                <div class="alert-toast success"><span><%= HtmlUtil.escape(message) %></span></div>
            <% } %>

            <div class="data-card">
                <div class="card-header-bar">
                    <div class="card-header-title">Received Shipments Awaiting Putaway</div>
                    <span class="badge badge-info"><%= putawayShipments != null ? putawayShipments.size() : 0 %> Ready</span>
                </div>
                <div class="table-responsive">
                    <table class="invora-table">
                        <thead>
                            <tr>
                                <th>Shipment ID</th>
                                <th>Tracking</th>
                                <th>PO Number</th>
                                <th>Received Date</th>
                                <th>Status</th>
                                <th>Target Bin / Aisle &amp; Complete</th>
                            </tr>
                        </thead>
                        <tbody>
                            <% if (putawayShipments != null && !putawayShipments.isEmpty()) { %>
                                <% for (Shipment s : putawayShipments) { %>
                                <tr>
                                    <td style="font-weight:700;">#<%= s.getShipmentId() %></td>
                                    <td><%= s.getTrackingNumber() != null ? HtmlUtil.escape(s.getTrackingNumber()) : "-" %></td>
                                    <td><%= s.getPoNumber() != null ? HtmlUtil.escape(s.getPoNumber()) : "-" %></td>
                                    <td><%= s.getReceivedDate() != null ? s.getReceivedDate().toString() : (s.getDeliveredDate() != null ? s.getDeliveredDate().toString() : "-") %></td>
                                    <td><span class="badge badge-success"><%= HtmlUtil.escape(s.getStatus()) %></span></td>
                                    <td>
                                        <form method="post" action="<%= cp %>/putaway" style="display:flex;gap:8px;align-items:center;margin:0;">
                                            <input type="hidden" name="csrfToken" value="<%= csrf %>" />
                                            <input type="hidden" name="action" value="completePutaway" />
                                            <input type="hidden" name="shipmentId" value="<%= s.getShipmentId() %>" />
                                            <input type="text" name="binLocation" class="form-control" style="max-width:160px;" placeholder="e.g. Aisle B-04" required />
                                            <button type="submit" class="btn btn-primary btn-sm">Confirm Putaway</button>
                                        </form>
                                    </td>
                                </tr>
                                <% } %>
                            <% } else { %>
                                <tr><td colspan="6" class="empty-state-box">No received shipments awaiting putaway.</td></tr>
                            <% } %>
                        </tbody>
                    </table>
                </div>
            </div>

        </div>
    </main>
</div>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
