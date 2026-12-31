<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List" %>
<%@ page import="com.inventory.model.User" %>
<%@ page import="com.inventory.model.Warehouse" %>
<%@ page import="com.inventory.util.CsrfUtil" %>
<%@ page import="com.inventory.util.HtmlUtil" %>
<%
    request.setAttribute("activeNav", "admin");
    User currentUser = (session != null) ? (User) session.getAttribute("loggedInUser") : null;
    List<User> users = (List<User>) request.getAttribute("users");
    List<Warehouse> warehouses = (List<Warehouse>) request.getAttribute("warehouses");
    String error = (String) request.getAttribute("error");
    String message = request.getParameter("message");
    String csrf = CsrfUtil.getOrGenerateToken(session);
    String cp = request.getContextPath();
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>User Access | Innovora WMS</title>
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
                <span>User Access</span>
            </div>

            <div class="page-header">
                <div class="page-title-group">
                    <h1>User Access &amp; Facility Governance</h1>
                    <p>Manage user accounts, role permissions, warehouse scopes, and account status.</p>
                </div>
                <div class="page-actions">
                    <button type="button" class="btn btn-secondary" onclick="openModal('createWarehouseModal')">
                        Add Warehouse
                    </button>
                    <button type="button" class="btn btn-primary" onclick="openModal('createUserModal')">
                        Create User
                    </button>
                </div>
            </div>

            <% if (error != null && !error.isEmpty()) { %>
                <div class="alert-toast error"><span><%= HtmlUtil.escape(error) %></span></div>
            <% } %>
            <% if (message != null && !message.isEmpty()) { %>
                <div class="alert-toast success"><span><%= HtmlUtil.escape(message) %></span></div>
            <% } %>

            <!-- Filter Bar -->
            <div class="filter-bar">
                <div class="filter-field" style="max-width:300px;">
                    <label>Search Users</label>
                    <input type="search" id="userSearchInput" class="form-control" placeholder="Name, email, role..." oninput="filterUsers()" />
                </div>
                <div class="filter-field" style="max-width:220px;">
                    <label>Role</label>
                    <select id="userRoleFilter" class="form-control" onchange="filterUsers()">
                        <option value="">All Roles</option>
                        <option value="ADMIN">ADMIN</option>
                        <option value="WAREHOUSE_MANAGER">WAREHOUSE_MANAGER</option>
                        <option value="PURCHASE_MANAGER">PURCHASE_MANAGER</option>
                        <option value="INVENTORY_STAFF">INVENTORY_STAFF</option>
                        <option value="VIEWER">VIEWER</option>
                    </select>
                </div>
            </div>

            <!-- Users Table -->
            <div class="data-card">
                <div class="card-header-bar">
                    <div class="card-header-title">Registered Accounts</div>
                    <span class="badge badge-info"><%= users != null ? users.size() : 0 %> Total Users</span>
                </div>
                <div class="table-responsive">
                    <table class="invora-table" id="usersTable">
                        <thead>
                            <tr>
                                <th>User ID</th>
                                <th>Name</th>
                                <th>Email Address</th>
                                <th>Role</th>
                                <th>Assigned Warehouse</th>
                                <th>Status</th>
                                <th>Created</th>
                                <th>Actions</th>
                            </tr>
                        </thead>
                        <tbody>
                            <% if (users != null && !users.isEmpty()) { %>
                                <% for (User u : users) {
                                    String whName = "Global (All Warehouses)";
                                    if (u.getWarehouseId() != null && warehouses != null) {
                                        for (Warehouse wh : warehouses) {
                                            if (wh.getWarehouseId() == u.getWarehouseId()) {
                                                whName = wh.getWarehouseName() + " (" + wh.getLocation() + ")";
                                                break;
                                            }
                                        }
                                    }
                                    boolean isSelf = currentUser != null && currentUser.getUserId() == u.getUserId();
                                %>
                                <tr data-role="<%= HtmlUtil.escape(u.getRole()) %>">
                                    <td>#<%= u.getUserId() %></td>
                                    <td style="font-weight:700;color:var(--text-primary);"><%= HtmlUtil.escape(u.getName()) %></td>
                                    <td><%= HtmlUtil.escape(u.getEmail()) %></td>
                                    <td>
                                        <span class="user-role-pill <%= HtmlUtil.escape(u.getRole().toLowerCase()) %>">
                                            <%= HtmlUtil.escape(u.getRole()) %>
                                        </span>
                                    </td>
                                    <td><%= HtmlUtil.escape(whName) %></td>
                                    <td>
                                        <% if (u.isStatus()) { %>
                                            <span class="badge badge-success">ACTIVE</span>
                                        <% } else { %>
                                            <span class="badge badge-danger">DISABLED</span>
                                        <% } %>
                                    </td>
                                    <td><%= u.getCreatedAt() != null ? HtmlUtil.escape(u.getCreatedAt().toString().replace("T", " ")) : "-" %></td>
                                    <td>
                                        <div style="display:flex;gap:6px;flex-wrap:wrap;">
                                            <button type="button" class="btn btn-secondary btn-sm"
                                                    onclick="editUser(<%= u.getUserId() %>, '<%= HtmlUtil.escapeJs(u.getName()) %>', '<%= HtmlUtil.escapeJs(u.getEmail()) %>', '<%= HtmlUtil.escapeJs(u.getRole()) %>', '<%= u.getWarehouseId() != null ? u.getWarehouseId() : "" %>', <%= u.isStatus() %>)">
                                                Edit
                                            </button>
                                            <button type="button" class="btn btn-secondary btn-sm"
                                                    onclick="resetUserPassword(<%= u.getUserId() %>, '<%= HtmlUtil.escapeJs(u.getName()) %>')">
                                                Reset Password
                                            </button>
                                            <% if (!isSelf) { %>
                                            <form method="post" action="<%= cp %>/admin" style="margin:0;">
                                                <input type="hidden" name="csrfToken" value="<%= csrf %>" />
                                                <input type="hidden" name="action" value="toggleUserStatus" />
                                                <input type="hidden" name="userId" value="<%= u.getUserId() %>" />
                                                <input type="hidden" name="status" value="<%= u.isStatus() ? "0" : "1" %>" />
                                                <button type="submit" class="btn <%= u.isStatus() ? "btn-danger" : "btn-primary" %> btn-sm">
                                                    <%= u.isStatus() ? "Deactivate" : "Activate" %>
                                                </button>
                                            </form>
                                            <% } %>
                                        </div>
                                    </td>
                                </tr>
                                <% } %>
                            <% } %>
                        </tbody>
                    </table>
                </div>
            </div>

            <!-- Warehouses Table -->
            <div class="data-card">
                <div class="card-header-bar">
                    <div class="card-header-title">Warehouse Storage Facilities</div>
                    <span class="badge badge-info"><%= warehouses != null ? warehouses.size() : 0 %> Facilities</span>
                </div>
                <div class="table-responsive">
                    <table class="invora-table">
                        <thead>
                            <tr>
                                <th>Warehouse ID</th>
                                <th>Facility Name</th>
                                <th>Location</th>
                                <th>Status</th>
                                <th>Created</th>
                            </tr>
                        </thead>
                        <tbody>
                            <% if (warehouses != null && !warehouses.isEmpty()) { %>
                                <% for (Warehouse wh : warehouses) { %>
                                <tr>
                                    <td>#<%= wh.getWarehouseId() %></td>
                                    <td style="font-weight:700;color:var(--text-primary);"><%= HtmlUtil.escape(wh.getWarehouseName()) %></td>
                                    <td><%= HtmlUtil.escape(wh.getLocation()) %></td>
                                    <td>
                                        <% if (wh.isStatus()) { %>
                                            <span class="badge badge-success">OPERATIONAL</span>
                                        <% } else { %>
                                            <span class="badge badge-danger">INACTIVE</span>
                                        <% } %>
                                    </td>
                                    <td><%= wh.getCreatedAt() != null ? HtmlUtil.escape(wh.getCreatedAt().toString().replace("T", " ")) : "-" %></td>
                                </tr>
                                <% } %>
                            <% } %>
                        </tbody>
                    </table>
                </div>
            </div>

        </div>
    </main>
</div>

<!-- Modal: Create User -->
<div class="modal-backdrop" id="createUserModal">
    <div class="modal-dialog">
        <div class="modal-header">
            <div class="modal-title">Create User Account</div>
            <button type="button" class="modal-close-btn" onclick="closeModal('createUserModal')">&times;</button>
        </div>
        <form method="post" action="<%= cp %>/admin">
            <input type="hidden" name="csrfToken" value="<%= csrf %>" />
            <input type="hidden" name="action" value="createUser" />
            <div class="modal-body">
                <div class="form-group">
                    <label class="form-label">Full Name</label>
                    <input type="text" name="name" class="form-control" required />
                </div>
                <div class="form-group">
                    <label class="form-label">Email Address</label>
                    <input type="email" name="email" class="form-control" required />
                </div>
                <div class="form-group">
                    <label class="form-label">Initial Password (min 6 characters)</label>
                    <input type="password" name="password" class="form-control" minlength="6" required />
                </div>
                <div class="form-group">
                    <label class="form-label">Role</label>
                    <select name="role" class="form-control" required>
                        <option value="WAREHOUSE_MANAGER">WAREHOUSE_MANAGER</option>
                        <option value="INVENTORY_STAFF">INVENTORY_STAFF</option>
                        <option value="PURCHASE_MANAGER">PURCHASE_MANAGER</option>
                        <option value="VIEWER">VIEWER</option>
                        <option value="ADMIN">ADMIN</option>
                    </select>
                </div>
                <div class="form-group">
                    <label class="form-label">Assigned Warehouse</label>
                    <select name="warehouseId" class="form-control">
                        <option value="-1">Global (ADMIN only)</option>
                        <% if (warehouses != null) { for (Warehouse wh : warehouses) { %>
                            <option value="<%= wh.getWarehouseId() %>"><%= HtmlUtil.escape(wh.getWarehouseName()) %> (<%= HtmlUtil.escape(wh.getLocation()) %>)</option>
                        <% } } %>
                    </select>
                </div>
                <div class="form-group">
                    <label class="form-label">Account Status</label>
                    <select name="status" class="form-control">
                        <option value="1">Active</option>
                        <option value="0">Disabled</option>
                    </select>
                </div>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn btn-secondary" onclick="closeModal('createUserModal')">Cancel</button>
                <button type="submit" class="btn btn-primary">Create Account</button>
            </div>
        </form>
    </div>
</div>

<!-- Modal: Edit User -->
<div class="modal-backdrop" id="editUserModal">
    <div class="modal-dialog">
        <div class="modal-header">
            <div class="modal-title">Edit User Access</div>
            <button type="button" class="modal-close-btn" onclick="closeModal('editUserModal')">&times;</button>
        </div>
        <form method="post" action="<%= cp %>/admin">
            <input type="hidden" name="csrfToken" value="<%= csrf %>" />
            <input type="hidden" name="action" value="updateUser" />
            <input type="hidden" name="userId" id="editUserId" />
            <div class="modal-body">
                <div class="form-group">
                    <label class="form-label">Full Name</label>
                    <input type="text" name="name" id="editUserName" class="form-control" required />
                </div>
                <div class="form-group">
                    <label class="form-label">Email Address</label>
                    <input type="email" name="email" id="editUserEmail" class="form-control" required />
                </div>
                <div class="form-group">
                    <label class="form-label">Role</label>
                    <select name="role" id="editUserRole" class="form-control" required>
                        <option value="ADMIN">ADMIN</option>
                        <option value="WAREHOUSE_MANAGER">WAREHOUSE_MANAGER</option>
                        <option value="INVENTORY_STAFF">INVENTORY_STAFF</option>
                        <option value="PURCHASE_MANAGER">PURCHASE_MANAGER</option>
                        <option value="VIEWER">VIEWER</option>
                    </select>
                </div>
                <div class="form-group">
                    <label class="form-label">Assigned Warehouse</label>
                    <select name="warehouseId" id="editUserWarehouse" class="form-control">
                        <option value="-1">Global (ADMIN only)</option>
                        <% if (warehouses != null) { for (Warehouse wh : warehouses) { %>
                            <option value="<%= wh.getWarehouseId() %>"><%= HtmlUtil.escape(wh.getWarehouseName()) %> (<%= HtmlUtil.escape(wh.getLocation()) %>)</option>
                        <% } } %>
                    </select>
                </div>
                <div class="form-group">
                    <label class="form-label">Account Status</label>
                    <select name="status" id="editUserStatus" class="form-control">
                        <option value="1">Active</option>
                        <option value="0">Disabled</option>
                    </select>
                </div>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn btn-secondary" onclick="closeModal('editUserModal')">Cancel</button>
                <button type="submit" class="btn btn-primary">Save Changes</button>
            </div>
        </form>
    </div>
</div>

<!-- Modal: Reset Password -->
<div class="modal-backdrop" id="resetPasswordModal">
    <div class="modal-dialog">
        <div class="modal-header">
            <div class="modal-title">Reset User Password</div>
            <button type="button" class="modal-close-btn" onclick="closeModal('resetPasswordModal')">&times;</button>
        </div>
        <form method="post" action="<%= cp %>/admin">
            <input type="hidden" name="csrfToken" value="<%= csrf %>" />
            <input type="hidden" name="action" value="resetPassword" />
            <input type="hidden" name="userId" id="resetUserId" />
            <div class="modal-body">
                <p style="margin-bottom:12px;color:var(--text-muted);">Resetting password for: <strong id="resetUserNameText"></strong></p>
                <div class="form-group">
                    <label class="form-label">New Password (min 6 characters)</label>
                    <input type="password" name="newPassword" class="form-control" minlength="6" required />
                </div>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn btn-secondary" onclick="closeModal('resetPasswordModal')">Cancel</button>
                <button type="submit" class="btn btn-danger">Confirm Password Reset</button>
            </div>
        </form>
    </div>
</div>

<!-- Modal: Create Warehouse -->
<div class="modal-backdrop" id="createWarehouseModal">
    <div class="modal-dialog">
        <div class="modal-header">
            <div class="modal-title">Add Warehouse Facility</div>
            <button type="button" class="modal-close-btn" onclick="closeModal('createWarehouseModal')">&times;</button>
        </div>
        <form method="post" action="<%= cp %>/admin">
            <input type="hidden" name="csrfToken" value="<%= csrf %>" />
            <input type="hidden" name="action" value="createWarehouse" />
            <div class="modal-body">
                <div class="form-group">
                    <label class="form-label">Warehouse Name</label>
                    <input type="text" name="warehouseName" class="form-control" required />
                </div>
                <div class="form-group">
                    <label class="form-label">Location / City</label>
                    <input type="text" name="location" class="form-control" required />
                </div>
                <div class="form-group">
                    <label class="form-label">Status</label>
                    <select name="status" class="form-control">
                        <option value="1">Operational</option>
                        <option value="0">Inactive</option>
                    </select>
                </div>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn btn-secondary" onclick="closeModal('createWarehouseModal')">Cancel</button>
                <button type="submit" class="btn btn-primary">Create Warehouse</button>
            </div>
        </form>
    </div>
</div>

<script>
    function editUser(userId, name, email, role, warehouseId, status) {
        document.getElementById('editUserId').value = userId;
        document.getElementById('editUserName').value = name;
        document.getElementById('editUserEmail').value = email;
        document.getElementById('editUserRole').value = role;
        document.getElementById('editUserWarehouse').value = warehouseId ? warehouseId : "-1";
        document.getElementById('editUserStatus').value = status ? "1" : "0";
        openModal('editUserModal');
    }

    function resetUserPassword(userId, name) {
        document.getElementById('resetUserId').value = userId;
        document.getElementById('resetUserNameText').innerText = name;
        openModal('resetPasswordModal');
    }

    function filterUsers() {
        const q = (document.getElementById('userSearchInput').value || '').toLowerCase().trim();
        const r = document.getElementById('userRoleFilter').value;
        document.querySelectorAll('#usersTable tbody tr').forEach(function(row) {
            const matchesText = row.textContent.toLowerCase().includes(q);
            const matchesRole = !r || row.getAttribute('data-role') === r;
            row.style.display = (matchesText && matchesRole) ? '' : 'none';
        });
    }
</script>

<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
