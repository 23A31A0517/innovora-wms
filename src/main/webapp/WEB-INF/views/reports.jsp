<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
    <%@ page import="java.util.List" %>
        <%@ page import="java.util.Map" %>
            <%@ page import="com.inventory.model.ReportSummary" %>
                <%@ page import="com.inventory.model.User" %>
                    <%@ page import="com.inventory.model.Warehouse" %>
                        <%@ page import="com.inventory.util.AccessControlUtil" %>
                            <%@ page import="com.inventory.util.HtmlUtil" %>
                                <% request.setAttribute("activeNav", "reports" ); User currentUser=(session !=null) ?
                                    (User) session.getAttribute("loggedInUser") : null; ReportSummary
                                    summary=(ReportSummary) request.getAttribute("summary"); List<Warehouse> warehouses
                                    = (List<Warehouse>) request.getAttribute("warehouses");
                                        Integer paramWarehouseId = (Integer) request.getAttribute("paramWarehouseId");
                                        String paramFromDate = (String) request.getAttribute("paramFromDate");
                                        String paramToDate = (String) request.getAttribute("paramToDate");

                                        String cp = request.getContextPath();
                                        String exportUrl = cp + "/reports?export=csv"
                                        + (paramWarehouseId != null ? "&warehouseId=" + paramWarehouseId : "")
                                        + (paramFromDate != null && !paramFromDate.isBlank() ? "&fromDate=" +
                                        HtmlUtil.escape(paramFromDate) : "")
                                        + (paramToDate != null && !paramToDate.isBlank() ? "&toDate=" +
                                        HtmlUtil.escape(paramToDate) : "");
                                        %>
                                        <!DOCTYPE html>
                                        <html lang="en">

                                        <head>
                                            <meta charset="UTF-8">
                                            <meta name="viewport" content="width=device-width, initial-scale=1.0">
                                            <title>Operational Reports | Innovora WMS</title>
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
                                                                    <span>Operational Reports</span>
                                                                </div>

                                                                <div class="page-header">
                                                                    <div class="page-title-group">
                                                                        <h1>Operational Reports</h1>
                                                                        <p>Warehouse-scoped performance metrics for
                                                                            inventory availability, procurement,
                                                                            shipments, and stock count accuracy.</p>
                                                                    </div>
                                                                    <div class="page-actions">
                                                                        <a href="<%= exportUrl %>"
                                                                            class="btn btn-primary">Export CSV
                                                                            Report</a>
                                                                    </div>
                                                                </div>

                                                                <!-- Date & Warehouse Filter Bar -->
                                                                <form method="get" action="<%= cp %>/reports"
                                                                    class="filter-bar">
                                                                    <% if (AccessControlUtil.isAdmin(currentUser)) { %>
                                                                        <div class="filter-field">
                                                                            <label>Warehouse</label>
                                                                            <select name="warehouseId"
                                                                                class="form-control">
                                                                                <option value="">All Authorized
                                                                                    Warehouses</option>
                                                                                <% if (warehouses !=null) { for
                                                                                    (Warehouse wh : warehouses) { %>
                                                                                    <option
                                                                                        value="<%= wh.getWarehouseId() %>"
                                                                                        <%=(paramWarehouseId !=null &&
                                                                                        paramWarehouseId==wh.getWarehouseId())
                                                                                        ? "selected" : "" %>>
                                                                                        <%= HtmlUtil.escape(wh.getWarehouseName())
                                                                                            %>
                                                                                    </option>
                                                                                    <% } } %>
                                                                            </select>
                                                                        </div>
                                                                        <% } %>
                                                                            <div class="filter-field">
                                                                                <label>From Date</label>
                                                                                <input type="date" name="fromDate"
                                                                                    class="form-control"
                                                                                    value="<%= paramFromDate != null ? HtmlUtil.escape(paramFromDate) : "" %>" />
                                                                            </div>
                                                                            <div class="filter-field">
                                                                                <label>To Date</label>
                                                                                <input type="date" name="toDate"
                                                                                    class="form-control"
                                                                                    value="<%= paramToDate != null ? HtmlUtil.escape(paramToDate) : "" %>" />
                                                                            </div>
                                                                            <div style="display:flex;gap:8px;">
                                                                                <button type="submit"
                                                                                    class="btn btn-secondary">Apply
                                                                                    Filters</button>
                                                                                <a href="<%= cp %>/reports"
                                                                                    class="btn btn-secondary">Reset</a>
                                                                            </div>
                                                                </form>

                                                                <p class="text-muted" style="margin:12px 0;">Date filters apply to period activity. Inventory availability, low-stock locations, open discrepancies, and pending tasks are current-state snapshots.</p>
                                                                <div class="stats-grid-4">
                                                                    <div class="stat-card">
                                                                        <div class="stat-top"><span
                                                                                class="stat-label">Inventory
                                                                                Availability</span></div>
                                                                        <div class="stat-value">
                                                                            <%= summary !=null ?
                                                                                summary.getAvailableUnits() : 0 %>
                                                                        </div>
                                                                        <div class="stat-breakdown">
                                                                            <span>Total: <%= summary !=null ?
                                                                                    summary.getTotalInventoryUnits() : 0
                                                                                    %></span>
                                                                            <span>Reserved: <%= summary !=null ?
                                                                                    summary.getReservedUnits() : 0 %>
                                                                                    </span>
                                                                        </div>
                                                                    </div>

                                                                    <div class="stat-card">
                                                                        <div class="stat-top"><span
                                                                                class="stat-label">Purchase Order
                                                                                Status</span></div>
                                                                        <div class="stat-value">
                                                                            <%= summary !=null ?
                                                                                summary.getTotalPurchaseOrders() : 0 %>
                                                                        </div>
                                                                        <div class="stat-breakdown">
                                                                            <span>Pending: <%= summary !=null ?
                                                                                    summary.getPendingPurchaseOrders() :
                                                                                    0 %></span>
                                                                            <span>Completed: <%= summary !=null ?
                                                                                    summary.getCompletedPurchaseOrders()
                                                                                    : 0 %></span>
                                                                        </div>
                                                                    </div>

                                                                    <div class="stat-card">
                                                                        <div class="stat-top"><span
                                                                                class="stat-label">Shipment
                                                                                Performance</span></div>
                                                                        <div class="stat-value">
                                                                            <%= summary !=null ?
                                                                                (summary.getInboundShipmentsTotal() +
                                                                                summary.getOutboundShipmentsTotal()) : 0
                                                                                %>
                                                                        </div>
                                                                        <div class="stat-breakdown">
                                                                            <span>Inbound Rec: <%= summary !=null ?
                                                                                    summary.getInboundShipmentsReceived()
                                                                                    : 0 %>/<%= summary !=null ?
                                                                                        summary.getInboundShipmentsTotal()
                                                                                        : 0 %></span>
     <span>Inbound Putaway: <%= summary != null ? summary.getInboundShipmentsPutaway() : 0 %></span>
                                                                            <span>Outbound Del: <%= summary !=null ?
                                                                                    summary.getOutboundShipmentsDelivered()
                                                                                    : 0 %>/<%= summary !=null ?
                                                                                        summary.getOutboundShipmentsTotal()
                                                                                        : 0 %></span>
                                                                            <span>Delayed: <%= summary !=null ?
                                                                                    summary.getDelayedShipments() : 0 %>
                                                                                    </span>
                                                                        </div>
                                                                    </div>

                                                                    <div class="stat-card">
                                                                        <div class="stat-top"><span
                                                                                class="stat-label">Stock Count
                                                                                Accuracy</span></div>
                                                                        <div class="stat-value">
                                                                            <%= summary !=null ?
                                                                                summary.getStockCountAccuracyPct() :
                                                                                100.0 %>%
                                                                        </div>
                                                                        <div class="stat-breakdown">
                                                                            <span>Counts: <%= summary !=null ?
                                                                                    summary.getCompletedStockCounts() :
                                                                                    0 %></span>
                                                                            <span>Open Discrepancies: <%= summary !=null
                                                                                    ? summary.getOpenDiscrepancies() : 0
                                                                                    %></span>
     <span>Pending Tasks: <%= summary != null ? summary.getPendingTasksCount() : 0 %></span>
                                                                        </div>
                                                                    </div>
                                                                </div>

                                                                <!-- Throughput Summary Row -->
                                                                <div class="stats-grid-4">
                                                                    <div class="stat-card">
                                                                        <div class="stat-top"><span
                                                                                class="stat-label">Active SKUs</span>
                                                                        </div>
                                                                        <div class="stat-value">
                                                                            <%= summary !=null ?
                                                                                summary.getTotalProducts() : 0 %>
                                                                        </div>
                                                                        <div class="stat-footer">Active catalog items
                                                                        </div>
                                                                    </div>
                                                                    <div class="stat-card">
                                                                        <div class="stat-top"><span
                                                                                class="stat-label">Low-Stock Locations</span></div>
                                                                        <div class="stat-value"
                                                                            <% if (summary != null && summary.getLowStockProducts() > 0) { %>style="color:var(--color-warning);"<% } %>>
                                                                            <%= summary !=null ?
                                                                                summary.getLowStockProducts() : 0 %>
                                                                        </div>
                                                                        <div class="stat-footer">At or below minimum
                                                                            stock</div>
                                                                    </div>
                                                                    <div class="stat-card">
                                                                        <div class="stat-top"><span
                                                                                class="stat-label">Inbound Volume</span>
                                                                        </div>
                                                                        <div class="stat-value">
                                                                            <%= summary !=null ?
                                                                                summary.getStockInUnits() : 0 %>
                                                                        </div>
                                                                        <div class="stat-footer">Units received in
                                                                            period</div>
                                                                    </div>
                                                                    <div class="stat-card">
                                                                        <div class="stat-top"><span
                                                                                class="stat-label">Outbound
                                                                                Volume</span></div>
                                                                        <div class="stat-value">
                                                                            <%= summary !=null ?
                                                                                summary.getStockOutUnits() : 0 %>
                                                                        </div>
                                                                        <div class="stat-footer">Units issued/sold in
                                                                            period</div>
                                                                    </div>
                                                                </div>

                                                                <!-- Detailed Tables -->
                                                                <div class="workspace-grid-2">
                                                                    <div class="data-card">
                                                                        <div class="card-header-bar">
                                                                            <div class="card-header-title">Low-Stock Locations Requiring Replenishment</div>
                                                                            <a href="<%= cp %>/inventory?stockStatus=LOW"
                                                                                class="btn btn-secondary btn-sm">Inspect
                                                                                Inventory</a>
                                                                        </div>
                                                                        <div class="table-responsive">
                                                                            <table class="invora-table">
                                                                                <thead>
                                                                                    <tr>
                                                                                        <th>SKU</th>
                                                                                        <th>Product</th>
                                                                                        <th>Warehouse</th>
                                                                                        <th>Available</th>
                                                                                        <th>Minimum</th>
                                                                                    </tr>
                                                                                </thead>
                                                                                <tbody>
                                                                                    <% if (summary !=null &&
                                                                                        summary.getLowStockList() !=null
                                                                                        &&
                                                                                        !summary.getLowStockList().isEmpty())
                                                                                        { %>
                                                                                        <% for (Map<String, Object> item
                                                                                            : summary.getLowStockList())
                                                                                            { %>
                                                                                            <tr>
                                                                                                <td>
                                                                                                    <%= HtmlUtil.escape(item.get("sku"))
                                                                                                        %>
                                                                                                </td>
                                                                                                <td
                                                                                                    style="font-weight:600;color:var(--text-primary);">
                                                                                                    <%= HtmlUtil.escape(item.get("productName"))
                                                                                                        %>
                                                                                                </td>
                                                                                                <td>
                                                                                                    <%= HtmlUtil.escape(item.get("warehouseName"))
                                                                                                        %>
                                                                                                </td>
                                                                                                <td
                                                                                                    style="font-weight:700;color:var(--color-danger);">
                                                                                                    <%= item.get("available")
                                                                                                        %>
                                                                                                </td>
                                                                                                <td>
                                                                                                    <%= item.get("minimumStock")
                                                                                                        %>
                                                                                                </td>
                                                                                            </tr>
                                                                                            <% } %>
                                                                                                <% } else { %>
                                                                                                    <tr>
                                                                                                        <td colspan="5"
                                                                                                            class="empty-state-box">
                                                                                                            No low-stock locations in this
                                                                                                            warehouse
                                                                                                            scope.</td>
                                                                                                    </tr>
                                                                                                    <% } %>
                                                                                </tbody>
                                                                            </table>
                                                                        </div>
                                                                    </div>

                                                                    <div class="data-card">
                                                                        <div class="card-header-bar">
                                                                            <div class="card-header-title">Supplier
                                                                                Fulfillment Performance</div>
                                                                            <a href="<%= cp %>/suppliers"
                                                                                class="btn btn-secondary btn-sm">Supplier
                                                                                Directory</a>
                                                                        </div>
                                                                        <div class="table-responsive">
                                                                            <table class="invora-table">
                                                                                <thead>
                                                                                    <tr>
                                                                                        <th>Supplier</th>
                                                                                        <th>Total POs</th>
                                                                                        <th>Received</th>
                                                                                        <th>Cancelled / Rejected</th>
                                                                                        <th>Fulfillment Rate</th>
                                                                                    </tr>
                                                                                </thead>
                                                                                <tbody>
                                                                                    <% if (summary !=null &&
                                                                                        summary.getSupplierPerformanceList()
                                                                                        !=null &&
                                                                                        !summary.getSupplierPerformanceList().isEmpty())
                                                                                        { %>
                                                                                        <% for (Map<String, Object> sp :
                                                                                            summary.getSupplierPerformanceList())
                                                                                            { %>
                                                                                            <tr>
                                                                                                <td
                                                                                                    style="font-weight:600;color:var(--text-primary);">
                                                                                                    <%= HtmlUtil.escape(sp.get("supplierName"))
                                                                                                        %>
                                                                                                </td>
                                                                                                <td>
                                                                                                    <%= sp.get("totalOrders")
                                                                                                        %>
                                                                                                </td>
                                                                                                <td>
                                                                                                    <%= sp.get("receivedOrders")
                                                                                                        %>
                                                                                                </td>
                                                                                                <td>
                                                                                                    <%= sp.get("cancelledOrders")
                                                                                                        %>
                                                                                                </td>
                                                                                                <td><span
                                                                                                        class="badge badge-info">
                                                                                                        <%= sp.get("rate")
                                                                                                            %>%
                                                                                                    </span></td>
                                                                                            </tr>
                                                                                            <% } %>
                                                                                                <% } else { %>
                                                                                                    <tr>
                                                                                                        <td colspan="5"
                                                                                                            class="empty-state-box">
                                                                                                            No supplier
                                                                                                            order
                                                                                                            metrics in
                                                                                                            this period.
                                                                                                        </td>
                                                                                                    </tr>
                                                                                                    <% } %>
                                                                                </tbody>
                                                                            </table>
                                                                        </div>
                                                                    </div>
                                                                </div>

                                                            </div>
                                                    </main>
                                            </div>

                                            <%@ include file="/WEB-INF/views/layout/footer.jspf" %>