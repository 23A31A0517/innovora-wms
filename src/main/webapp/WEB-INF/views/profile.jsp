<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="com.inventory.model.User" %>
<%
    request.setAttribute("activeNav", "");
    User profileUser = (session != null) ? (User) session.getAttribute("loggedInUser") : null;
    String cp = request.getContextPath();
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>My Profile | Invora</title>
    <link rel="stylesheet" href="<%= cp %>/css/style.css">
</head>
<body>

<div class="app-shell">
    <%@ include file="/WEB-INF/views/layout/sidebar.jspf" %>

    <main class="main-content">
        <%@ include file="/WEB-INF/views/layout/header.jspf" %>

        <div class="content-container" style="max-width: 700px;">

            <div class="page-header">
                <div class="page-title-group">
                    <h1>User Profile Details</h1>
                    <p>Your authenticated session credentials and operational role scope.</p>
                </div>
            </div>

            <div class="data-card" style="padding: 28px;">
                <div style="display: flex; align-items: center; gap: 18px; margin-bottom: 24px;">
                    <div class="user-avatar-circle" style="width: 56px; height: 56px; font-size: 20px;">
                        <%= (profileUser != null && profileUser.getName() != null && !profileUser.getName().isEmpty()) ? profileUser.getName().substring(0, 1).toUpperCase() : "U" %>
                    </div>
                    <div>
                        <h2 style="font-size: 18px; font-weight: 800; color: var(--text-primary);">
                            <%= profileUser != null ? profileUser.getName() : "Authenticated User" %>
                        </h2>
                        <span class="user-role-pill <%= profileUser != null ? profileUser.getRole().toLowerCase() : "" %>">
                            <%= profileUser != null ? profileUser.getRole() : "" %>
                        </span>
                    </div>
                </div>

                <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 16px; margin-bottom: 24px;">
                    <div class="form-group">
                        <label class="form-label">Email Address</label>
                        <input type="text" class="form-control" value="<%= profileUser != null ? profileUser.getEmail() : "" %>" readonly />
                    </div>

                    <div class="form-group">
                        <label class="form-label">Warehouse Scope</label>
                        <input type="text" class="form-control" value="<%= (profileUser != null && profileUser.getWarehouseId() != null) ? ("Warehouse #" + profileUser.getWarehouseId()) : "Global (All Warehouses)" %>" readonly />
                    </div>

                    <div class="form-group">
                        <label class="form-label">Account Status</label>
                        <input type="text" class="form-control" value="<%= (profileUser != null && profileUser.isStatus()) ? "Active" : "Disabled" %>" readonly />
                    </div>

                    <div class="form-group">
                        <label class="form-label">Member Since</label>
                        <input type="text" class="form-control" value="<%= (profileUser != null && profileUser.getCreatedAt() != null) ? profileUser.getCreatedAt().toString().replace("T", " ") : "2026-09-05" %>" readonly />
                    </div>
                </div>

                <div style="display: flex; gap: 12px; justify-content: flex-end;">
                    <a href="<%= cp %>/change-password" class="btn btn-primary">
                        Change Account Password
                    </a>
                </div>
            </div>

        </div>
    </main>
</div>

<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
