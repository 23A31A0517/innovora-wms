<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List" %>
<%@ page import="java.util.Map" %>
<%@ page import="com.inventory.model.Warehouse" %>
<%@ page import="com.inventory.util.HtmlUtil" %>
<%
    request.setAttribute("activeNav", "dashboard");

    Warehouse assignedWarehouse = (Warehouse) request.getAttribute("assignedWarehouse");
    Map<String, Integer> poBreakdown = (Map<String, Integer>) request.getAttribute("poBreakdown");
    Number activeSuppliers = (Number) request.getAttribute("activeSuppliers");
    Map<String, Integer> inboundBreakdown = (Map<String, Integer>) request.getAttribute("inboundBreakdown");
    Number delayedShipments = (Number) request.getAttribute("delayedShipments");

    List<Map<String, Object>> actionablePOs = (List<Map<String, Object>>) request.getAttribute("actionablePOs");
    List<Map<String, Object>> incomingSchedule = (List<Map<String, Object>>) request.getAttribute("incomingSchedule");
    List<Map<String, Object>> operationalAlerts = (List<Map<String, Object>>) request.getAttribute("operationalAlerts");

    int poTotal = (poBreakdown != null && poBreakdown.get("total") != null) ? poBreakdown.get("total") : 0;
    int poAwaiting = (poBreakdown != null && poBreakdown.get("awaitingApproval") != null) ? poBreakdown.get("awaitingApproval") : 0;
    int poApproved = (poBreakdown != null && poBreakdown.get("approvedUnfulfilled") != null) ? poBreakdown.get("approvedUnfulfilled") : 0;

    int inbActive = (inboundBreakdown != null && inboundBreakdown.get("activeTotal") != null) ? inboundBreakdown.get("activeTotal") : 0;
    int inbExpected = (inboundBreakdown != null && inboundBreakdown.get("expected") != null) ? inboundBreakdown.get("expected") : 0;
    int inbTransit = (inboundBreakdown != null && inboundBreakdown.get("inTransit") != null) ? inboundBreakdown.get("inTransit") : 0;
    int inbReceiving = (inboundBreakdown != null && inboundBreakdown.get("receiving") != null) ? inboundBreakdown.get("receiving") : 0;

    int delayedCount = delayedShipments != null ? delayedShipments.intValue() : 0;
    String cp = request.getContextPath();
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Management Overview | Innovora WMS</title>
    <link rel="stylesheet" href="<%= cp %>/css/style.css">
</head>
<body>

<div class="app-shell">
    <%@ include file="/WEB-INF/views/layout/sidebar.jspf" %>

    <main class="main-content">
        <%@ include file="/WEB-INF/views/layout/header.jspf" %>

        <div class="content-container">

            <div class="page-header">
                <div class="page-title-group">
                    <h1>Management Overview</h1>
                    <p>
                        <% if (assignedWarehouse != null) { %>
                            Daily warehouse operations, procurement coordination, and shipment schedule for <strong><%= HtmlUtil.escape(assignedWarehouse.getWarehouseName()) %></strong> (<%= HtmlUtil.escape(assignedWarehouse.getLocation()) %>).
                        <% } else { %>
                            Daily warehouse operations, procurement coordination, and shipment tracking.
                        <% } %>
                    </p>
                </div>
                <div class="page-actions">
                    <a href="<%= cp %>/inventory" class="btn btn-secondary btn-sm">Warehouse Inventory</a>
                    <a href="<%= cp %>/transfers" class="btn btn-secondary btn-sm">Transfers</a>
                    <a href="<%= cp %>/stock-counts" class="btn btn-secondary btn-sm">Stock Counts</a>
                    <a href="<%= cp %>/orders" class="btn btn-primary btn-sm">New Purchase Order</a>
                </div>
            </div>

            <!-- Four Primary KPI Cards -->
            <div class="stats-grid-4">
                <a href="<%= cp %>/orders" class="stat-card">
                    <div class="stat-top">
                        <span class="stat-label">Purchase Orders</span>
                        <div class="stat-icon blue">
                            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"></path><polyline points="14 2 14 8 20 8"></polyline></svg>
                        </div>
                    </div>
                    <div class="stat-value"><%= poTotal %></div>
                    <div class="stat-breakdown">
                        <span>Awaiting Approval: <%= poAwaiting %></span>
                        <span>Open Approved: <%= poApproved %></span>
                    </div>
                </a>

                <a href="<%= cp %>/suppliers" class="stat-card">
                    <div class="stat-top">
                        <span class="stat-label">Active Suppliers</span>
                        <div class="stat-icon green">
                            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><path d="M3 21h18"></path><path d="M5 21V5a2 2 0 0 1 2-2h10a2 2 0 0 1 2 2v16"></path></svg>
                        </div>
                    </div>
                    <div class="stat-value"><%= activeSuppliers != null ? activeSuppliers : 0 %></div>
                    <div class="stat-footer">Registered supplier partners</div>
                </a>

                <a href="<%= cp %>/shipments?type=INBOUND" class="stat-card">
                    <div class="stat-top">
                        <span class="stat-label">Inbound Shipments</span>
                        <div class="stat-icon amber">
                            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><rect x="1" y="3" width="15" height="13"></rect><polygon points="16 8 20 8 23 11 23 16 16 16 16 8"></polygon></svg>
                        </div>
                    </div>
                    <div class="stat-value"><%= inbActive %></div>
                    <div class="stat-breakdown">
                        <span>Expected: <%= inbExpected %></span>
                        <span>In Transit: <%= inbTransit %></span>
                        <span>Receiving: <%= inbReceiving %></span>
                    </div>
                </a>

                <a href="<%= cp %>/shipments?delayed=true" class="stat-card">
                    <div class="stat-top">
                        <span class="stat-label">Delayed Shipments</span>
                        <div class="stat-icon <%= delayedCount > 0 ? "orange" : "slate" %>">
                            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="10"></circle><polyline points="12 6 12 12 16 14"></polyline></svg>
                        </div>
                    </div>
                    <div class="stat-value"><%= delayedCount %></div>
                    <div class="stat-footer"><%= delayedCount > 0 ? "Past expected delivery window" : "All deliveries on schedule" %></div>
                </a>
            </div>

            <!-- Compact Supporting Panels -->
            <div class="workspace-grid-2">
                <div class="data-card">
                    <div class="card-header-bar">
                        <div class="card-header-title">Purchase Orders Awaiting Processing</div>
                        <a href="<%= cp %>/orders" class="btn btn-secondary btn-sm">Manage Orders</a>
                    </div>
                    <div class="table-responsive">
                        <table class="invora-table">
                            <thead>
                                <tr>
                                    <th>PO Ref</th>
                                    <th>Supplier</th>
                                    <th>Status</th>
                                    <th>Action</th>
                                </tr>
                            </thead>
                            <tbody>
                                <% if (actionablePOs != null && !actionablePOs.isEmpty()) { %>
                                    <% for (Map<String, Object> po : actionablePOs) {
                                        String st = String.valueOf(po.get("status"));
                                        String bClass = "APPROVED".equals(st) || "ORDERED".equals(st) ? "badge-success"
                                                : ("PARTIALLY_RECEIVED".equals(st) ? "badge-info" : "badge-warning");
                                    %>
                                    <tr>
                                        <td style="font-weight:700;color:var(--text-primary);">#<%= po.get("purchaseOrderId") %></td>
                                        <td><%= HtmlUtil.escape(po.get("supplierName")) %></td>
                                        <td><span class="badge <%= bClass %>"><%= HtmlUtil.escape(st.replace("_", " ")) %></span></td>
                                        <td><a href="<%= cp %>/orders" class="btn btn-secondary btn-sm">Review</a></td>
                                    </tr>
                                    <% } %>
                                <% } else { %>
                                    <tr>
                                        <td colspan="4" class="empty-state-box">No purchase orders currently awaiting action.</td>
                                    </tr>
                                <% } %>
                            </tbody>
                        </table>
                    </div>
                </div>

                <div class="data-card">
                    <div class="card-header-bar">
                        <div class="card-header-title">Incoming Shipment Schedule</div>
                        <a href="<%= cp %>/shipments" class="btn btn-secondary btn-sm">All Shipments</a>
                    </div>
                    <div class="table-responsive">
                        <table class="invora-table">
                            <thead>
                                <tr>
                                    <th>Shipment</th>
                                    <th>Tracking / PO</th>
                                    <th>ETA</th>
                                    <th>Status</th>
                                </tr>
                            </thead>
                            <tbody>
                                <% if (incomingSchedule != null && !incomingSchedule.isEmpty()) { %>
                                    <% for (Map<String, Object> shp : incomingSchedule) {
                                        boolean isDelayed = Boolean.TRUE.equals(shp.get("delayed"));
                                        String st = String.valueOf(shp.get("status"));
                                    %>
                                    <tr>
                                        <td style="font-weight:700;color:var(--text-primary);">#<%= shp.get("shipmentId") %></td>
                                        <td>
                                            <%= shp.get("trackingNumber") != null ? HtmlUtil.escape(shp.get("trackingNumber")) : "No tracking" %>
                                            <% if (shp.get("purchaseOrderId") != null) { %>
                                                <span style="color:var(--text-muted);">(PO #<%= shp.get("purchaseOrderId") %>)</span>
                                            <% } %>
                                        </td>
                                        <td>
                                            <%= shp.get("etaDate") != null ? shp.get("etaDate") : "TBD" %>
                                            <% if (isDelayed) { %>
                                                <span class="badge badge-danger" style="margin-left:4px;">DELAYED</span>
                                            <% } %>
                                        </td>
                                        <td><span class="badge badge-info"><%= HtmlUtil.escape(st.replace("_", " ")) %></span></td>
                                    </tr>
                                    <% } %>
                                <% } else { %>
                                    <tr>
                                        <td colspan="4" class="empty-state-box">No incoming shipments scheduled.</td>
                                    </tr>
                                <% } %>
                            </tbody>
                        </table>
                    </div>
                </div>
            </div>

            <!-- Operational Exceptions -->
            <div class="data-card">
                <div class="card-header-bar">
                    <div class="card-header-title">Warehouse Exceptions &amp; Delivery Issues</div>
                    <a href="<%= cp %>/reports" class="btn btn-secondary btn-sm">Operational Reports</a>
                </div>
                <% if (operationalAlerts != null && !operationalAlerts.isEmpty()) { %>
                    <div>
                        <% for (Map<String, Object> alert : operationalAlerts) {
                            String sev = String.valueOf(alert.get("severity"));
                            String badgeClass = "CRITICAL".equals(sev) ? "badge-danger" : ("WARNING".equals(sev) ? "badge-warning" : "badge-info");
                        %>
                        <div class="alert-list-item">
                            <div>
                                <span class="badge <%= badgeClass %>" style="margin-right:8px;"><%= HtmlUtil.escape(alert.get("category")) %></span>
                                <strong style="color:var(--text-primary);"><%= HtmlUtil.escape(alert.get("title")) %></strong>
                                <span style="color:var(--text-muted);margin-left:8px;font-size:12px;"><%= HtmlUtil.escape(alert.get("detail")) %></span>
                            </div>
                            <a href="<%= cp %><%= HtmlUtil.escape(alert.get("link")) %>" class="btn btn-secondary btn-sm">Resolve</a>
                        </div>
                        <% } %>
                    </div>
                <% } else { %>
                    <div class="empty-state-box">No active exceptions or delivery delays in your assigned warehouse.</div>
                <% } %>
            </div>

        </div>
    </main>
</div>

<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
