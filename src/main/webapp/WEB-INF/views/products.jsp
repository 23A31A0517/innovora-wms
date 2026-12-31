
<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List" %>
<%@ page import="com.inventory.model.Product" %>
<%@ page import="com.inventory.model.User" %>
<%@ page import="com.inventory.util.CsrfUtil" %>

<%!
    private String h(Object value) {
        if (value == null) return "";

        String input = String.valueOf(value);
        StringBuilder output = new StringBuilder();

        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);

            switch (c) {
                case '&': output.append("&amp;"); break;
                case '<': output.append("&lt;"); break;
                case '>': output.append("&gt;"); break;
                case '"': output.append("&quot;"); break;
                case '\'': output.append("&#39;"); break;
                default: output.append(c);
            }
        }

        return output.toString();
    }
%>

<%
    request.setAttribute("activeNav", "products");

    List<Product> products = (List<Product>) request.getAttribute("products");
    User user = (session != null)
            ? (User) session.getAttribute("loggedInUser") : null;

    String role = (user != null) ? user.getRole() : "";
    boolean canManage = "ADMIN".equals(role)
            || "WAREHOUSE_MANAGER".equals(role);

    String error = (String) request.getAttribute("error");
    String message = request.getParameter("message");
    String searchKeyword = (String) request.getAttribute("searchKeyword");

    String csrf = CsrfUtil.getOrGenerateToken(session);
    String cp = request.getContextPath();

    int productCount = products != null ? products.size() : 0;
%>

<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Product Catalogue | Invora</title>
    <link rel="stylesheet" href="<%= h(cp) %>/css/style.css">

    <style>
        .product-toolbar {
            display: flex;
            align-items: center;
            justify-content: space-between;
            flex-wrap: wrap;
            gap: 14px;
            padding: 16px 20px;
            border-bottom: 1px solid var(--border-color, #e5e7eb);
        }

        .product-search {
            display: flex;
            align-items: center;
            gap: 8px;
            flex: 1;
            max-width: 520px;
        }

        .product-search .form-control {
            min-width: 0;
        }

        .product-search-actions {
            display: flex;
            gap: 8px;
        }

        .product-table-wrap {
            overflow-x: auto;
        }

        .product-table-wrap table {
            min-width: 850px;
        }

        .product-actions {
            display: flex;
            align-items: center;
            gap: 6px;
            flex-wrap: wrap;
        }

        .product-modal-form .form-control {
            width: 100%;
        }

        .product-help {
            display: block;
            margin-top: 5px;
            color: var(--text-muted);
            font-size: 12px;
        }

        .product-empty {
            text-align: center;
            padding: 42px 20px !important;
            color: var(--text-muted);
        }

        .product-empty strong {
            display: block;
            margin-bottom: 6px;
            color: var(--text-primary);
        }

        @media (max-width: 640px) {
            .product-search {
                max-width: none;
                width: 100%;
            }

            .product-toolbar {
                align-items: stretch;
            }
        }
    </style>
</head>

<body>

<div class="app-shell">
    <%@ include file="/WEB-INF/views/layout/sidebar.jspf" %>

    <main class="main-content">
        <%@ include file="/WEB-INF/views/layout/header.jspf" %>

        <div class="content-container">

            <div class="page-header">
                <div class="page-title-group">
                    <h1>Product Catalogue</h1>
                    <p>
                        Manage product definitions, SKUs, pricing,
                        and minimum stock replenishment levels.
                    </p>
                </div>

                <% if (canManage) { %>
                    <div class="page-actions">
                        <button type="button"
                                class="btn btn-primary"
                                onclick="openModal('addProductModal')">
                            <span aria-hidden="true">＋</span>
                            Add New Product
                        </button>
                    </div>
                <% } %>
            </div>

            <% if (error != null && !error.trim().isEmpty()) { %>
                <div class="alert-toast error" role="alert">
                    <span><%= h(error) %></span>
                </div>
            <% } %>

            <% if (message != null && !message.trim().isEmpty()) { %>
                <div class="alert-toast success" role="status">
                    <span><%= h(message) %></span>
                </div>
            <% } %>

            <div class="data-card">

                <div class="product-toolbar">
                    <div class="card-header-title">
                        Product Register
                        <span class="badge badge-info">
                            <%= productCount %> Listed
                        </span>
                    </div>

                    <form class="product-search"
                          method="get"
                          action="<%= h(cp) %>/products">

                        <input type="hidden" name="action" value="search">

                        <input type="search"
                               name="keyword"
                               class="form-control"
                               placeholder="Search SKU, product name or category..."
                               value="<%= h(searchKeyword) %>"
                               maxlength="150"
                               aria-label="Search products">

                        <div class="product-search-actions">
                            <button type="submit" class="btn btn-primary">
                                Search
                            </button>

                            <% if (searchKeyword != null
                                    && !searchKeyword.trim().isEmpty()) { %>
                                <a href="<%= h(cp) %>/products"
                                   class="btn btn-secondary">
                                    Clear
                                </a>
                            <% } %>
                        </div>
                    </form>
                </div>

                <div class="product-table-wrap table-responsive">
                    <table class="invora-table">
                        <thead>
                            <tr>
                                <th>ID</th>
                                <th>SKU</th>
                                <th>Product Name</th>
                                <th>Category</th>
                                <th>Unit Price</th>
                                <th>Minimum Stock</th>
                                <th>Status</th>
                                <% if (canManage) { %>
                                    <th>Actions</th>
                                <% } %>
                            </tr>
                        </thead>

                        <tbody>
                            <% if (products != null && !products.isEmpty()) { %>

                                <% for (Product p : products) { %>
                                    <tr>
                                        <td>#<%= p.getProductId() %></td>

                                        <td style="font-weight:700;font-family:monospace;color:var(--invora-blue);">
                                            <%= h(p.getSku()) %>
                                        </td>

                                        <td style="font-weight:700;color:var(--text-primary);">
                                            <%= h(p.getProductName()) %>
                                        </td>

                                        <td>
                                            <%= p.getCategory() == null
                                                    || p.getCategory().trim().isEmpty()
                                                    ? "—" : h(p.getCategory()) %>
                                        </td>

                                        <td style="font-weight:600;">
                                            ₹<%= h(p.getPrice()) %>
                                        </td>

                                        <td>
                                            <%= p.getMinimumStock() %> units
                                        </td>

                                        <td>
                                            <% if (p.isStatus()) { %>
                                                <span class="badge badge-success">ACTIVE</span>
                                            <% } else { %>
                                                <span class="badge badge-danger">INACTIVE</span>
                                            <% } %>
                                        </td>

                                        <% if (canManage) { %>
                                            <td>
                                                <div class="product-actions">

                                                    <button type="button"
                                                            class="btn btn-secondary btn-sm"
                                                            data-id="<%= p.getProductId() %>"
                                                            data-sku="<%= h(p.getSku()) %>"
                                                            data-name="<%= h(p.getProductName()) %>"
                                                            data-category="<%= h(p.getCategory()) %>"
                                                            data-price="<%= h(p.getPrice()) %>"
                                                            data-minimum-stock="<%= p.getMinimumStock() %>"
                                                            onclick="editProductFromButton(this)">
                                                        Edit
                                                    </button>

                                                    <form method="post"
                                                          action="<%= h(cp) %>/products">

                                                        <input type="hidden"
                                                               name="csrfToken"
                                                               value="<%= h(csrf) %>">

                                                        <input type="hidden"
                                                               name="action"
                                                               value="toggleStatus">

                                                        <input type="hidden"
                                                               name="productId"
                                                               value="<%= p.getProductId() %>">

                                                        <input type="hidden"
                                                               name="status"
                                                               value="<%= !p.isStatus() %>">

                                                        <button type="submit"
                                                                class="btn btn-secondary btn-sm">
                                                            <%= p.isStatus()
                                                                    ? "Deactivate" : "Activate" %>
                                                        </button>
                                                    </form>

                                                </div>
                                            </td>
                                        <% } %>
                                    </tr>
                                <% } %>

                            <% } else { %>
                                <tr>
                                    <td colspan="<%= canManage ? 8 : 7 %>"
                                        class="product-empty">

                                        <strong>
                                            <%= searchKeyword != null
                                                    && !searchKeyword.trim().isEmpty()
                                                    ? "No matching products found"
                                                    : "No products in catalogue yet" %>
                                        </strong>

                                        <span>
                                            <%= searchKeyword != null
                                                    && !searchKeyword.trim().isEmpty()
                                                    ? "Try a different SKU, product name or category."
                                                    : "Products will appear here when they are added." %>
                                        </span>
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

<% if (canManage) { %>

    <!-- Add Product Modal -->
    <div class="modal-backdrop" id="addProductModal">
        <div class="modal-dialog">

            <div class="modal-header">
                <div class="modal-title">Add New Product</div>

                <button type="button"
                        class="modal-close-btn"
                        onclick="closeModal('addProductModal')">
                    &times;
                </button>
            </div>

            <form method="post"
                  action="<%= h(cp) %>/products"
                  class="product-modal-form">

                <input type="hidden" name="csrfToken" value="<%= h(csrf) %>">
                <input type="hidden" name="action" value="addProduct">

                <div class="modal-body">

                    <div class="form-group">
                        <label class="form-label">SKU</label>
                        <input type="text"
                               name="sku"
                               class="form-control"
                               placeholder="e.g. DELL-LAT-5420"
                               maxlength="50"
                               pattern="[A-Za-z0-9][A-Za-z0-9._/-]{0,49}"
                               title="Use letters, numbers, dots, underscores, hyphens or slashes."
                               required>
                        <small class="product-help">Unique product code, maximum 50 characters.</small>
                    </div>

                    <div class="form-group">
                        <label class="form-label">Product Name</label>
                        <input type="text"
                               name="productName"
                               class="form-control"
                               placeholder="e.g. Dell Latitude 5420 Laptop"
                               maxlength="150"
                               required>
                    </div>

                    <div class="form-group">
                        <label class="form-label">Category (Optional)</label>
                        <input type="text"
                               name="category"
                               class="form-control"
                               placeholder="e.g. Laptops, Accessories"
                               maxlength="100">
                    </div>

                    <div class="form-group">
                        <label class="form-label">Unit Price (INR)</label>
                        <input type="number"
                               step="0.01"
                               name="price"
                               class="form-control"
                               placeholder="e.g. 55000.00"
                               min="0"
                               max="9999999999.99"
                               required>
                    </div>

                    <div class="form-group">
                        <label class="form-label">Minimum Stock Threshold</label>
                        <input type="number"
                               name="minimumStock"
                               class="form-control"
                               placeholder="e.g. 10"
                               min="0"
                               max="2147483647"
                               required>
                    </div>

                </div>

                <div class="modal-footer">
                    <button type="button"
                            class="btn btn-secondary"
                            onclick="closeModal('addProductModal')">
                        Cancel
                    </button>

                    <button type="submit" class="btn btn-primary">
                        Add Product
                    </button>
                </div>
            </form>
        </div>
    </div>

    <!-- Edit Product Modal -->
    <div class="modal-backdrop" id="editProductModal">
        <div class="modal-dialog">

            <div class="modal-header">
                <div class="modal-title">Edit Product Details</div>

                <button type="button"
                        class="modal-close-btn"
                        onclick="closeModal('editProductModal')">
                    &times;
                </button>
            </div>

            <form method="post"
                  action="<%= h(cp) %>/products"
                  class="product-modal-form">

                <input type="hidden" name="csrfToken" value="<%= h(csrf) %>">
                <input type="hidden" name="action" value="updateProduct">
                <input type="hidden" name="productId" id="editProdId">

                <div class="modal-body">

                    <div class="form-group">
                        <label class="form-label">SKU</label>
                        <input type="text"
                               name="sku"
                               id="editProdSku"
                               class="form-control"
                               maxlength="50"
                               pattern="[A-Za-z0-9][A-Za-z0-9._/-]{0,49}"
                               required>
                    </div>

                    <div class="form-group">
                        <label class="form-label">Product Name</label>
                        <input type="text"
                               name="productName"
                               id="editProdName"
                               class="form-control"
                               maxlength="150"
                               required>
                    </div>

                    <div class="form-group">
                        <label class="form-label">Category (Optional)</label>
                        <input type="text"
                               name="category"
                               id="editProdCategory"
                               class="form-control"
                               maxlength="100">
                    </div>

                    <div class="form-group">
                        <label class="form-label">Unit Price (INR)</label>
                        <input type="number"
                               step="0.01"
                               name="price"
                               id="editProdPrice"
                               class="form-control"
                               min="0"
                               max="9999999999.99"
                               required>
                    </div>

                    <div class="form-group">
                        <label class="form-label">Minimum Stock Threshold</label>
                        <input type="number"
                               name="minimumStock"
                               id="editProdMinStock"
                               class="form-control"
                               min="0"
                               max="2147483647"
                               required>
                    </div>

                </div>

                <div class="modal-footer">
                    <button type="button"
                            class="btn btn-secondary"
                            onclick="closeModal('editProductModal')">
                        Cancel
                    </button>

                    <button type="submit" class="btn btn-primary">
                        Save Changes
                    </button>
                </div>
            </form>
        </div>
    </div>

<% } %>

<script>
    function editProductFromButton(button) {
        document.getElementById('editProdId').value =
            button.dataset.id || '';

        document.getElementById('editProdSku').value =
            button.dataset.sku || '';

        document.getElementById('editProdName').value =
            button.dataset.name || '';

        document.getElementById('editProdCategory').value =
            button.dataset.category || '';

        document.getElementById('editProdPrice').value =
            button.dataset.price || '';

        document.getElementById('editProdMinStock').value =
            button.dataset.minimumStock || '0';

        openModal('editProductModal');
    }
</script>

<%@ include file="layout/footer.jspf" %>
