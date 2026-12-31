<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List" %>
<%@ page import="com.inventory.model.StockCount" %>
<%@ page import="com.inventory.model.StockCountItem" %>
<%@ page import="com.inventory.model.Warehouse" %>
<%@ page import="com.inventory.model.User" %>
<%@ page import="com.inventory.util.CsrfUtil" %>
<%
    request.setAttribute("activeNav", "stock-counts");
    List<StockCount> counts = (List<StockCount>) request.getAttribute("counts");
    List<Warehouse> warehouses = (List<Warehouse>) request.getAttribute("warehouses");
    StockCount activeCount = (StockCount) request.getAttribute("activeCount");

    User user = (session != null) ? (User) session.getAttribute("loggedInUser") : null;
    String role = (user != null) ? user.getRole() : "";

    String error = (String) request.getAttribute("error");
    String message = request.getParameter("message");
    String csrf = CsrfUtil.getOrGenerateToken(session);
    String cp = request.getContextPath();

    int totalCounts = counts != null ? counts.size() : 0;
    int inProgressCount = 0;
    int completedCount = 0;

    if (counts != null) {
        for (StockCount sc : counts) {
            if ("IN_PROGRESS".equals(sc.getStatus())) inProgressCount++;
            else if ("COMPLETED".equals(sc.getStatus())) completedCount++;
        }
    }
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Physical Stock Counts & Audits | Invora</title>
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
                    <h1>Physical Stock Counts & Discrepancy Audits</h1>
                    <p>Conduct physical inventory counts, calculate variances against system balances, and reconcile audit adjustments.</p>
                </div>
                <div class="page-actions">
                    <% if (!"VIEWER".equals(role)) { %>
                    <button type="button" class="btn btn-primary" onclick="openModal('startCountModal')">
                        <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2"><line x1="12" y1="5" x2="12" y2="19"></line><line x1="5" y1="12" x2="19" y2="12"></line></svg>
                        Start Count Session
                    </button>
                    <% } %>
                </div>
            </div>

            <% if (error != null) { %>
                <div class="alert-toast error">
                    <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="10"></circle><line x1="12" y1="8" x2="12" y2="12"></line><line x1="12" y1="16" x2="12.01" y2="16"></line></svg>
                    <span><%= error %></span>
                </div>
            <% } %>

            <% if (message != null) { %>
                <div class="alert-toast success">
                    <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2"><polyline points="20 6 9 17 4 12"></polyline></svg>
                    <span><%= message %></span>
                </div>
            <% } %>

            <!-- Count Session KPIs -->
            <div class="stats-grid">
                <div class="stat-card">
                    <div class="stat-top">
                        <span class="stat-label">Total Count Sessions</span>
                        <div class="stat-icon blue">
                            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><path d="M9 11l3 3L22 4"></path><path d="M21 12v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h11"></path></svg>
                        </div>
                    </div>
                    <div class="stat-value"><%= totalCounts %></div>
                    <div class="stat-footer">Audit cycles initiated</div>
                </div>

                <div class="stat-card">
                    <div class="stat-top">
                        <span class="stat-label">In-Progress Counts</span>
                        <div class="stat-icon amber">
                            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="10"></circle><polyline points="12 6 12 12 16 14"></polyline></svg>
                        </div>
                    </div>
                    <div class="stat-value"><%= inProgressCount %></div>
                    <div class="stat-footer">Active counts on warehouse floor</div>
                </div>

                <div class="stat-card">
                    <div class="stat-top">
                        <span class="stat-label">Reconciled & Closed</span>
                        <div class="stat-icon green">
                            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><polyline points="20 6 9 17 4 12"></polyline></svg>
                        </div>
                    </div>
                    <div class="stat-value"><%= completedCount %></div>
                    <div class="stat-footer">Balanced against ledger</div>
                </div>
            </div>

            <!-- Active Session Details if selected -->
            <% if (activeCount != null) { %>
            <div class="data-card" style="border: 2px solid var(--invora-blue);">
                <div class="card-header-bar" style="background: #f0f9ff;">
                    <div>
                        <div class="card-header-title" style="color: var(--invora-blue-dark);">
                            Session #<%= activeCount.getCountId() %> &bull; <%= activeCount.getWarehouseName() %>
                        </div>
                        <div style="font-size: 12px; color: var(--text-muted); margin-top: 2px;">
                            Started by <%= activeCount.getConductedByName() %> on <%= activeCount.getCreatedAt() != null ? activeCount.getCreatedAt().toString().replace("T", " ") : "" %>
                            &bull; Status: <strong><%= activeCount.getStatus() %></strong>
                        </div>
                    </div>
                    <div style="display: flex; gap: 8px;">
                        <% if ("IN_PROGRESS".equals(activeCount.getStatus()) && ("ADMIN".equals(role) || "WAREHOUSE_MANAGER".equals(role))) { %>
                            <form method="post" action="<%= cp %>/stock-counts">
                                <input type="hidden" name="csrfToken" value="<%= csrf %>" />
                                <input type="hidden" name="action" value="reconcile" />
                                <input type="hidden" name="countId" value="<%= activeCount.getCountId() %>" />
                                <button type="submit" class="btn btn-primary" onclick="return confirm('Reconcile and commit balance adjustments for all discrepancies in this count?');">
                                    Reconcile & Apply Adjustments
                                </button>
                            </form>
                        <% } %>
                        <a href="<%= cp %>/stock-counts" class="btn btn-secondary btn-sm">Close View</a>
                    </div>
                </div>
                <div class="table-responsive">
                    <table class="invora-table">
                        <thead>
                            <tr>
                                <th>SKU</th>
                                <th>Product Name</th>
                                <th>System Recorded Balance</th>
                                <th>Physical Counted Qty</th>
                                <th>Discrepancy (Variance)</th>
                                <% if ("IN_PROGRESS".equals(activeCount.getStatus()) && !"VIEWER".equals(role)) { %>
                                <th>Update Count</th>
                                <% } %>
                            </tr>
                        </thead>
                        <tbody>
                            <% if (activeCount.getItems() != null && !activeCount.getItems().isEmpty()) { %>
                                <% for (StockCountItem item : activeCount.getItems()) { %>
                                <tr>
                                    <td style="font-weight: 700; font-family: monospace; color: var(--invora-blue);"><%= item.getSku() %></td>
                                    <td style="font-weight: 600; color: var(--text-primary);"><%= item.getProductName() %></td>
                                    <td style="font-weight: 600;"><%= item.getSystemQuantity() %></td>
                                    <td style="font-weight: 800; font-size: 14px;"><%= item.getCountedQuantity() %></td>
                                    <td>
                                        <%
                                            int disc = item.getDiscrepancy();
                                            if (disc == 0) {
                                        %>
                                            <span class="badge badge-success">BALANCED (0)</span>
                                        <% } else if (disc > 0) { %>
                                            <span class="badge badge-info">+<%= disc %> SURPLUS</span>
                                        <% } else { %>
                                            <span class="badge badge-danger"><%= disc %> DEFICIT</span>
                                        <% } %>
                                    </td>
                                    <% if ("IN_PROGRESS".equals(activeCount.getStatus()) && !"VIEWER".equals(role)) { %>
                                    <td>
                                        <form method="post" action="<%= cp %>/stock-counts" style="display: flex; gap: 8px; align-items: center;">
                                            <input type="hidden" name="csrfToken" value="<%= csrf %>" />
                                            <input type="hidden" name="action" value="recordCount" />
                                            <input type="hidden" name="countId" value="<%= activeCount.getCountId() %>" />
                                            <input type="hidden" name="productId" value="<%= item.getProductId() %>" />
                                            <input type="number" name="countedQuantity" value="<%= item.getCountedQuantity() %>" min="0" class="form-control" style="width: 80px; padding: 4px 8px;" required />
                                            <button type="submit" class="btn btn-secondary btn-sm">Save</button>
                                        </form>
                                    </td>
                                    <% } %>
                                </tr>
                                <% } %>
                            <% } %>
                        </tbody>
                    </table>
                </div>
            </div>
            <% } %>

            <!-- All Count Sessions Table -->
            <div class="data-card">
                <div class="card-header-bar">
                    <div class="card-header-title">Physical Count Audit History</div>
                    <span class="badge badge-info"><%= totalCounts %> Sessions</span>
                </div>
                <div class="table-responsive">
                    <table class="invora-table">
                        <thead>
                            <tr>
                                <th>Session ID</th>
                                <th>Facility</th>
                                <th>Conducted By</th>
                                <th>Status</th>
                                <th>Notes</th>
                                <th>Started At</th>
                                <th>Completed At</th>
                                <th>Action</th>
                            </tr>
                        </thead>
                        <tbody>
                            <% if (counts != null && !counts.isEmpty()) { %>
                                <% for (StockCount sc : counts) { %>
                                <tr>
                                    <td style="font-weight: 700;">#<%= sc.getCountId() %></td>
                                    <td style="font-weight: 600; color: var(--text-primary);"><%= sc.getWarehouseName() %></td>
                                    <td><%= sc.getConductedByName() %></td>
                                    <td>
                                        <% if ("COMPLETED".equals(sc.getStatus())) { %>
                                            <span class="badge badge-success">COMPLETED</span>
                                        <% } else if ("IN_PROGRESS".equals(sc.getStatus())) { %>
                                            <span class="badge badge-warning">IN PROGRESS</span>
                                        <% } else { %>
                                            <span class="badge badge-neutral"><%= sc.getStatus() %></span>
                                        <% } %>
                                    </td>
                                    <td style="max-width: 200px;"><%= sc.getNotes() != null ? sc.getNotes() : "-" %></td>
                                    <td><%= sc.getCreatedAt() != null ? sc.getCreatedAt().toString().replace("T", " ") : "-" %></td>
                                    <td><%= sc.getCompletedAt() != null ? sc.getCompletedAt().toString().replace("T", " ") : "In Progress" %></td>
                                    <td>
                                        <a href="<%= cp %>/stock-counts?countId conclude=<%= sc.getCountId() %>" class="btn btn-secondary btn-sm"
                                           onclick="location.href='<%= cp %>/stock-counts?countId=<%= sc.getCountId() %>'; return false;">
                                            Inspect Counts
                                        </a>
                                    </td>
                                </tr>
                                <% } %>
                            <% } else { %>
                                <tr>
                                    <td colspan="8" style="text-align: center; color: var(--text-muted); padding: 36px;">
                                        No stock count audit sessions conducted in this warehouse scope.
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

<!-- Modal: Start Count Session -->
<div class="modal-backdrop" id="startCountModal">
    <div class="modal-dialog">
        <div class="modal-header">
            <div class="modal-title">Initiate Physical Stock Count Session</div>
            <button type="button" class="modal-close-btn" onclick="closeModal('startCountModal')">&times;</button>
        </div>
        <form method="post" action="<%= cp %>/stock-counts">
            <input type="hidden" name="csrfToken" value="<%= csrf %>" />
            <input type="hidden" name="action" value="startCount" />
            <div class="modal-body">
                <div class="form-group">
                    <label class="form-label">Warehouse Facility</label>
                    <select name="warehouseId" class="form-control" required>
                        <% if (warehouses != null) { for (Warehouse wh : warehouses) { %>
                            <option value="<%= wh.getWarehouseId() %>"><%= wh.getWarehouseName() %> (<%= wh.getLocation() %>)</option>
                        <% } } %>
                    </select>
                </div>
                <div class="form-group">
                    <label class="form-label">Audit Scope / Notes</label>
                    <input type="text" name="notes" class="form-control" placeholder="e.g. Q4 Annual Stock Audit, Electronics Aisle Count" required />
                </div>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn btn-secondary" onclick="closeModal('startCountModal')">Cancel</button>
                <button type="submit" class="btn btn-primary">Start Physical Count</button>
            </div>
        </form>
    </div>
</div>

<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
