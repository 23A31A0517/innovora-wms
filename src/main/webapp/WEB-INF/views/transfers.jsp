<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List" %>
<%@ page import="com.inventory.model.Transfer" %>
<%@ page import="com.inventory.model.Product" %>
<%@ page import="com.inventory.model.Warehouse" %>
<%@ page import="com.inventory.model.User" %>
<%@ page import="com.inventory.util.CsrfUtil" %>
<%
    request.setAttribute("activeNav", "transfers");
    List<Transfer> transfers = (List<Transfer>) request.getAttribute("transfers");
    List<Product> products = (List<Product>) request.getAttribute("products");
    List<Warehouse> warehouses = (List<Warehouse>) request.getAttribute("warehouses");

    User user = (session != null) ? (User) session.getAttribute("loggedInUser") : null;
    String role = (user != null) ? user.getRole() : "";

    String error = (String) request.getAttribute("error");
    String message = request.getParameter("message");
    String csrf = CsrfUtil.getOrGenerateToken(session);
    String cp = request.getContextPath();

    int totalTransfers = transfers != null ? transfers.size() : 0;
    int pendingCount = 0;
    int inTransitCount = 0;
    int deliveredCount = 0;

    if (transfers != null) {
        for (Transfer t : transfers) {
            String s = t.getStatus();
            if ("CREATED".equals(s) || "APPROVED".equals(s)) pendingCount++;
            else if ("IN_TRANSIT".equals(s) || "DISPATCHED".equals(s)) inTransitCount++;
            else if ("DELIVERED".equals(s)) deliveredCount++;
        }
    }
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Warehouse Transfers | Invora</title>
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
                    <h1>Inter-Warehouse Transfers</h1>
                    <p>Track shipment lifecycles, in-transit units, approvals, and destination receipt.</p>
                </div>
                <div class="page-actions">
                    <% if (!"VIEWER".equals(role)) { %>
                    <button type="button" class="btn btn-primary" onclick="openModal('createTransferModal')">
                        <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2"><line x1="12" y1="5" x2="12" y2="19"></line><line x1="5" y1="12" x2="19" y2="12"></line></svg>
                        Initiate Stock Transfer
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

            <!-- Transfer Status KPIs -->
            <div class="stats-grid">
                <div class="stat-card">
                    <div class="stat-top">
                        <span class="stat-label">Total Transfers</span>
                        <div class="stat-icon blue">
                            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><rect x="1" y="3" width="15" height="13"></rect><polygon points="16 8 20 8 23 11 23 16 16 16 16 8"></polygon></svg>
                        </div>
                    </div>
                    <div class="stat-value"><%= totalTransfers %></div>
                    <div class="stat-footer">Recorded transfer requests</div>
                </div>

                <div class="stat-card">
                    <div class="stat-top">
                        <span class="stat-label">Pending Approval</span>
                        <div class="stat-icon amber">
                            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="10"></circle><polyline points="12 6 12 12 16 14"></polyline></svg>
                        </div>
                    </div>
                    <div class="stat-value"><%= pendingCount %></div>
                    <div class="stat-footer">Awaiting manager dispatch</div>
                </div>

                <div class="stat-card">
                    <div class="stat-top">
                        <span class="stat-label">In-Transit</span>
                        <div class="stat-icon orange">
                            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><polyline points="17 1 21 5 17 9"></polyline><path d="M3 11V9a4 4 0 0 1 4-4h14"></path></svg>
                        </div>
                    </div>
                    <div class="stat-value"><%= inTransitCount %></div>
                    <div class="stat-footer">Dispatched, not yet received</div>
                </div>

                <div class="stat-card">
                    <div class="stat-top">
                        <span class="stat-label">Delivered & Stocked</span>
                        <div class="stat-icon green">
                            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><polyline points="20 6 9 17 4 12"></polyline></svg>
                        </div>
                    </div>
                    <div class="stat-value"><%= deliveredCount %></div>
                    <div class="stat-footer">Completed transfer cycles</div>
                </div>
            </div>

            <!-- Transfers Table -->
            <div class="data-card">
                <div class="card-header-bar">
                    <div class="card-header-title">Transfer Lifecycle Register</div>
                    <span class="badge badge-info"><%= totalTransfers %> Transfers</span>
                </div>
                <div class="table-responsive">
                    <table class="invora-table">
                        <thead>
                            <tr>
                                <th>Tracking ID</th>
                                <th>Product</th>
                                <th>Source Facility</th>
                                <th>Destination</th>
                                <th>Quantity</th>
                                <th>Status</th>
                                <th>Requested</th>
                                <th>Dispatched</th>
                                <th>Received</th>
                                <% if (!"VIEWER".equals(role)) { %>
                                <th>Lifecycle Actions</th>
                                <% } %>
                            </tr>
                        </thead>
                        <tbody>
                            <% if (transfers != null && !transfers.isEmpty()) { %>
                                <% for (Transfer t : transfers) { %>
                                <tr>
                                    <td style="font-family: monospace; font-weight: 700; color: var(--invora-blue);">
                                        <%= t.getTrackingId() != null ? t.getTrackingId() : ("#TRF-" + t.getTransferId()) %>
                                    </td>
                                    <td style="font-weight: 700; color: var(--text-primary);"><%= t.getProductName() %></td>
                                    <td><%= t.getSourceWarehouseName() %></td>
                                    <td><%= t.getDestinationWarehouseName() %></td>
                                    <td style="font-weight: 700; font-size: 14px;"><%= t.getQuantity() %></td>
                                    <td>
                                        <%
                                            String st = t.getStatus();
                                            String badgeClass = "badge-neutral";
                                            if ("DELIVERED".equals(st)) badgeClass = "badge-success";
                                            else if ("IN_TRANSIT".equals(st) || "DISPATCHED".equals(st)) badgeClass = "badge-warning";
                                            else if ("APPROVED".equals(st)) badgeClass = "badge-info";
                                            else if ("CANCELLED".equals(st)) badgeClass = "badge-danger";
                                        %>
                                        <span class="badge <%= badgeClass %>"><%= st %></span>
                                    </td>
                                    <td><%= t.getCreatedAt() != null ? t.getCreatedAt().toString().replace("T", " ") : "-" %></td>
                                    <td><%= t.getDispatchedAt() != null ? t.getDispatchedAt().toString().replace("T", " ") : "-" %></td>
                                    <td><%= t.getDeliveredAt() != null ? t.getDeliveredAt().toString().replace("T", " ") : "-" %></td>
                                    <% if (!"VIEWER".equals(role)) { %>
                                    <td>
                                        <div style="display: flex; gap: 6px;">
                                            <% if ("CREATED".equals(st)) { %>
                                                <form method="post" action="<%= cp %>/transfers" style="display:inline;">
                                                    <input type="hidden" name="csrfToken" value="<%= csrf %>" />
                                                    <input type="hidden" name="action" value="approveTransfer" />
                                                    <input type="hidden" name="transferId" value="<%= t.getTransferId() %>" />
                                                    <button type="submit" class="btn btn-secondary btn-sm">Approve</button>
                                                </form>
                                                <form method="post" action="<%= cp %>/transfers" style="display:inline;">
                                                    <input type="hidden" name="csrfToken" value="<%= csrf %>" />
                                                    <input type="hidden" name="action" value="dispatchTransfer" />
                                                    <input type="hidden" name="transferId" value="<%= t.getTransferId() %>" />
                                                    <button type="submit" class="btn btn-primary btn-sm">Dispatch</button>
                                                </form>
                                            <% } else if ("APPROVED".equals(st)) { %>
                                                <form method="post" action="<%= cp %>/transfers" style="display:inline;">
                                                    <input type="hidden" name="csrfToken" value="<%= csrf %>" />
                                                    <input type="hidden" name="action" value="dispatchTransfer" />
                                                    <input type="hidden" name="transferId" value="<%= t.getTransferId() %>" />
                                                    <button type="submit" class="btn btn-primary btn-sm">Dispatch</button>
                                                </form>
                                            <% } else if ("IN_TRANSIT".equals(st) || "DISPATCHED".equals(st)) { %>
                                                <form method="post" action="<%= cp %>/transfers" style="display:inline;">
                                                    <input type="hidden" name="csrfToken" value="<%= csrf %>" />
                                                    <input type="hidden" name="action" value="receiveTransfer" />
                                                    <input type="hidden" name="transferId" value="<%= t.getTransferId() %>" />
                                                    <button type="submit" class="btn btn-primary btn-sm" style="background: #16a34a;">Receive & Stock</button>
                                                </form>
                                            <% } else { %>
                                                <span style="color: var(--text-muted); font-size: 12px;">Closed</span>
                                            <% } %>
                                        </div>
                                    </td>
                                    <% } %>
                                </tr>
                                <% } %>
                            <% } else { %>
                                <tr>
                                    <td colspan="10" style="text-align: center; color: var(--text-muted); padding: 36px;">
                                        No transfer shipments registered in this warehouse scope.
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

<!-- Modal: Create Transfer -->
<div class="modal-backdrop" id="createTransferModal">
    <div class="modal-dialog">
        <div class="modal-header">
            <div class="modal-title">Initiate Stock Transfer</div>
            <button type="button" class="modal-close-btn" onclick="closeModal('createTransferModal')">&times;</button>
        </div>
        <form method="post" action="<%= cp %>/transfers">
            <input type="hidden" name="csrfToken" value="<%= csrf %>" />
            <input type="hidden" name="action" value="createTransfer" />
            <div class="modal-body">
                <div class="form-group">
                    <label class="form-label">Product</label>
                    <select name="productId" class="form-control" required>
                        <% if (products != null) { for (Product p : products) { %>
                            <option value="<%= p.getProductId() %>"><%= p.getProductName() %> (<%= p.getSku() %>)</option>
                        <% } } %>
                    </select>
                </div>

                <div class="form-group">
                    <label class="form-label">Source Warehouse</label>
                    <select name="sourceWarehouseId" class="form-control" required>
                        <% if (warehouses != null) { for (Warehouse wh : warehouses) { %>
                            <option value="<%= wh.getWarehouseId() %>"><%= wh.getWarehouseName() %></option>
                        <% } } %>
                    </select>
                </div>

                <div class="form-group">
                    <label class="form-label">Destination Warehouse</label>
                    <select name="destinationWarehouseId" class="form-control" required>
                        <% if (warehouses != null) { for (Warehouse wh : warehouses) { %>
                            <option value="<%= wh.getWarehouseId() %>"><%= wh.getWarehouseName() %></option>
                        <% } } %>
                    </select>
                </div>

                <div class="form-group">
                    <label class="form-label">Transfer Quantity</label>
                    <input type="number" name="quantity" class="form-control" min="1" placeholder="e.g. 15" required />
                </div>

                <div class="form-group">
                    <label class="form-label">Tracking Identifier (Optional)</label>
                    <input type="text" name="trackingId" class="form-control" placeholder="e.g. TRF-BLR-HYD-04" />
                </div>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn btn-secondary" onclick="closeModal('createTransferModal')">Cancel</button>
                <button type="submit" class="btn btn-primary">Submit Transfer Request</button>
            </div>
        </form>
    </div>
</div>

<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
