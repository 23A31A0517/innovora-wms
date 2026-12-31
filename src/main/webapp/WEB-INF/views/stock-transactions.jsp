<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List" %>
<%@ page import="com.inventory.model.StockTransaction" %>
<%@ page import="com.inventory.model.Product" %>
<%@ page import="com.inventory.model.Warehouse" %>
<%@ page import="com.inventory.model.User" %>
<%@ page import="com.inventory.util.CsrfUtil" %>
<%
    request.setAttribute("activeNav", "stock-transactions");
    List<StockTransaction> transactions = (List<StockTransaction>) request.getAttribute("transactions");
    List<Product> products = (List<Product>) request.getAttribute("products");
    List<Warehouse> warehouses = (List<Warehouse>) request.getAttribute("warehouses");

    User user = (session != null) ? (User) session.getAttribute("loggedInUser") : null;
    String role = (user != null) ? user.getRole() : "";

    String error = (String) request.getAttribute("error");
    String message = request.getParameter("message");
    String csrf = CsrfUtil.getOrGenerateToken(session);
    String cp = request.getContextPath();

    int totalTx = transactions != null ? transactions.size() : 0;
    int inboundCount = 0;
    int outboundCount = 0;
    int adjustmentCount = 0;

    if (transactions != null) {
        for (StockTransaction st : transactions) {
            String type = st.getTransactionType();
            if (type.contains("IN")) inboundCount += st.getQuantity();
            else if (type.contains("OUT")) outboundCount += st.getQuantity();
            else if (type.contains("ADJUSTMENT")) adjustmentCount++;
        }
    }
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Stock Movements & Ledger | Invora</title>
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
                    <h1>Inventory Movement Ledger</h1>
                    <p>Auditable log of all stock receipts, issues, adjustments, and order dispatches.</p>
                </div>
                <div class="page-actions">
                    <% if (!"VIEWER".equals(role)) { %>
                    <button type="button" class="btn btn-secondary" onclick="openModal('stockOutModal')">
                        <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2"><line x1="5" y1="12" x2="19" y2="12"></line></svg>
                        Stock Issue (Out)
                    </button>
                    <button type="button" class="btn btn-primary" onclick="openModal('stockInModal')">
                        <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2"><line x1="12" y1="5" x2="12" y2="19"></line><line x1="5" y1="12" x2="19" y2="12"></line></svg>
                        Stock Receipt (In)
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

            <!-- KPI Stats -->
            <div class="stats-grid">
                <div class="stat-card">
                    <div class="stat-top">
                        <span class="stat-label">Total Transactions</span>
                        <div class="stat-icon blue">
                            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="10"></circle><polyline points="12 6 12 12 16 14"></polyline></svg>
                        </div>
                    </div>
                    <div class="stat-value"><%= totalTx %></div>
                    <div class="stat-footer">Ledger entries recorded</div>
                </div>

                <div class="stat-card">
                    <div class="stat-top">
                        <span class="stat-label">Inbound Volume</span>
                        <div class="stat-icon green">
                            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><polyline points="17 1 21 5 17 9"></polyline><path d="M3 11V9a4 4 0 0 1 4-4h14"></path></svg>
                        </div>
                    </div>
                    <div class="stat-value"><%= inboundCount %></div>
                    <div class="stat-footer">Units received into stock</div>
                </div>

                <div class="stat-card">
                    <div class="stat-top">
                        <span class="stat-label">Outbound Volume</span>
                        <div class="stat-icon orange">
                            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><polyline points="7 23 3 19 7 15"></polyline><path d="M21 13v2a4 4 0 0 1-4 4H3"></path></svg>
                        </div>
                    </div>
                    <div class="stat-value"><%= outboundCount %></div>
                    <div class="stat-footer">Units issued / dispatched</div>
                </div>

                <div class="stat-card">
                    <div class="stat-top">
                        <span class="stat-label">Audit Adjustments</span>
                        <div class="stat-icon amber">
                            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 20h9"></path><path d="M16.5 3.5a2.121 2.121 0 0 1 3 3L7 19l-4 1 1-4L16.5 3.5z"></path></svg>
                        </div>
                    </div>
                    <div class="stat-value"><%= adjustmentCount %></div>
                    <div class="stat-footer">Manual / count corrections</div>
                </div>
            </div>

            <!-- Ledger Table -->
            <div class="data-card">
                <div class="card-header-bar">
                    <div class="card-header-title">Historical Stock Movement Ledger</div>
                    <span class="badge badge-info"><%= totalTx %> Records</span>
                </div>
                <div class="table-responsive">
                    <table class="invora-table">
                        <thead>
                            <tr>
                                <th>Tx ID</th>
                                <th>Timestamp</th>
                                <th>Product</th>
                                <th>Warehouse</th>
                                <th>Movement Type</th>
                                <th>Quantity</th>
                                <th>Reference</th>
                                <th>Reason / Notes</th>
                                <th>Performed By</th>
                            </tr>
                        </thead>
                        <tbody>
                            <% if (transactions != null && !transactions.isEmpty()) { %>
                                <% for (StockTransaction tx : transactions) { %>
                                <tr>
                                    <td>#<%= tx.getTransactionId() %></td>
                                    <td><%= tx.getCreatedAt() != null ? tx.getCreatedAt().toString().replace("T", " ") : "-" %></td>
                                    <td style="font-weight: 700; color: var(--text-primary);"><%= tx.getProductName() %></td>
                                    <td><%= tx.getWarehouseName() %></td>
                                    <td>
                                        <%
                                            String type = tx.getTransactionType();
                                            String bClass = "badge-neutral";
                                            if (type.contains("IN")) bClass = "badge-success";
                                            else if (type.contains("OUT")) bClass = "badge-danger";
                                            else if (type.contains("ADJUSTMENT")) bClass = "badge-warning";
                                        %>
                                        <span class="badge <%= bClass %>"><%= type %></span>
                                    </td>
                                    <td style="font-weight: 700; font-size: 14px;"><%= tx.getQuantity() %></td>
                                    <td>
                                        <%= tx.getReferenceType() != null ? tx.getReferenceType() : "MANUAL" %>
                                        <%= tx.getReferenceId() != null ? (" #" + tx.getReferenceId()) : "" %>
                                    </td>
                                    <td style="max-width: 250px;"><%= tx.getReason() != null ? tx.getReason() : "-" %></td>
                                    <td style="font-weight: 600;"><%= tx.getUserName() != null ? tx.getUserName() : "System" %></td>
                                </tr>
                                <% } %>
                            <% } else { %>
                                <tr>
                                    <td colspan="9" style="text-align: center; color: var(--text-muted); padding: 36px;">
                                        No stock movements recorded in the system for this scope.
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

<!-- Modal: Stock In -->
<div class="modal-backdrop" id="stockInModal">
    <div class="modal-dialog">
        <div class="modal-header">
            <div class="modal-title">Record Stock Receipt (Stock In)</div>
            <button type="button" class="modal-close-btn" onclick="closeModal('stockInModal')">&times;</button>
        </div>
        <form method="post" action="<%= cp %>/stock-transactions">
            <input type="hidden" name="csrfToken" value="<%= csrf %>" />
            <input type="hidden" name="action" value="stockIn" />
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
                    <label class="form-label">Receiving Warehouse</label>
                    <select name="warehouseId" class="form-control" required>
                        <% if (warehouses != null) { for (Warehouse wh : warehouses) { %>
                            <option value="<%= wh.getWarehouseId() %>"><%= wh.getWarehouseName() %> (<%= wh.getLocation() %>)</option>
                        <% } } %>
                    </select>
                </div>
                <div class="form-group">
                    <label class="form-label">Quantity to Receive</label>
                    <input type="number" name="quantity" class="form-control" min="1" placeholder="e.g. 50" required />
                </div>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn btn-secondary" onclick="closeModal('stockInModal')">Cancel</button>
                <button type="submit" class="btn btn-primary">Confirm Stock In</button>
            </div>
        </form>
    </div>
</div>

<!-- Modal: Stock Out -->
<div class="modal-backdrop" id="stockOutModal">
    <div class="modal-dialog">
        <div class="modal-header">
            <div class="modal-title">Record Stock Issue (Stock Out)</div>
            <button type="button" class="modal-close-btn" onclick="closeModal('stockOutModal')">&times;</button>
        </div>
        <form method="post" action="<%= cp %>/stock-transactions">
            <input type="hidden" name="csrfToken" value="<%= csrf %>" />
            <input type="hidden" name="action" value="stockOut" />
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
                    <label class="form-label">Issuing Warehouse</label>
                    <select name="warehouseId" class="form-control" required>
                        <% if (warehouses != null) { for (Warehouse wh : warehouses) { %>
                            <option value="<%= wh.getWarehouseId() %>"><%= wh.getWarehouseName() %></option>
                        <% } } %>
                    </select>
                </div>
                <div class="form-group">
                    <label class="form-label">Quantity to Issue</label>
                    <input type="number" name="quantity" class="form-control" min="1" placeholder="e.g. 10" required />
                </div>
                <div class="form-group">
                    <label class="form-label">Reason / Reference</label>
                    <input type="text" name="reason" class="form-control" placeholder="e.g. Customer Dispatch, Internal Work Order" required />
                </div>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn btn-secondary" onclick="closeModal('stockOutModal')">Cancel</button>
                <button type="submit" class="btn btn-primary">Confirm Stock Issue</button>
            </div>
        </form>
    </div>
</div>

<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
