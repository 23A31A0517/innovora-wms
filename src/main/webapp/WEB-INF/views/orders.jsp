<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List" %>
<%@ page import="com.inventory.model.Product" %>
<%@ page import="com.inventory.model.PurchaseOrder" %>
<%@ page import="com.inventory.model.PurchaseOrderItem" %>
<%@ page import="com.inventory.model.Supplier" %>
<%@ page import="com.inventory.model.User" %>
<%@ page import="com.inventory.model.Warehouse" %>
<%@ page import="com.inventory.util.AccessControlUtil" %>
<%@ page import="com.inventory.util.CsrfUtil" %>
<%@ page import="com.inventory.util.HtmlUtil" %>
<%
    request.setAttribute("activeNav", "orders");

    User currentUser = (session != null) ? (User) session.getAttribute("loggedInUser") : null;
    boolean canManageOrders = Boolean.TRUE.equals(request.getAttribute("canManageOrders"));
    List<PurchaseOrder> orders = (List<PurchaseOrder>) request.getAttribute("orders");
    List<Supplier> suppliers = (List<Supplier>) request.getAttribute("suppliers");
    List<Product> products = (List<Product>) request.getAttribute("products");
    List<Warehouse> warehouses = (List<Warehouse>) request.getAttribute("warehouses");
    String paramStatus = (String) request.getAttribute("paramStatus");

    String message = request.getParameter("message");
    String errorParam = request.getParameter("error");
    String csrf = CsrfUtil.getOrGenerateToken(session);
    String cp = request.getContextPath();

    int totalOrders = orders != null ? orders.size() : 0;
    int pendingCount = 0;
    int approvedCount = 0;
    int receivedCount = 0;
    if (orders != null) {
        for (PurchaseOrder po : orders) {
            String st = po.getStatus();
            if ("DRAFT".equals(st) || "CREATED".equals(st) || "SUBMITTED".equals(st) || "PENDING_APPROVAL".equals(st)) {
                pendingCount++;
            } else if ("APPROVED".equals(st) || "ORDERED".equals(st) || "PARTIALLY_RECEIVED".equals(st)) {
                approvedCount++;
            } else if ("RECEIVED".equals(st)) {
                receivedCount++;
            }
        }
    }
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Purchase Orders | Innovora WMS</title>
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
                <span>Purchase Orders</span>
            </div>

            <div class="page-header">
                <div class="page-title-group">
                    <h1>Purchase Orders</h1>
                    <p>
                        <%= canManageOrders
                            ? "Create draft orders, submit for approval, track supplier fulfillment, and receive goods."
                            : "Read-only enterprise oversight of procurement orders and approval status." %>
                    </p>
                </div>
                <div class="page-actions">
                    <% if (canManageOrders) { %>
                    <button type="button" class="btn btn-primary" onclick="openModal('createOrderModal')">
                        New Purchase Order
                    </button>
                    <% } %>
                </div>
            </div>

            <% if (errorParam != null && !errorParam.isEmpty()) { %>
                <div class="alert-toast error"><span><%= HtmlUtil.escape(errorParam) %></span></div>
            <% } %>
            <% if (message != null && !message.isEmpty()) { %>
                <div class="alert-toast success"><span><%= HtmlUtil.escape(message) %></span></div>
            <% } %>

            <!-- Summary KPIs -->
            <div class="stats-grid-4">
                <div class="stat-card">
                    <div class="stat-top"><span class="stat-label">Visible Orders</span></div>
                    <div class="stat-value"><%= totalOrders %></div>
                    <div class="stat-footer">In authorized scope</div>
                </div>
                <div class="stat-card">
                    <div class="stat-top"><span class="stat-label">Draft &amp; Pending Approval</span></div>
                    <div class="stat-value"><%= pendingCount %></div>
                    <div class="stat-footer">Awaiting submission or review</div>
                </div>
                <div class="stat-card">
                    <div class="stat-top"><span class="stat-label">Approved / Open</span></div>
                    <div class="stat-value"><%= approvedCount %></div>
                    <div class="stat-footer">Awaiting full receipt</div>
                </div>
                <div class="stat-card">
                    <div class="stat-top"><span class="stat-label">Completed (Received)</span></div>
                    <div class="stat-value"><%= receivedCount %></div>
                    <div class="stat-footer">Fully received into inventory</div>
                </div>
            </div>

            <!-- Filter Bar -->
            <form method="get" action="<%= cp %>/orders" class="filter-bar">
                <div class="filter-field">
                    <label>Lifecycle Status</label>
                    <select name="status" class="form-control">
                        <option value="ALL" <%= (paramStatus == null || "ALL".equals(paramStatus)) ? "selected" : "" %>>All Statuses</option>
                        <option value="PENDING" <%= "PENDING".equals(paramStatus) ? "selected" : "" %>>All Pending / Open</option>
                        <option value="DRAFT" <%= "DRAFT".equals(paramStatus) ? "selected" : "" %>>Draft</option>
                        <option value="PENDING_APPROVAL" <%= "PENDING_APPROVAL".equals(paramStatus) ? "selected" : "" %>>Pending Approval</option>
                        <option value="APPROVED" <%= "APPROVED".equals(paramStatus) ? "selected" : "" %>>Approved</option>
                        <option value="PARTIALLY_RECEIVED" <%= "PARTIALLY_RECEIVED".equals(paramStatus) ? "selected" : "" %>>Partially Received</option>
                        <option value="RECEIVED" <%= "RECEIVED".equals(paramStatus) ? "selected" : "" %>>Completed / Received</option>
                        <option value="REJECTED" <%= "REJECTED".equals(paramStatus) ? "selected" : "" %>>Rejected</option>
                        <option value="CANCELLED" <%= "CANCELLED".equals(paramStatus) ? "selected" : "" %>>Cancelled</option>
                    </select>
                </div>
                <div class="filter-field">
                    <label>Quick Search</label>
                    <input type="search" id="poSearchInput" class="form-control" placeholder="Search PO #, supplier, product..." oninput="filterPoTable()" />
                </div>
                <div style="display:flex;gap:8px;">
                    <button type="submit" class="btn btn-secondary">Apply Filter</button>
                    <a href="<%= cp %>/orders" class="btn btn-secondary">Reset</a>
                </div>
            </form>

            <!-- Purchase Orders Table -->
            <div class="data-card">
                <div class="card-header-bar">
                    <div class="card-header-title">Purchase Order Ledger</div>
                    <span class="badge badge-info"><%= totalOrders %> Orders</span>
                </div>
                <div class="table-responsive">
                    <table class="invora-table" id="poTable">
                        <thead>
                            <tr>
                                <th>PO Number</th>
                                <th>Supplier</th>
                                <th>Warehouse</th>
                                <th>Ordered Product(s)</th>
                                <th>Qty (Rec / Ord)</th>
                                <th>Expected Date</th>
                                <th>Requested By</th>
                                <th>Status</th>
                                <th>Actions</th>
                            </tr>
                        </thead>
                        <tbody>
                            <% if (orders != null && !orders.isEmpty()) { %>
                                <% for (PurchaseOrder po : orders) {
                                    String st = po.getStatus() != null ? po.getStatus() : "";
                                    String badgeClass = "badge-neutral";
                                    if ("APPROVED".equals(st) || "ORDERED".equals(st)) badgeClass = "badge-info";
                                    else if ("RECEIVED".equals(st)) badgeClass = "badge-success";
                                    else if ("PARTIALLY_RECEIVED".equals(st) || "SUBMITTED".equals(st) || "PENDING_APPROVAL".equals(st)) badgeClass = "badge-warning";
                                    else if ("REJECTED".equals(st) || "CANCELLED".equals(st)) badgeClass = "badge-danger";

                                    PurchaseOrderItem firstItem = (po.getItems() != null && !po.getItems().isEmpty()) ? po.getItems().get(0) : null;
                                    boolean isCreator = currentUser != null && currentUser.getUserId() == po.getCreatedBy();
                                    boolean canApprove = canManageOrders && !isCreator
                                            && ("DRAFT".equals(st) || "CREATED".equals(st) || "SUBMITTED".equals(st) || "PENDING_APPROVAL".equals(st));
                                %>
                                <tr>
                                    <td style="font-weight:700;color:var(--text-primary);"><%= HtmlUtil.escape(po.getPoNumber()) %></td>
                                    <td><%= HtmlUtil.escape(po.getSupplierName() != null ? po.getSupplierName() : ("Supplier #" + po.getSupplierId())) %></td>
                                    <td><%= HtmlUtil.escape(po.getWarehouseName() != null ? po.getWarehouseName() : ("Warehouse #" + po.getWarehouseId())) %></td>
                                    <td>
                                        <% if (firstItem != null) { %>
                                            <%= HtmlUtil.escape(firstItem.getProductName() != null ? firstItem.getProductName() : ("Product #" + firstItem.getProductId())) %>
                                            <% if (firstItem.getSku() != null) { %>
                                                <span style="color:var(--text-muted);font-size:11px;">(<%= HtmlUtil.escape(firstItem.getSku()) %>)</span>
                                            <% } %>
                                        <% } else { %>
                                            -
                                        <% } %>
                                    </td>
                                    <td style="font-weight:600;"><%= po.getTotalReceivedQuantity() %> / <%= po.getTotalQuantity() %></td>
                                    <td><%= po.getExpectedDate() != null ? po.getExpectedDate().toString() : "-" %></td>
                                    <td><%= HtmlUtil.escape(po.getCreatorName() != null ? po.getCreatorName() : ("User #" + po.getCreatedBy())) %></td>
                                    <td><span class="badge <%= badgeClass %>"><%= HtmlUtil.escape(st.replace("_", " ")) %></span></td>
                                    <td>
                                        <% if (!canManageOrders) { %>
                                            <span style="color:var(--text-muted);font-size:12px;">Read-only</span>
                                        <% } else { %>
                                            <div style="display:flex;flex-wrap:wrap;gap:6px;">
                                                <% if (("DRAFT".equals(st) || "CREATED".equals(st)) && firstItem != null) { %>
                                                    <button type="button" class="btn btn-secondary btn-sm"
                                                            onclick="openEditPoModal(<%= po.getPurchaseOrderId() %>, <%= po.getSupplierId() %>, <%= firstItem.getProductId() %>, <%= firstItem.getQuantity() %>, <%= firstItem.getUnitPrice() != null ? firstItem.getUnitPrice() : 0 %>, '<%= po.getExpectedDate() != null ? po.getExpectedDate().toString() : "" %>', '<%= HtmlUtil.escapeJs(po.getNotes()) %>')">
                                                        Edit
                                                    </button>
                                                    <form method="post" action="<%= cp %>/orders" style="margin:0;">
                                                        <input type="hidden" name="csrfToken" value="<%= csrf %>" />
                                                        <input type="hidden" name="action" value="submitOrder" />
                                                        <input type="hidden" name="purchaseOrderId" value="<%= po.getPurchaseOrderId() %>" />
                                                        <button type="submit" class="btn btn-primary btn-sm">Submit</button>
                                                    </form>
                                                <% } %>

                                                <% if (canApprove) { %>
                                                    <form method="post" action="<%= cp %>/orders" style="margin:0;">
                                                        <input type="hidden" name="csrfToken" value="<%= csrf %>" />
                                                        <input type="hidden" name="action" value="approveOrder" />
                                                        <input type="hidden" name="purchaseOrderId" value="<%= po.getPurchaseOrderId() %>" />
                                                        <button type="submit" class="btn btn-primary btn-sm">Approve</button>
                                                    </form>
                                                    <button type="button" class="btn btn-secondary btn-sm"
                                                            onclick="openRejectPoModal(<%= po.getPurchaseOrderId() %>)">
                                                        Reject
                                                    </button>
                                                <% } else if (("SUBMITTED".equals(st) || "PENDING_APPROVAL".equals(st)) && isCreator) { %>
                                                    <span class="badge badge-neutral" title="Segregation of duties: another manager must approve">Awaiting Peer Approval</span>
                                                <% } %>

                                                

                                                <% if ("DRAFT".equals(st) || "CREATED".equals(st) || "SUBMITTED".equals(st) || "PENDING_APPROVAL".equals(st) || "APPROVED".equals(st)) { %>
                                                    <form method="post" action="<%= cp %>/orders" style="margin:0;" onsubmit="return confirm('Cancel Purchase Order <%= HtmlUtil.escapeJs(po.getPoNumber()) %>?');">
                                                        <input type="hidden" name="csrfToken" value="<%= csrf %>" />
                                                        <input type="hidden" name="action" value="cancelOrder" />
                                                        <input type="hidden" name="purchaseOrderId" value="<%= po.getPurchaseOrderId() %>" />
                                                        <button type="submit" class="btn btn-danger btn-sm">Cancel</button>
                                                    </form>
                                                <% } %>
                                            </div>
                                        <% } %>
                                    </td>
                                </tr>
                                <% } %>
                            <% } else { %>
                                <tr>
                                    <td colspan="9" class="empty-state-box">No purchase orders match the selected criteria.</td>
                                </tr>
                            <% } %>
                        </tbody>
                    </table>
                </div>
            </div>

        </div>
    </main>
</div>

<% if (canManageOrders) { %>
<!-- Modal: Create Purchase Order -->
<div class="modal-backdrop" id="createOrderModal">
    <div class="modal-dialog">
        <div class="modal-header">
            <div class="modal-title">Create Purchase Order</div>
            <button type="button" class="modal-close-btn" onclick="closeModal('createOrderModal')">&times;</button>
        </div>
        <form method="post" action="<%= cp %>/orders">
            <input type="hidden" name="csrfToken" value="<%= csrf %>" />
            <input type="hidden" name="action" value="createOrder" />
            <div class="modal-body">
                <div class="form-group">
                    <label class="form-label">Supplier</label>
                    <select name="supplierId" class="form-control" required>
                        <option value="">Select Supplier...</option>
                        <% if (suppliers != null) { for (Supplier s : suppliers) { %>
                            <option value="<%= s.getSupplierId() %>"><%= HtmlUtil.escape(s.getSupplierName()) %></option>
                        <% } } %>
                    </select>
                </div>
                <div class="form-group">
                    <label class="form-label">Destination Warehouse</label>
                    <select name="warehouseId" class="form-control" required>
                        <% if (warehouses != null) {
                            for (Warehouse wh : warehouses) {
                                if (AccessControlUtil.canAccessWarehouse(currentUser, wh.getWarehouseId())) { %>
                                <option value="<%= wh.getWarehouseId() %>"><%= HtmlUtil.escape(wh.getWarehouseName()) %> (<%= HtmlUtil.escape(wh.getLocation()) %>)</option>
                        <% } } } %>
                    </select>
                </div>
                <div class="form-group">
                    <label class="form-label">Product</label>
                    <select name="productId" class="form-control" required>
                        <option value="">Select Product...</option>
                        <% if (products != null) { for (Product p : products) { if (p.isStatus()) { %>
                            <option value="<%= p.getProductId() %>"><%= HtmlUtil.escape(p.getProductName()) %> (<%= HtmlUtil.escape(p.getSku()) %>)</option>
                        <% } } } %>
                    </select>
                </div>
                <div style="display:grid;grid-template-columns:1fr 1fr;gap:12px;">
                    <div class="form-group">
                        <label class="form-label">Ordered Quantity</label>
                        <input type="number" name="quantity" class="form-control" min="1" required />
                    </div>
                    <div class="form-group">
                        <label class="form-label">Unit Price</label>
                        <input type="number" name="unitPrice" class="form-control" min="0" step="0.01" required />
                    </div>
                </div>
                <div class="form-group">
                    <label class="form-label">Expected Delivery Date</label>
                    <input type="date" name="expectedDate" class="form-control" />
                </div>
                <div class="form-group">
                    <label class="form-label">Notes</label>
                    <input type="text" name="notes" class="form-control" maxlength="255" placeholder="Optional procurement notes" />
                </div>
                <div class="form-group">
                    <label class="form-label">Initial Workflow State</label>
                    <select name="submitMode" class="form-control">
                        <option value="DRAFT">Save as Draft</option>
                        <option value="SUBMIT">Submit for Approval</option>
                    </select>
                </div>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn btn-secondary" onclick="closeModal('createOrderModal')">Cancel</button>
                <button type="submit" class="btn btn-primary">Save Purchase Order</button>
            </div>
        </form>
    </div>
</div>

<!-- Modal: Edit Draft PO -->
<div class="modal-backdrop" id="editPoModal">
    <div class="modal-dialog">
        <div class="modal-header">
            <div class="modal-title">Edit Draft Purchase Order</div>
            <button type="button" class="modal-close-btn" onclick="closeModal('editPoModal')">&times;</button>
        </div>
        <form method="post" action="<%= cp %>/orders">
            <input type="hidden" name="csrfToken" value="<%= csrf %>" />
            <input type="hidden" name="action" value="editOrder" />
            <input type="hidden" name="purchaseOrderId" id="editPoId" />
            <div class="modal-body">
                <div class="form-group">
                    <label class="form-label">Supplier</label>
                    <select name="supplierId" id="editPoSupplierId" class="form-control" required>
                        <% if (suppliers != null) { for (Supplier s : suppliers) { %>
                            <option value="<%= s.getSupplierId() %>"><%= HtmlUtil.escape(s.getSupplierName()) %></option>
                        <% } } %>
                    </select>
                </div>
                <div class="form-group">
                    <label class="form-label">Product</label>
                    <select name="productId" id="editPoProductId" class="form-control" required>
                        <% if (products != null) { for (Product p : products) { %>
                            <option value="<%= p.getProductId() %>"><%= HtmlUtil.escape(p.getProductName()) %> (<%= HtmlUtil.escape(p.getSku()) %>)</option>
                        <% } } %>
                    </select>
                </div>
                <div style="display:grid;grid-template-columns:1fr 1fr;gap:12px;">
                    <div class="form-group">
                        <label class="form-label">Ordered Quantity</label>
                        <input type="number" name="quantity" id="editPoQty" class="form-control" min="1" required />
                    </div>
                    <div class="form-group">
                        <label class="form-label">Unit Price</label>
                        <input type="number" name="unitPrice" id="editPoPrice" class="form-control" min="0" step="0.01" required />
                    </div>
                </div>
                <div class="form-group">
                    <label class="form-label">Expected Delivery Date</label>
                    <input type="date" name="expectedDate" id="editPoExpectedDate" class="form-control" />
                </div>
                <div class="form-group">
                    <label class="form-label">Notes</label>
                    <input type="text" name="notes" id="editPoNotes" class="form-control" maxlength="255" />
                </div>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn btn-secondary" onclick="closeModal('editPoModal')">Cancel</button>
                <button type="submit" class="btn btn-primary">Save Draft</button>
            </div>
        </form>
    </div>
</div>

<!-- Modal: Reject PO -->
<div class="modal-backdrop" id="rejectPoModal">
    <div class="modal-dialog">
        <div class="modal-header">
            <div class="modal-title">Reject Purchase Order</div>
            <button type="button" class="modal-close-btn" onclick="closeModal('rejectPoModal')">&times;</button>
        </div>
        <form method="post" action="<%= cp %>/orders">
            <input type="hidden" name="csrfToken" value="<%= csrf %>" />
            <input type="hidden" name="action" value="rejectOrder" />
            <input type="hidden" name="purchaseOrderId" id="rejectPoId" />
            <div class="modal-body">
                <div class="form-group">
                    <label class="form-label">Rejection Reason</label>
                    <input type="text" name="reason" class="form-control" required placeholder="State reason for rejecting this order" />
                </div>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn btn-secondary" onclick="closeModal('rejectPoModal')">Cancel</button>
                <button type="submit" class="btn btn-danger">Confirm Reject</button>
            </div>
        </form>
    </div>
</div>



<% } %>

<script>
    function filterPoTable() {
        const q = (document.getElementById('poSearchInput').value || '').toLowerCase().trim();
        document.querySelectorAll('#poTable tbody tr').forEach(function(row) {
            if (row.querySelector('td[colspan]')) return;
            row.style.display = row.textContent.toLowerCase().includes(q) ? '' : 'none';
        });
    }

    function openEditPoModal(poId, supplierId, productId, qty, price, expectedDate, notes) {
        document.getElementById('editPoId').value = poId;
        document.getElementById('editPoSupplierId').value = supplierId;
        document.getElementById('editPoProductId').value = productId;
        document.getElementById('editPoQty').value = qty;
        document.getElementById('editPoPrice').value = price;
        document.getElementById('editPoExpectedDate').value = expectedDate || '';
        document.getElementById('editPoNotes').value = notes || '';
        openModal('editPoModal');
    }

    function openRejectPoModal(poId) {
        document.getElementById('rejectPoId').value = poId;
        openModal('rejectPoModal');
    }

</script>

<%@ include file="/WEB-INF/views/layout/footer.jspf" %>



