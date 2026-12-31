<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List" %>
<%@ page import="java.util.Map" %>
<%@ page import="com.inventory.util.HtmlUtil" %>
<%
    request.setAttribute("activeNav", "dashboard");

    Number totalOnHand = (Number) request.getAttribute("totalOnHand");
    Number totalReserved = (Number) request.getAttribute("totalReserved");
    Number totalAvailable = (Number) request.getAttribute("totalAvailable");
    Map<String, Integer> poBreakdown = (Map<String, Integer>) request.getAttribute("poBreakdown");
    Map<String, Integer> inboundBreakdown = (Map<String, Integer>) request.getAttribute("inboundBreakdown");
    List<Map<String, Object>> operationalAlerts = (List<Map<String, Object>>) request.getAttribute("operationalAlerts");
    List<Map<String, Object>> warehouseSummaries = (List<Map<String, Object>>) request.getAttribute("warehouseSummaries");

    int poTotal = (poBreakdown != null && poBreakdown.get("total") != null) ? poBreakdown.get("total") : 0;
    int poDraft = (poBreakdown != null && poBreakdown.get("draft") != null) ? poBreakdown.get("draft") : 0;
    int poAwaiting = (poBreakdown != null && poBreakdown.get("awaitingApproval") != null) ? poBreakdown.get("awaitingApproval") : 0;
    int poApproved = (poBreakdown != null && poBreakdown.get("approvedUnfulfilled") != null) ? poBreakdown.get("approvedUnfulfilled") : 0;

    int inbTotal = (inboundBreakdown != null && inboundBreakdown.get("activeTotal") != null) ? inboundBreakdown.get("activeTotal") : 0;
    int inbExpected = (inboundBreakdown != null && inboundBreakdown.get("expected") != null) ? inboundBreakdown.get("expected") : 0;
    int inbTransit = (inboundBreakdown != null && inboundBreakdown.get("inTransit") != null) ? inboundBreakdown.get("inTransit") : 0;
    int inbReceiving = (inboundBreakdown != null && inboundBreakdown.get("receiving") != null) ? inboundBreakdown.get("receiving") : 0;
    int inbReceived = (inboundBreakdown != null && inboundBreakdown.get("received") != null) ? inboundBreakdown.get("received") : 0;

    int alertCount = operationalAlerts != null ? operationalAlerts.size() : 0;
    int whCount = warehouseSummaries != null ? warehouseSummaries.size() : 0;
    String cp = request.getContextPath();
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Admin Overview | Innovora WMS</title>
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
                    <h1>Admin Overview</h1>
                    <p>Enterprise governance, cross-warehouse stock posture, and system exceptions.</p>
                </div>
                <div class="page-actions">
                    <a href="<%= cp %>/admin" class="btn btn-secondary">User Access</a>
                    <a href="<%= cp %>/audit-logs" class="btn btn-primary">System Audit Logs</a>
                </div>
            </div>

            <!-- Exactly Four Primary KPI Cards (Clickable) -->
            <div class="stats-grid-4">
                <a href="<%= cp %>/inventory" class="stat-card">
                    <div class="stat-top">
                        <span class="stat-label">Total Inventory</span>
                        <div class="stat-icon blue">
                            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><path d="M21 16V8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.73l7 4a2 2 0 0 0 2 0l7-4A2 2 0 0 0 21 16z"></path></svg>
                        </div>
                    </div>
                    <div class="stat-value"><%= totalOnHand != null ? totalOnHand : 0 %> <span style="font-size:13px;font-weight:600;color:var(--text-muted);">units</span></div>
                    <div class="stat-breakdown">
                        <span><%= whCount %> Active Warehouses</span>
                        <span>Available: <%= totalAvailable != null ? totalAvailable : 0 %></span>
                        <span>Reserved: <%= totalReserved != null ? totalReserved : 0 %></span>
                    </div>
                </a>

                <a href="<%= cp %>/orders?status=PENDING" class="stat-card">
                    <div class="stat-top">
                        <span class="stat-label">Pending Purchase Orders</span>
                        <div class="stat-icon amber">
                            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"></path><polyline points="14 2 14 8 20 8"></polyline></svg>
                        </div>
                    </div>
                    <div class="stat-value"><%= poTotal %></div>
                    <div class="stat-breakdown">
                        <span>Draft: <%= poDraft %></span>
                        <span>Awaiting Approval: <%= poAwaiting %></span>
                        <span>Open Approved: <%= poApproved %></span>
                    </div>
                </a>

                <a href="<%= cp %>/shipments?type=INBOUND" class="stat-card">
                    <div class="stat-top">
                        <span class="stat-label">Inbound Shipments</span>
                        <div class="stat-icon green">
                            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><rect x="1" y="3" width="15" height="13"></rect><polygon points="16 8 20 8 23 11 23 16 16 16 16 8"></polygon><circle cx="5.5" cy="18.5" r="2.5"></circle><circle cx="18.5" cy="18.5" r="2.5"></circle></svg>
                        </div>
                    </div>
                    <div class="stat-value"><%= inbTotal %></div>
                    <div class="stat-breakdown">
                        <span>Expected: <%= inbExpected %></span>
                        <span>In Transit: <%= inbTransit %></span>
                        <span>Receiving: <%= inbReceiving %></span>
                        <span>Received: <%= inbReceived %></span>
                    </div>
                </a>

                <a href="#operationalAlertsPanel" class="stat-card">
                    <div class="stat-top">
                        <span class="stat-label">Operational Alerts</span>
                        <div class="stat-icon <%= alertCount > 0 ? "orange" : "slate" %>">
                            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><path d="M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"></path><line x1="12" y1="9" x2="12" y2="13"></line><line x1="12" y1="17" x2="12.01" y2="17"></line></svg>
                        </div>
                    </div>
                    <div class="stat-value"><%= alertCount %></div>
                    <div class="stat-footer">
                        <%= alertCount > 0 ? "Exceptions requiring oversight" : "No active operational exceptions" %>
                    </div>
                </a>
            </div>

            <!-- Warehouse Breakdown (Multi-Warehouse Overview) -->
            <div class="data-card">
                <div class="card-header-bar">
                    <div class="card-header-title">Authorized Warehouse Inventory Breakdown</div>
                    <a href="<%= cp %>/inventory" class="btn btn-secondary btn-sm">Open Business Inventory</a>
                </div>
                <div class="table-responsive">
                    <table class="invora-table">
                        <thead>
                            <tr>
                                <th>Warehouse</th>
                                <th>Location</th>
                                <th>Distinct SKUs</th>
                                <th>Total Inventory (Units)</th>
                                <th>Reserved Stock</th>
                                <th>Available Stock</th>
                                <th>Status</th>
                            </tr>
                        </thead>
                        <tbody>
                            <% if (warehouseSummaries != null && !warehouseSummaries.isEmpty()) { %>
                                <% for (Map<String, Object> wh : warehouseSummaries) { %>
                                <tr>
                                    <td style="font-weight: 700; color: var(--text-primary);">
                                        <a href="<%= cp %>/inventory?warehouseId=<%= wh.get("warehouseId") %>"><%= HtmlUtil.escape(wh.get("warehouseName")) %></a>
                                    </td>
                                    <td><%= HtmlUtil.escape(wh.get("location")) %></td>
                                    <td><%= wh.get("productCount") %></td>
                                    <td style="font-weight: 700;"><%= wh.get("onHand") %> units</td>
                                    <td style="color: var(--color-warning); font-weight: 600;"><%= wh.get("reserved") %> units</td>
                                    <td style="color: var(--color-success); font-weight: 700;"><%= wh.get("available") %> units</td>
                                    <td><span class="badge badge-success">OPERATIONAL</span></td>
                                </tr>
                                <% } %>
                            <% } else { %>
                                <tr>
                                    <td colspan="7" class="empty-state-box">No active warehouses configured.</td>
                                </tr>
                            <% } %>
                        </tbody>
                    </table>
                </div>
            </div>

            <!-- Operational Alerts Panel -->
            <div class="data-card" id="operationalAlertsPanel">
                <div class="card-header-bar">
                    <div class="card-header-title">Operational Alerts &amp; Exceptions</div>
                    <span class="badge <%= alertCount > 0 ? "badge-warning" : "badge-success" %>"><%= alertCount %> Active</span>
                </div>
                <% if (operationalAlerts != null && !operationalAlerts.isEmpty()) { %>
                    <div>
                        <% for (Map<String, Object> alert : operationalAlerts) {
                            String sev = String.valueOf(alert.get("severity"));
                            String badgeClass = "CRITICAL".equals(sev) ? "badge-danger" : ("WARNING".equals(sev) ? "badge-warning" : "badge-info");
                            String link = String.valueOf(alert.get("link"));
                        %>
                        <div class="alert-list-item">
                            <div>
                                <div style="display:flex;align-items:center;gap:8px;margin-bottom:3px;">
                                    <span class="badge <%= badgeClass %>"><%= HtmlUtil.escape(alert.get("category")) %></span>
                                    <strong style="color:var(--text-primary);"><%= HtmlUtil.escape(alert.get("title")) %></strong>
                                </div>
                                <div style="font-size:12px;color:var(--text-muted);"><%= HtmlUtil.escape(alert.get("detail")) %></div>
                            </div>
                            <a href="<%= cp %><%= HtmlUtil.escape(link) %>" class="btn btn-secondary btn-sm">Inspect</a>
                        </div>
                        <% } %>
                    </div>
                <% } else { %>
                    <div class="empty-state-box">
                        All warehouses are operating within normal stock thresholds and delivery schedules.
                    </div>
                <% } %>
            </div>

        </div>
    </main>
</div>

<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
