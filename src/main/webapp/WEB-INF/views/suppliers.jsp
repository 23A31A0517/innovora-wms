<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List" %>
<%@ page import="java.util.Map" %>
<%@ page import="com.inventory.model.PurchaseOrder" %>
<%@ page import="com.inventory.model.Supplier" %>
<%@ page import="com.inventory.util.CsrfUtil" %>
<%@ page import="com.inventory.util.HtmlUtil" %>
<%
    request.setAttribute("activeNav", "suppliers");

    List<Supplier> suppliers = (List<Supplier>) request.getAttribute("suppliers");
    Supplier selectedSupplier = (Supplier) request.getAttribute("selectedSupplier");
    List<PurchaseOrder> supplierHistory = (List<PurchaseOrder>) request.getAttribute("supplierHistory");
    List<Map<String, Object>> suppliedProducts = (List<Map<String, Object>>) request.getAttribute("suppliedProducts");
    boolean canManageSuppliers = Boolean.TRUE.equals(request.getAttribute("canManageSuppliers"));

    String error = (String) request.getAttribute("error");
    String message = request.getParameter("message");
    String csrf = CsrfUtil.getOrGenerateToken(session);
    String cp = request.getContextPath();

    int supplierCount = suppliers != null ? suppliers.size() : 0;
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Suppliers | Innovora WMS</title>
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
                <span>Suppliers</span>
            </div>

            <div class="page-header">
                <div class="page-title-group">
                    <h1>Supplier Directory</h1>
                    <p>Review supplier profiles, supplied products, purchase history, and delivery reliability.</p>
                </div>
                <div class="page-actions">
                    <% if (canManageSuppliers) { %>
                    <button type="button" class="btn btn-primary" onclick="openModal('addSupplierModal')">
                        Add Supplier
                    </button>
                    <% } %>
                </div>
            </div>

            <% if (error != null && !error.isEmpty()) { %>
                <div class="alert-toast error"><span><%= HtmlUtil.escape(error) %></span></div>
            <% } %>
            <% if (message != null && !message.isEmpty()) { %>
                <div class="alert-toast success"><span><%= HtmlUtil.escape(message) %></span></div>
            <% } %>

            <!-- Supplier Profile Drawer / Card if Selected -->
            <% if (selectedSupplier != null) {
                int totalOrd = selectedSupplier.getTotalOrders();
                int compOrd = selectedSupplier.getCompletedOrders();
                int reliability = totalOrd > 0 ? Math.round((compOrd * 100.0f) / totalOrd) : 100;
            %>
            <div class="data-card">
                <div class="card-header-bar">
                    <div>
                        <div class="card-header-title">
                            <%= HtmlUtil.escape(selectedSupplier.getSupplierName()) %>
                            <span class="badge badge-neutral" style="margin-left:8px;"><%= HtmlUtil.escape(selectedSupplier.getSupplierCode()) %></span>
                        </div>
                        <div style="font-size:12px;color:var(--text-muted);margin-top:4px;">
                            Contact: <%= HtmlUtil.escape(selectedSupplier.getContactPerson() != null ? selectedSupplier.getContactPerson() : "-") %>
                            &bull; Email: <%= HtmlUtil.escape(selectedSupplier.getEmail() != null ? selectedSupplier.getEmail() : "-") %>
                            &bull; Phone: <%= HtmlUtil.escape(selectedSupplier.getPhone() != null ? selectedSupplier.getPhone() : "-") %>
                            &bull; Payment Terms: <%= HtmlUtil.escape(selectedSupplier.getPaymentTerms() != null ? selectedSupplier.getPaymentTerms() : "Standard") %>
                        </div>
                    </div>
                    <div style="display:flex;gap:8px;align-items:center;">
                        <span class="badge badge-success">Fulfillment Rate: <%= reliability %>% (<%= compOrd %>/<%= totalOrd %>)</span>
                        <% if (canManageSuppliers) { %>
                        <button type="button" class="btn btn-secondary btn-sm" onclick="openModal('reportIssueModal')">Report Issue</button>
                        <button type="button" class="btn btn-secondary btn-sm" onclick="openModal('changeRequestModal')">Request Master-Data Change</button>
                        <% } %>
                        <a href="<%= cp %>/suppliers" class="btn btn-secondary btn-sm">Close Profile</a>
                    </div>
                </div>

                <div class="workspace-grid-2" style="padding:20px;margin-bottom:0;">
                    <div>
                        <h4 style="font-size:13px;font-weight:700;margin-bottom:10px;color:var(--text-primary);">Supplied Products</h4>
                        <table class="invora-table">
                            <thead><tr><th>SKU</th><th>Product</th><th>Total Ordered</th><th>Last Unit Price</th></tr></thead>
                            <tbody>
                                <% if (suppliedProducts != null && !suppliedProducts.isEmpty()) { %>
                                    <% for (Map<String, Object> sp : suppliedProducts) { %>
                                    <tr>
                                        <td><%= HtmlUtil.escape(sp.get("sku")) %></td>
                                        <td style="font-weight:600;"><%= HtmlUtil.escape(sp.get("productName")) %></td>
                                        <td><%= sp.get("totalOrdered") %></td>
                                        <td><%= sp.get("lastPrice") != null ? sp.get("lastPrice") : "-" %></td>
                                    </tr>
                                    <% } %>
                                <% } else { %>
                                    <tr><td colspan="4" class="empty-state-box">No purchase order items linked to this supplier yet.</td></tr>
                                <% } %>
                            </tbody>
                        </table>
                    </div>

                    <div>
                        <h4 style="font-size:13px;font-weight:700;margin-bottom:10px;color:var(--text-primary);">Recent Purchase History</h4>
                        <table class="invora-table">
                            <thead><tr><th>PO #</th><th>Warehouse</th><th>Status</th><th>Created</th></tr></thead>
                            <tbody>
                                <% if (supplierHistory != null && !supplierHistory.isEmpty()) { %>
                                    <% for (PurchaseOrder po : supplierHistory) { %>
                                    <tr>
                                        <td style="font-weight:700;"><%= HtmlUtil.escape(po.getPoNumber()) %></td>
                                        <td><%= HtmlUtil.escape(po.getWarehouseName() != null ? po.getWarehouseName() : ("#" + po.getWarehouseId())) %></td>
                                        <td><span class="badge badge-info"><%= HtmlUtil.escape(po.getStatus()) %></span></td>
                                        <td><%= po.getCreatedAt() != null ? po.getCreatedAt().toLocalDate().toString() : "-" %></td>
                                    </tr>
                                    <% } %>
                                <% } else { %>
                                    <tr><td colspan="4" class="empty-state-box">No purchase orders recorded in your warehouse scope.</td></tr>
                                <% } %>
                            </tbody>
                        </table>
                    </div>
                </div>
            </div>
            <% } %>

            <!-- Search & Filter Bar -->
            <div class="filter-bar">
                <div class="filter-field" style="max-width:360px;">
                    <label>Search Directory</label>
                    <input type="search" id="supplierSearch" class="form-control" placeholder="Search supplier name, code, email, phone..." oninput="filterSuppliers()" />
                </div>
                <div style="font-size:12px;color:var(--text-muted);font-weight:600;" id="directoryCount">
                    Showing <%= supplierCount %> supplier(s)
                </div>
            </div>

            <!-- Supplier Table -->
            <div class="data-card">
                <div class="card-header-bar">
                    <div class="card-header-title">Registered Suppliers</div>
                    <span class="badge badge-info"><%= supplierCount %> Total</span>
                </div>
                <div class="table-responsive">
                    <table class="invora-table" id="supplierTable">
                        <thead>
                            <tr>
                                <th>Code</th>
                                <th>Supplier Name</th>
                                <th>Contact</th>
                                <th>Email</th>
                                <th>Phone</th>
                                <th>Address</th>
                                <th>PO Reliability</th>
                                <th>Profile</th>
                            </tr>
                        </thead>
                        <tbody>
                            <% if (suppliers != null && !suppliers.isEmpty()) { %>
                                <% for (Supplier s : suppliers) {
                                    int tot = s.getTotalOrders();
                                    int cmp = s.getCompletedOrders();
                                    String relText = tot > 0 ? (cmp + "/" + tot + " received") : "No orders";
                                %>
                                <tr>
                                    <td style="font-weight:700;color:var(--text-primary);"><%= HtmlUtil.escape(s.getSupplierCode()) %></td>
                                    <td style="font-weight:700;"><%= HtmlUtil.escape(s.getSupplierName()) %></td>
                                    <td><%= HtmlUtil.escape(s.getContactPerson() != null && !s.getContactPerson().isBlank() ? s.getContactPerson() : "-") %></td>
                                    <td><%= HtmlUtil.escape(s.getEmail() != null && !s.getEmail().isBlank() ? s.getEmail() : "-") %></td>
                                    <td><%= HtmlUtil.escape(s.getPhone() != null && !s.getPhone().isBlank() ? s.getPhone() : "-") %></td>
                                    <td style="max-width:220px;"><%= HtmlUtil.escape(s.getAddress() != null && !s.getAddress().isBlank() ? s.getAddress() : "-") %></td>
                                    <td><span class="badge badge-neutral"><%= HtmlUtil.escape(relText) %></span></td>
                                    <td>
                                        <a href="<%= cp %>/suppliers?supplierId=<%= s.getSupplierId() %>" class="btn btn-secondary btn-sm">View Profile</a>
                                    </td>
                                </tr>
                                <% } %>
                            <% } else { %>
                                <tr>
                                    <td colspan="8" class="empty-state-box">No suppliers registered yet.</td>
                                </tr>
                            <% } %>
                        </tbody>
                    </table>
                </div>
            </div>

        </div>
    </main>
</div>

<% if (canManageSuppliers) { %>
<!-- Modal: Add Supplier -->
<div class="modal-backdrop" id="addSupplierModal">
    <div class="modal-dialog">
        <div class="modal-header">
            <div class="modal-title">Register Supplier</div>
            <button type="button" class="modal-close-btn" onclick="closeModal('addSupplierModal')">&times;</button>
        </div>
        <form method="post" action="<%= cp %>/suppliers">
            <input type="hidden" name="csrfToken" value="<%= csrf %>" />
            <input type="hidden" name="action" value="addSupplier" />
            <div class="modal-body">
                <div style="display:grid;grid-template-columns:1fr 1fr;gap:12px;">
                    <div class="form-group">
                        <label class="form-label">Supplier Name</label>
                        <input type="text" name="supplierName" class="form-control" maxlength="150" required />
                    </div>
                    <div class="form-group">
                        <label class="form-label">Supplier Code (optional)</label>
                        <input type="text" name="supplierCode" class="form-control" maxlength="40" placeholder="Auto-generated if blank" />
                    </div>
                </div>
                <div style="display:grid;grid-template-columns:1fr 1fr;gap:12px;">
                    <div class="form-group">
                        <label class="form-label">Contact Person</label>
                        <input type="text" name="contactPerson" class="form-control" maxlength="100" />
                    </div>
                    <div class="form-group">
                        <label class="form-label">Payment Terms</label>
                        <input type="text" name="paymentTerms" class="form-control" maxlength="100" placeholder="e.g. Net 30" />
                    </div>
                </div>
                <div style="display:grid;grid-template-columns:1fr 1fr;gap:12px;">
                    <div class="form-group">
                        <label class="form-label">Email</label>
                        <input type="email" name="email" class="form-control" maxlength="150" />
                    </div>
                    <div class="form-group">
                        <label class="form-label">Phone</label>
                        <input type="tel" name="phone" class="form-control" maxlength="20" />
                    </div>
                </div>
                <div class="form-group">
                    <label class="form-label">Address</label>
                    <textarea name="address" class="form-control" maxlength="255" rows="2"></textarea>
                </div>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn btn-secondary" onclick="closeModal('addSupplierModal')">Cancel</button>
                <button type="submit" class="btn btn-primary">Save Supplier</button>
            </div>
        </form>
    </div>
</div>

<% if (selectedSupplier != null) { %>
<!-- Modal: Report Supplier Performance Issue -->
<div class="modal-backdrop" id="reportIssueModal">
    <div class="modal-dialog">
        <div class="modal-header">
            <div class="modal-title">Report Supplier Performance Issue</div>
            <button type="button" class="modal-close-btn" onclick="closeModal('reportIssueModal')">&times;</button>
        </div>
        <form method="post" action="<%= cp %>/suppliers">
            <input type="hidden" name="csrfToken" value="<%= csrf %>" />
            <input type="hidden" name="action" value="reportIssue" />
            <input type="hidden" name="supplierId" value="<%= selectedSupplier.getSupplierId() %>" />
            <div class="modal-body">
                <div class="form-group">
                    <label class="form-label">Issue Summary</label>
                    <textarea name="issueSummary" class="form-control" rows="3" required placeholder="Describe late delivery, damaged packaging, or quality discrepancy..."></textarea>
                </div>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn btn-secondary" onclick="closeModal('reportIssueModal')">Cancel</button>
                <button type="submit" class="btn btn-primary">Submit Issue Report</button>
            </div>
        </form>
    </div>
</div>

<!-- Modal: Request Master Data Change -->
<div class="modal-backdrop" id="changeRequestModal">
    <div class="modal-dialog">
        <div class="modal-header">
            <div class="modal-title">Request Master-Data Change</div>
            <button type="button" class="modal-close-btn" onclick="closeModal('changeRequestModal')">&times;</button>
        </div>
        <form method="post" action="<%= cp %>/suppliers">
            <input type="hidden" name="csrfToken" value="<%= csrf %>" />
            <input type="hidden" name="action" value="requestMasterChange" />
            <input type="hidden" name="supplierId" value="<%= selectedSupplier.getSupplierId() %>" />
            <div class="modal-body">
                <div class="form-group">
                    <label class="form-label">Requested Changes (Payment Terms / Banking / Legal Name)</label>
                    <textarea name="changeDetails" class="form-control" rows="3" required placeholder="Specify the sensitive supplier fields requiring Administrator approval..."></textarea>
                </div>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn btn-secondary" onclick="closeModal('changeRequestModal')">Cancel</button>
                <button type="submit" class="btn btn-primary">Send Change Request</button>
            </div>
        </form>
    </div>
</div>
<% } } %>

<script>
    function filterSuppliers() {
        const q = (document.getElementById('supplierSearch').value || '').toLowerCase().trim();
        let count = 0;
        document.querySelectorAll('#supplierTable tbody tr').forEach(function(row) {
            if (row.querySelector('td[colspan]')) return;
            const match = row.textContent.toLowerCase().includes(q);
            row.style.display = match ? '' : 'none';
            if (match) count++;
        });
        document.getElementById('directoryCount').textContent = 'Showing ' + count + ' supplier(s)';
    }
</script>

<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
