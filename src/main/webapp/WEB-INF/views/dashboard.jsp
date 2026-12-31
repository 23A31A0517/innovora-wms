<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List" %>
<%@ page import="com.inventory.model.RecentActivity" %>
<%@ page import="com.inventory.model.Warehouse" %>
<%@ page import="com.inventory.util.HtmlUtil" %>
<%
    request.setAttribute("activeNav", "dashboard");

    Number totalOnHand = (Number) request.getAttribute("totalOnHand");
    Number totalReserved = (Number) request.getAttribute("totalReserved");
    Number totalAvailable = (Number) request.getAttribute("totalAvailable");
    Number lowStockItems = (Number) request.getAttribute("lowStockItems");

    List<RecentActivity> recentActivities = (List<RecentActivity>) request.getAttribute("recentActivities");
    Warehouse assignedWarehouse = (Warehouse) request.getAttribute("assignedWarehouse");

    String cp = request.getContextPath();
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Operations Overview | Innovora WMS</title>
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
                    <h1>Operations Overview</h1>
                    <p>
                        <% if (assignedWarehouse != null) { %>
                            Read-only inventory visibility for <strong><%= HtmlUtil.escape(assignedWarehouse.getWarehouseName()) %></strong> (<%= HtmlUtil.escape(assignedWarehouse.getLocation()) %>).
                        <% } else { %>
                            Read-only warehouse inventory visibility.
                        <% } %>
                    </p>
                </div>
            </div>

            <div class="stats-grid-4">
                <a href="<%= cp %>/inventory" class="stat-card">
                    <div class="stat-top">
                        <span class="stat-label">Total Inventory</span>
                        <div class="stat-icon green">
                            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><path d="M21 16V8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.73l7 4a2 2 0 0 0 2 0l7-4A2 2 0 0 0 21 16z"></path></svg>
                        </div>
                    </div>
                    <div class="stat-value"><%= totalOnHand != null ? totalOnHand : 0 %></div>
                    <div class="stat-footer">Physical units on hand</div>
                </a>

                <a href="<%= cp %>/inventory" class="stat-card">
                    <div class="stat-top">
                        <span class="stat-label">Reserved Stock</span>
                        <div class="stat-icon amber">
                            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><circle cx="9" cy="21" r="1"></circle><circle cx="20" cy="21" r="1"></circle><path d="M1 1h4l2.68 13.39a2 2 0 0 0 2 1.61h9.72a2 2 0 0 0 2-1.61L23 6H6"></path></svg>
                        </div>
                    </div>
                    <div class="stat-value"><%= totalReserved != null ? totalReserved : 0 %></div>
                    <div class="stat-footer">Committed to open orders</div>
                </a>

                <a href="<%= cp %>/inventory" class="stat-card">
                    <div class="stat-top">
                        <span class="stat-label">Available Stock</span>
                        <div class="stat-icon blue">
                            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><polyline points="20 6 9 17 4 12"></polyline></svg>
                        </div>
                    </div>
                    <div class="stat-value"><%= totalAvailable != null ? totalAvailable : 0 %></div>
                    <div class="stat-footer">On-Hand minus Reserved</div>
                </a>

                <a href="<%= cp %>/inventory?stockStatus=LOW" class="stat-card">
                    <div class="stat-top">
                        <span class="stat-label">Low Stock Alerts</span>
                        <div class="stat-icon <%= (lowStockItems != null && lowStockItems.longValue() > 0) ? "orange" : "slate" %>">
                            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><path d="M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"></path></svg>
                        </div>
                    </div>
                    <div class="stat-value"><%= lowStockItems != null ? lowStockItems : 0 %></div>
                    <div class="stat-footer">Below minimum threshold</div>
                </a>
            </div>

            <div class="data-card">
                <div class="card-header-bar">
                    <div class="card-header-title">Recent Stock Movement Ledger</div>
                    <a href="<%= cp %>/stock-transactions" class="btn btn-secondary btn-sm">View Complete History</a>
                </div>
                <div class="table-responsive">
                    <table class="invora-table">
                        <thead>
                            <tr>
                                <th>Timestamp</th>
                                <th>Product</th>
                                <th>Warehouse</th>
                                <th>Transaction Type</th>
                                <th>Quantity</th>
                            </tr>
                        </thead>
                        <tbody>
                            <% if (recentActivities != null && !recentActivities.isEmpty()) { %>
                                <% for (RecentActivity act : recentActivities) {
                                    String txType = act.getTransactionType() != null ? act.getTransactionType() : "";
                                    String bClass = txType.contains("IN") ? "badge-success" : (txType.contains("OUT") ? "badge-danger" : "badge-warning");
                                %>
                                <tr>
                                    <td><%= act.getCreatedAt() != null ? HtmlUtil.escape(act.getCreatedAt().toString().replace("T", " ")) : "-" %></td>
                                    <td style="font-weight: 600; color: var(--text-primary);"><%= HtmlUtil.escape(act.getProductName()) %></td>
                                    <td><%= HtmlUtil.escape(act.getWarehouseName()) %></td>
                                    <td><span class="badge <%= bClass %>"><%= HtmlUtil.escape(txType) %></span></td>
                                    <td style="font-weight: 700;"><%= act.getQuantity() %></td>
                                </tr>
                                <% } %>
                            <% } else { %>
                                <tr>
                                    <td colspan="5" class="empty-state-box">No recent inventory movements recorded in this warehouse scope.</td>
                                </tr>
                            <% } %>
                        </tbody>
                    </table>
                </div>
            </div>

        </div>
    </main>
</div>

<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
