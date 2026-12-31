<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List" %>
<%@ page import="com.inventory.model.Inventory" %>
<%@ page import="com.inventory.model.Warehouse" %>
<%@ page import="com.inventory.model.User" %>
<%@ page import="com.inventory.util.CsrfUtil" %>
<%
    request.setAttribute("activeNav", "inventory");
    List<Inventory> inventoryList = (List<Inventory>) request.getAttribute("inventoryList");
    List<Warehouse> warehouses = (List<Warehouse>) request.getAttribute("warehouses");
    User user = (session != null) ? (User) session.getAttribute("loggedInUser") : null;
    String role = (user != null) ? user.getRole() : "";

    String query = (String) request.getAttribute("paramQuery");
    Integer selectedWarehouseId = (Integer) request.getAttribute("paramWarehouseId");
    String stockStatus = (String) request.getAttribute("paramStockStatus");
    String error = (String) request.getAttribute("error");
    String message = request.getParameter("message");
    String csrf = CsrfUtil.getOrGenerateToken(session);
    String cp = request.getContextPath();

    int totalOnHand = 0;
    int totalReserved = 0;
    int totalAvailable = 0;
    int lowStockCount = 0;

    if (inventoryList != null) {
        for (Inventory inv : inventoryList) {
            totalOnHand += inv.getQuantity();
            totalReserved += inv.getReservedQuantity();
            totalAvailable += inv.getAvailableQuantity();
            if (inv.isLowStock() || inv.isOutOfStock()) {
                lowStockCount++;
            }
        }
    }
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Inventory Balances | Invora</title>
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
                    <h1>Warehouse Inventory Balances</h1>
                    <p>Real-time on-hand, reserved, and available stock levels across facilities.</p>
                </div>
                <div class="page-actions">
                    <% if ("ADMIN".equals(role) || "WAREHOUSE_MANAGER".equals(role)) { %>
                    <button type="button" class="btn btn-primary" onclick="openModal('adjustStockModal')">
                        <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2"><line x1="12" y1="5" x2="12" y2="19"></line><line x1="5" y1="12" x2="19" y2="12"></line></svg>
                        Adjust Stock Balance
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

            <!-- Balance Summary KPIs -->
            <div class="stats-grid">
                <div class="stat-card">
                    <div class="stat-top">
                        <span class="stat-label">Total Inventory</span>
                        <div class="stat-icon green">
                            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><path d="M21 16V8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.73l7 4a2 2 0 0 0 2 0l7-4A2 2 0 0 0 21 16z"></path></svg>
                        </div>
                    </div>
                    <div class="stat-value"><%= totalOnHand %></div>
                    <div class="stat-footer">Physical units on hand</div>
                </div>

                <div class="stat-card">
                    <div class="stat-top">
                        <span class="stat-label">Reserved Stock</span>
                        <div class="stat-icon orange">
                            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><circle cx="9" cy="21" r="1"></circle><circle cx="20" cy="21" r="1"></circle><path d="M1 1h4l2.68 13.39a2 2 0 0 0 2 1.61h9.72a2 2 0 0 0 2-1.61L23 6H6"></path></svg>
                        </div>
                    </div>
                    <div class="stat-value"><%= totalReserved %></div>
                    <div class="stat-footer">Allocated to open orders</div>
                </div>

                <div class="stat-card">
                    <div class="stat-top">
                        <span class="stat-label">Available Stock</span>
                        <div class="stat-icon blue">
                            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><polyline points="20 6 9 17 4 12"></polyline></svg>
                        </div>
                    </div>
                    <div class="stat-value"><%= totalAvailable %></div>
                    <div class="stat-footer">On-Hand minus Reserved</div>
                </div>

                <div class="stat-card">
                    <div class="stat-top">
                        <span class="stat-label">Stock Alerts</span>
                        <div class="stat-icon <%= lowStockCount > 0 ? "orange" : "slate" %>">
                            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><path d="M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"></path></svg>
                        </div>
                    </div>
                    <div class="stat-value"><%= lowStockCount %></div>
                    <div class="stat-footer">Low or out of stock items</div>
                </div>
            </div>

            <!-- Filters Bar -->
            <div class="data-card" style="margin-bottom: 20px; padding: 16px 20px;">
                <form method="get" action="<%= cp %>/inventory" style="display: flex; gap: 16px; flex-wrap: wrap; align-items: flex-end;">
                    <div style="flex: 2; min-width: 200px;">
                        <label class="form-label">Search Product / SKU</label>
                        <input type="text" name="query" class="form-control" placeholder="Search by SKU or name..." value="<%= query != null ? query : "" %>" />
                    </div>

                    <% if ("ADMIN".equals(role)) { %>
                    <div style="flex: 1; min-width: 180px;">
                        <label class="form-label">Warehouse Facility</label>
                        <select name="warehouseId" class="form-control">
                            <option value="0">All Warehouses</option>
                            <% if (warehouses != null) { for (Warehouse wh : warehouses) { %>
                                <option value="<%= wh.getWarehouseId() %>" <%= (selectedWarehouseId != null && selectedWarehouseId == wh.getWarehouseId()) ? "selected" : "" %>>
                                    <%= wh.getWarehouseName() %>
                                </option>
                            <% } } %>
                        </select>
                    </div>
                    <% } %>

                    <div style="flex: 1; min-width: 160px;">
                        <label class="form-label">Stock Status</label>
                        <select name="stockStatus" class="form-control">
                            <option value="">All Levels</option>
                            <option value="NORMAL" <%= "NORMAL".equals(stockStatus) ? "selected" : "" %>>Normal In Stock</option>
                            <option value="LOW" <%= "LOW".equals(stockStatus) ? "selected" : "" %>>Low Stock Alert</option>
                            <option value="OUT" <%= "OUT".equals(stockStatus) ? "selected" : "" %>>Out of Stock</option>
                        </select>
                    </div>

                    <div>
                        <button type="submit" class="btn btn-secondary">Filter Inventory</button>
                        <a href="<%= cp %>/inventory" class="btn btn-secondary" style="margin-left: 6px;">Clear</a>
                    </div>
                </form>
            </div>

            <!-- Inventory Data Table -->
            <div class="data-card">
                <div class="card-header-bar">
                    <div class="card-header-title">Authoritative Inventory Ledger</div>
                    <span class="badge badge-info"><%= inventoryList != null ? inventoryList.size() : 0 %> Inventory Records</span>
                </div>
                <div class="table-responsive">
                    <table class="invora-table">
                        <thead>
                            <tr>
                                <th>SKU</th>
                                <th>Product Name</th>
                                <th>Warehouse Location</th>
                                <th>On-Hand Qty</th>
                                <th>Reserved Qty</th>
                                <th>Available Qty</th>
                                <th>In-Transit</th>
                                <th>Stock Health</th>
                                <% if ("ADMIN".equals(role) || "WAREHOUSE_MANAGER".equals(role)) { %>
                                <th>Actions</th>
                                <% } %>
                            </tr>
                        </thead>
                        <tbody>
                            <% if (inventoryList != null && !inventoryList.isEmpty()) { %>
                                <% for (Inventory inv : inventoryList) { %>
                                <tr>
                                    <td style="font-weight: 700; font-family: monospace; color: var(--invora-blue);">
                                        <%= inv.getSku() != null ? inv.getSku() : "-" %>
                                    </td>
                                    <td style="font-weight: 600; color: var(--text-primary);"><%= inv.getProductName() %></td>
                                    <td><%= inv.getWarehouseName() %></td>
                                    <td style="font-weight: 700;"><%= inv.getQuantity() %></td>
                                    <td style="color: var(--color-warning); font-weight: 600;"><%= inv.getReservedQuantity() %></td>
                                    <td style="color: var(--color-success); font-weight: 800; font-size: 14px;"><%= inv.getAvailableQuantity() %></td>
                                    <td style="color: var(--text-muted);"><%= inv.getInTransitQuantity() %></td>
                                    <td>
                                        <% if (inv.getAvailableQuantity() == 0) { %>
                                            <span class="badge badge-danger">OUT OF STOCK</span>
                                        <% } else if (inv.isLowStock()) { %>
                                            <span class="badge badge-warning">LOW STOCK (<%= inv.getMinimumStock() %> min)</span>
                                        <% } else { %>
                                            <span class="badge badge-success">HEALTHY</span>
                                        <% } %>
                                    </td>
                                    <% if ("ADMIN".equals(role) || "WAREHOUSE_MANAGER".equals(role)) { %>
                                    <td>
                                        <button type="button" class="btn btn-secondary btn-sm"
                                                onclick="openAdjustModal('<%= inv.getProductId() %>', '<%= inv.getWarehouseId() %>', '<%= inv.getProductName() %>', '<%= inv.getWarehouseName() %>', <%= inv.getQuantity() %>, <%= inv.getReservedQuantity() %>)">
                                            Adjust
                                        </button>
                                    </td>
                                    <% } %>
                                </tr>
                                <% } %>
                            <% } else { %>
                                <tr>
                                    <td colspan="9" style="text-align: center; color: var(--text-muted); padding: 36px;">
                                        No inventory balances found matching the filter criteria.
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

<!-- Modal: Adjust Stock -->
<div class="modal-backdrop" id="adjustStockModal">
    <div class="modal-dialog">
        <div class="modal-header">
            <div class="modal-title">Record Stock Adjustment</div>
            <button type="button" class="modal-close-btn" onclick="closeModal('adjustStockModal')">&times;</button>
        </div>
        <form method="post" action="<%= cp %>/inventory">
            <input type="hidden" name="csrfToken" value="<%= csrf %>" />
            <input type="hidden" name="action" value="adjustStock" />
            <div class="modal-body">
                <div class="form-group">
                    <label class="form-label">Product</label>
                    <select name="productId" id="adjustProductId" class="form-control" required>
                        <% if (inventoryList != null) {
                            java.util.Set<Integer> seen = new java.util.HashSet<>();
                            for (Inventory inv : inventoryList) {
                                if (seen.add(inv.getProductId())) {
                        %>
                            <option value="<%= inv.getProductId() %>"><%= inv.getProductName() %> (<%= inv.getSku() %>)</option>
                        <% } } } %>
                    </select>
                </div>

                <div class="form-group">
                    <label class="form-label">Warehouse</label>
                    <select name="warehouseId" id="adjustWarehouseId" class="form-control" required>
                        <% if (warehouses != null) { for (Warehouse wh : warehouses) { %>
                            <option value="<%= wh.getWarehouseId() %>"><%= wh.getWarehouseName() %></option>
                        <% } } %>
                    </select>
                </div>

                <div class="form-group">
                    <label class="form-label">Quantity Change (+ to add, - to deduct)</label>
                    <input type="number" name="quantityChange" class="form-control" placeholder="e.g. 5 or -2" required />
                    <small style="color: var(--text-muted);">Stock reduction cannot cause available stock to drop below active reservations.</small>
                </div>

                <div class="form-group">
                    <label class="form-label">Mandatory Reason for Adjustment</label>
                    <input type="text" name="reason" class="form-control" placeholder="e.g. Physical inventory count correction, damaged units quarantined" required />
                </div>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn btn-secondary" onclick="closeModal('adjustStockModal')">Cancel</button>
                <button type="submit" class="btn btn-primary">Commit Stock Adjustment</button>
            </div>
        </form>
    </div>
</div>

<script>
    function openAdjustModal(prodId, whId, prodName, whName, onHand, reserved) {
        document.getElementById('adjustProductId').value = prodId;
        document.getElementById('adjustWarehouseId').value = whId;
        openModal('adjustStockModal');
    }
</script>

<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
