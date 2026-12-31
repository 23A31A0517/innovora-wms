<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List" %>
<%@ page import="java.util.Map" %>
<%@ page import="com.inventory.model.Warehouse" %>
<%@ page import="com.inventory.model.WarehouseTask" %>
<%@ page import="com.inventory.util.HtmlUtil" %>
<%
    request.setAttribute("activeNav", "dashboard");

    Warehouse assignedWarehouse = (Warehouse) request.getAttribute("assignedWarehouse");
    Map<String, Integer> workSummary = (Map<String, Integer>) request.getAttribute("workSummary");
    List<WarehouseTask> taskQueue = (List<WarehouseTask>) request.getAttribute("taskQueue");

    int assignedTasks = (workSummary != null && workSummary.get("assignedTasks") != null) ? workSummary.get("assignedTasks") : 0;
    int completedToday = (workSummary != null && workSummary.get("completedToday") != null) ? workSummary.get("completedToday") : 0;
    int receivingTasks = (workSummary != null && workSummary.get("receivingTasks") != null) ? workSummary.get("receivingTasks") : 0;
    int pendingTasks = (workSummary != null && workSummary.get("pendingTasks") != null) ? workSummary.get("pendingTasks") : 0;

    String cp = request.getContextPath();
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>My Work | Innovora WMS</title>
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
                    <h1>My Work</h1>
                    <p>
                        <% if (assignedWarehouse != null) { %>
                            Assigned execution queue for <strong><%= HtmlUtil.escape(assignedWarehouse.getWarehouseName()) %></strong> (<%= HtmlUtil.escape(assignedWarehouse.getLocation()) %>).
                        <% } else { %>
                            Personal operational tasks and warehouse floor queue.
                        <% } %>
                    </p>
                </div>
                <div class="page-actions">
                    <a href="<%= cp %>/receiving" class="btn btn-secondary btn-sm">Receiving</a>
                    <a href="<%= cp %>/picking" class="btn btn-secondary btn-sm">Picking &amp; Packing</a>
                    <a href="<%= cp %>/stock-counts" class="btn btn-primary btn-sm">Stock Counts</a>
                </div>
            </div>

            <!-- Four Task-Oriented KPI Cards -->
            <div class="stats-grid-4">
                <a href="<%= cp %>/tasks" class="stat-card">
                    <div class="stat-top">
                        <span class="stat-label">Assigned Tasks</span>
                        <div class="stat-icon blue">
                            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><path d="M9 11l3 3L22 4"></path><path d="M21 12v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h11"></path></svg>
                        </div>
                    </div>
                    <div class="stat-value"><%= assignedTasks %></div>
                    <div class="stat-footer">Open items in your queue</div>
                </a>

                <a href="<%= cp %>/stock-transactions" class="stat-card">
                    <div class="stat-top">
                        <span class="stat-label">Completed Today</span>
                        <div class="stat-icon green">
                            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><polyline points="20 6 9 17 4 12"></polyline></svg>
                        </div>
                    </div>
                    <div class="stat-value"><%= completedToday %></div>
                    <div class="stat-footer">Activities logged today</div>
                </a>

                <a href="<%= cp %>/receiving" class="stat-card">
                    <div class="stat-top">
                        <span class="stat-label">Receiving Tasks</span>
                        <div class="stat-icon amber">
                            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><polyline points="17 1 21 5 17 9"></polyline><path d="M3 11V9a4 4 0 0 1 4-4h14"></path></svg>
                        </div>
                    </div>
                    <div class="stat-value"><%= receivingTasks %></div>
                    <div class="stat-footer">Inbound deliveries awaiting verification</div>
                </a>

                <a href="<%= cp %>/tasks" class="stat-card">
                    <div class="stat-top">
                        <span class="stat-label">Pending Tasks</span>
                        <div class="stat-icon purple">
                            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="10"></circle><polyline points="12 6 12 12 16 14"></polyline></svg>
                        </div>
                    </div>
                    <div class="stat-value"><%= pendingTasks %></div>
                    <div class="stat-footer">Total open warehouse floor tasks</div>
                </a>
            </div>

            <!-- Actionable Task Queue -->
            <div class="data-card">
                <div class="card-header-bar">
                    <div class="card-header-title">My Operational Task Queue</div>
                    <a href="<%= cp %>/tasks" class="btn btn-secondary btn-sm">View Full Task Queue</a>
                </div>
                <div class="table-responsive">
                    <table class="invora-table">
                        <thead>
                            <tr>
                                <th>Task Reference</th>
                                <th>Task Type</th>
                                <th>Product / Shipment Ref</th>
                                <th>Warehouse</th>
                                <th>Priority</th>
                                <th>Due Date</th>
                                <th>Status</th>
                                <th>Action</th>
                            </tr>
                        </thead>
                        <tbody>
                            <% if (taskQueue != null && !taskQueue.isEmpty()) { %>
                                <% for (WarehouseTask task : taskQueue) {
                                    String prio = task.getPriority() != null ? task.getPriority() : "MEDIUM";
                                    String prioClass = "URGENT".equals(prio) || "HIGH".equals(prio) ? "badge-danger" : ("MEDIUM".equals(prio) ? "badge-warning" : "badge-neutral");
                                    String st = task.getStatus() != null ? task.getStatus() : "PENDING";
                                    String stClass = "IN_PROGRESS".equals(st) || "RECEIVING".equals(st) ? "badge-info" : "badge-warning";
                                %>
                                <tr>
                                    <td style="font-weight:700;color:var(--text-primary);"><%= HtmlUtil.escape(task.getTaskReference()) %></td>
                                    <td><span class="badge badge-neutral"><%= HtmlUtil.escape(task.getTaskType().replace("_", " ")) %></span></td>
                                    <td style="font-weight:600;"><%= HtmlUtil.escape(task.getProductOrShipmentRef()) %></td>
                                    <td><%= HtmlUtil.escape(task.getWarehouseName()) %></td>
                                    <td><span class="badge <%= prioClass %>"><%= HtmlUtil.escape(prio) %></span></td>
                                    <td><%= task.getDueDate() != null ? task.getDueDate().toString() : "-" %></td>
                                    <td><span class="badge <%= stClass %>"><%= HtmlUtil.escape(st.replace("_", " ")) %></span></td>
                                    <td>
                                        <a href="<%= cp %><%= HtmlUtil.escape(task.getActionUrl()) %>" class="btn btn-primary btn-sm">
                                            <%= HtmlUtil.escape(task.getActionLabel()) %>
                                        </a>
                                    </td>
                                </tr>
                                <% } %>
                            <% } else { %>
                                <tr>
                                    <td colspan="8" class="empty-state-box">
                                        No pending warehouse tasks in your assigned queue. Use the sidebar to start a stock count or lookup inventory.
                                    </td>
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
