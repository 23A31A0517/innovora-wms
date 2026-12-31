<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List" %>
<%@ page import="com.inventory.model.WarehouseTask" %>
<%@ page import="com.inventory.util.CsrfUtil" %>
<%@ page import="com.inventory.util.HtmlUtil" %>
<%
    request.setAttribute("activeNav", "tasks");
    List<WarehouseTask> tasks = (List<WarehouseTask>) request.getAttribute("tasks");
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
    <title>My Tasks | Innovora WMS</title>
    <link rel="stylesheet" href="<%= cp %>/css/style.css">
</head>
<body>
<div class="app-shell">
    <%@ include file="/WEB-INF/views/layout/sidebar.jspf" %>
    <main class="main-content">
        <%@ include file="/WEB-INF/views/layout/header.jspf" %>
        <div class="content-container">

            <div class="breadcrumb-bar">
                <a href="<%= cp %>/dashboard">My Dashboard</a><span>/</span><span>My Tasks</span>
            </div>

            <div class="page-header">
                <div class="page-title-group">
                    <h1>My Tasks</h1>
                    <p>Active operational tasks assigned in your warehouse scope.</p>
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
                    <div class="card-header-title">Operational Task List</div>
                    <span class="badge badge-info"><%= tasks != null ? tasks.size() : 0 %> Pending</span>
                </div>
                <div class="table-responsive">
                    <table class="invora-table">
                        <thead>
                            <tr>
                                <th>Task Ref</th>
                                <th>Type</th>
                                <th>Reference</th>
                                <th>Warehouse</th>
                                <th>Priority</th>
                                <th>Due Date</th>
                                <th>Status</th>
                                <th>Action</th>
                            </tr>
                        </thead>
                        <tbody>
                            <% if (tasks != null && !tasks.isEmpty()) { %>
                                <% for (WarehouseTask t : tasks) {
                                    String prio = t.getPriority() != null ? t.getPriority() : "MEDIUM";
                                    String prioClass = "URGENT".equals(prio) || "HIGH".equals(prio) ? "badge-danger" : "badge-warning";
                                %>
                                <tr>
                                    <td style="font-weight:700;color:var(--text-primary);"><%= HtmlUtil.escape(t.getTaskReference()) %></td>
                                    <td><span class="badge badge-neutral"><%= HtmlUtil.escape(t.getTaskType().replace("_", " ")) %></span></td>
                                    <td><%= HtmlUtil.escape(t.getProductOrShipmentRef()) %></td>
                                    <td><%= HtmlUtil.escape(t.getWarehouseName()) %></td>
                                    <td><span class="badge <%= prioClass %>"><%= HtmlUtil.escape(prio) %></span></td>
                                    <td><%= t.getDueDate() != null ? t.getDueDate().toString() : "-" %></td>
                                    <td><span class="badge badge-info"><%= HtmlUtil.escape(t.getStatus().replace("_", " ")) %></span></td>
                                    <td>
                                        <div style="display:flex;gap:6px;">
                                            <a href="<%= cp %><%= HtmlUtil.escape(t.getActionUrl()) %>" class="btn btn-primary btn-sm"><%= HtmlUtil.escape(t.getActionLabel()) %></a>
                                            <% if (t.getTaskId() > 0) { %>
                                            <form method="post" action="<%= cp %>/tasks" style="margin:0;">
                                                <input type="hidden" name="csrfToken" value="<%= csrf %>" />
                                                <input type="hidden" name="action" value="completeTask" />
                                                <input type="hidden" name="taskId" value="<%= t.getTaskId() %>" />
                                                <button type="submit" class="btn btn-secondary btn-sm">Complete</button>
                                            </form>
                                            <% } %>
                                        </div>
                                    </td>
                                </tr>
                                <% } %>
                            <% } else { %>
                                <tr><td colspan="8" class="empty-state-box">No pending tasks in your queue.</td></tr>
                            <% } %>
                        </tbody>
                    </table>
                </div>
            </div>

        </div>
    </main>
</div>
<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
