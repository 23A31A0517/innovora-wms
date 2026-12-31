<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List" %>
<%@ page import="com.inventory.model.AuditLog" %>
<%@ page import="com.inventory.model.User" %>
<%@ page import="com.inventory.model.Warehouse" %>
<%@ page import="com.inventory.util.HtmlUtil" %>
<%
    request.setAttribute("activeNav", "audit-logs");
    List<AuditLog> logs = (List<AuditLog>) request.getAttribute("logs");
    List<User> users = (List<User>) request.getAttribute("users");
    List<Warehouse> warehouses = (List<Warehouse>) request.getAttribute("warehouses");

    Integer paramUserId = (Integer) request.getAttribute("paramUserId");
    String paramAction = (String) request.getAttribute("paramAction");
    String paramModule = (String) request.getAttribute("paramModule");
    Integer paramWarehouseId = (Integer) request.getAttribute("paramWarehouseId");
    String paramFromDate = (String) request.getAttribute("paramFromDate");
    String paramToDate = (String) request.getAttribute("paramToDate");
    String paramReference = (String) request.getAttribute("paramReference");
    String paramSeverity = (String) request.getAttribute("paramSeverity");

    String cp = request.getContextPath();
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>System Audit Logs | Innovora WMS</title>
    <link rel="stylesheet" href="<%= cp %>/css/style.css">
</head>
<body>

<div class="app-shell">
    <%@ include file="/WEB-INF/views/layout/sidebar.jspf" %>

    <main class="main-content">
        <%@ include file="/WEB-INF/views/layout/header.jspf" %>

        <div class="content-container">

            <div class="breadcrumb-bar">
                <a href="<%= cp %>/dashboard">Dashboard</a>
                <span>/</span>
                <span>System Audit Logs</span>
            </div>

            <div class="page-header">
                <div class="page-title-group">
                    <h1>System Audit Logs</h1>
                    <p>Immutable, append-only security and operational audit trail across all modules.</p>
                </div>
                <span class="badge badge-info">Append-Only Ledger</span>
            </div>

            <!-- Comprehensive Filter Bar -->
            <form method="get" action="<%= cp %>/audit-logs" class="filter-bar">
                <div class="filter-field">
                    <label>User</label>
                    <select name="userId" class="form-control">
                        <option value="">All Users</option>
                        <% if (users != null) { for (User u : users) { %>
                            <option value="<%= u.getUserId() %>" <%= (paramUserId != null && paramUserId == u.getUserId()) ? "selected" : "" %>>
                                <%= HtmlUtil.escape(u.getName()) %> (<%= HtmlUtil.escape(u.getRole()) %>)
                            </option>
                        <% } } %>
                    </select>
                </div>

                <div class="filter-field">
                    <label>Module</label>
                    <select name="module" class="form-control">
                        <option value="ALL">All Modules</option>
                        <option value="USER" <%= "USER".equals(paramModule) ? "selected" : "" %>>User Access</option>
                        <option value="PURCHASE_ORDER" <%= "PURCHASE_ORDER".equals(paramModule) ? "selected" : "" %>>Purchase Orders</option>
                        <option value="SHIPMENT" <%= "SHIPMENT".equals(paramModule) ? "selected" : "" %>>Shipments</option>
                        <option value="INVENTORY" <%= "INVENTORY".equals(paramModule) ? "selected" : "" %>>Inventory</option>
                        <option value="STOCK_COUNT" <%= "STOCK_COUNT".equals(paramModule) ? "selected" : "" %>>Stock Counts</option>
                        <option value="SUPPLIER" <%= "SUPPLIER".equals(paramModule) ? "selected" : "" %>>Suppliers</option>
                        <option value="WAREHOUSE" <%= "WAREHOUSE".equals(paramModule) ? "selected" : "" %>>Warehouses</option>
                        <option value="AUTH" <%= "AUTH".equals(paramModule) ? "selected" : "" %>>Authentication</option>
                    </select>
                </div>

                <div class="filter-field">
                    <label>Action</label>
                    <input type="text" name="actionFilter" class="form-control" placeholder="e.g. CREATE_USER, APPROVE_PO" value="<%= paramAction != null ? HtmlUtil.escape(paramAction) : "" %>" />
                </div>

                <div class="filter-field">
                    <label>Warehouse</label>
                    <select name="warehouseId" class="form-control">
                        <option value="">All Warehouses</option>
                        <% if (warehouses != null) { for (Warehouse wh : warehouses) { %>
                            <option value="<%= wh.getWarehouseId() %>" <%= (paramWarehouseId != null && paramWarehouseId == wh.getWarehouseId()) ? "selected" : "" %>>
                                <%= HtmlUtil.escape(wh.getWarehouseName()) %>
                            </option>
                        <% } } %>
                    </select>
                </div>

                <div class="filter-field">
                    <label>Severity</label>
                    <select name="severity" class="form-control">
                        <option value="ALL">All</option>
                        <option value="INFO" <%= "INFO".equals(paramSeverity) ? "selected" : "" %>>INFO</option>
                        <option value="WARNING" <%= "WARNING".equals(paramSeverity) ? "selected" : "" %>>WARNING</option>
                        <option value="CRITICAL" <%= "CRITICAL".equals(paramSeverity) ? "selected" : "" %>>CRITICAL</option>
                    </select>
                </div>

                <div class="filter-field">
                    <label>From Date</label>
                    <input type="date" name="fromDate" class="form-control" value="<%= paramFromDate != null ? HtmlUtil.escape(paramFromDate) : "" %>" />
                </div>

                <div class="filter-field">
                    <label>To Date</label>
                    <input type="date" name="toDate" class="form-control" value="<%= paramToDate != null ? HtmlUtil.escape(paramToDate) : "" %>" />
                </div>

                <div class="filter-field">
                    <label>Reference / Text</label>
                    <input type="search" name="reference" class="form-control" placeholder="ID or keyword..." value="<%= paramReference != null ? HtmlUtil.escape(paramReference) : "" %>" />
                </div>

                <div style="display:flex;gap:8px;">
                    <button type="submit" class="btn btn-primary">Filter</button>
                    <a href="<%= cp %>/audit-logs" class="btn btn-secondary">Reset</a>
                </div>
            </form>

            <!-- Audit Records Table -->
            <div class="data-card">
                <div class="card-header-bar">
                    <div class="card-header-title">Historical Audit Trail</div>
                    <span class="badge badge-info"><%= logs != null ? logs.size() : 0 %> Events Shown</span>
                </div>
                <div class="table-responsive">
                    <table class="invora-table">
                        <thead>
                            <tr>
                                <th>Log ID</th>
                                <th>Timestamp</th>
                                <th>Actor</th>
                                <th>Module</th>
                                <th>Action</th>
                                <th>Record Ref</th>
                                <th>Warehouse</th>
                                <th>Severity</th>
                                <th>Previous &rarr; New</th>
                                <th>Context</th>
                            </tr>
                        </thead>
                        <tbody>
                            <% if (logs != null && !logs.isEmpty()) { %>
                                <% for (AuditLog log : logs) {
                                    String sev = log.getSeverity() != null ? log.getSeverity() : "INFO";
                                    String sevClass = "CRITICAL".equals(sev) ? "badge-danger" : ("WARNING".equals(sev) ? "badge-warning" : "badge-neutral");
                                %>
                                <tr>
                                    <td>#<%= log.getLogId() %></td>
                                    <td style="white-space:nowrap;"><%= log.getCreatedAt() != null ? HtmlUtil.escape(log.getCreatedAt().toString().replace("T", " ")) : "-" %></td>
                                    <td style="font-weight:700;color:var(--text-primary);"><%= HtmlUtil.escape(log.getUserName()) %></td>
                                    <td><%= HtmlUtil.escape(log.getModule() != null ? log.getModule() : log.getEntityType()) %></td>
                                    <td><span class="badge badge-info"><%= HtmlUtil.escape(log.getAction()) %></span></td>
                                    <td><%= log.getEntityId() != null ? ("#" + log.getEntityId()) : "-" %></td>
                                    <td><%= log.getWarehouseName() != null ? HtmlUtil.escape(log.getWarehouseName()) : "-" %></td>
                                    <td><span class="badge <%= sevClass %>"><%= HtmlUtil.escape(sev) %></span></td>
                                    <td style="font-size:12px;">
                                        <% if (log.getPreviousValue() != null || log.getNewValue() != null) { %>
                                            <span style="color:var(--text-muted);"><%= HtmlUtil.escape(log.getPreviousValue() != null ? log.getPreviousValue() : "-") %></span>
                                            &rarr;
                                            <strong><%= HtmlUtil.escape(log.getNewValue() != null ? log.getNewValue() : "-") %></strong>
                                        <% } else { %>
                                            -
                                        <% } %>
                                    </td>
                                    <td style="max-width:300px;"><%= HtmlUtil.escape(log.getDescription()) %></td>
                                </tr>
                                <% } %>
                            <% } else { %>
                                <tr>
                                    <td colspan="10" class="empty-state-box">No audit records match the selected filters.</td>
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
