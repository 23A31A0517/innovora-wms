<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="com.inventory.model.User" %>
<%@ page import="com.inventory.util.CsrfUtil" %>
<%
    request.setAttribute("activeNav", "");
    String error = (String) request.getAttribute("error");
    String success = (String) request.getAttribute("success");
    String csrf = CsrfUtil.getOrGenerateToken(session);
    String cp = request.getContextPath();
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Change Password | Invora</title>
    <link rel="stylesheet" href="<%= cp %>/css/style.css">
</head>
<body>

<div class="app-shell">
    <%@ include file="/WEB-INF/views/layout/sidebar.jspf" %>

    <main class="main-content">
        <%@ include file="/WEB-INF/views/layout/header.jspf" %>

        <div class="content-container" style="max-width: 600px;">

            <div class="page-header">
                <div class="page-title-group">
                    <h1>Security & Password Management</h1>
                    <p>Update your personal account password.</p>
                </div>
            </div>

            <% if (error != null) { %>
                <div class="alert-toast error">
                    <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="10"></circle><line x1="12" y1="8" x2="12" y2="12"></line><line x1="12" y1="16" x2="12.01" y2="16"></line></svg>
                    <span><%= error %></span>
                </div>
            <% } %>

            <% if (success != null) { %>
                <div class="alert-toast success">
                    <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2"><polyline points="20 6 9 17 4 12"></polyline></svg>
                    <span><%= success %></span>
                </div>
            <% } %>

            <div class="data-card" style="padding: 28px;">
                <form method="post" action="<%= cp %>/change-password">
                    <input type="hidden" name="csrfToken" value="<%= csrf %>" />

                    <div class="form-group">
                        <label class="form-label" for="currentPassword">Current Password</label>
                        <input type="password" id="currentPassword" name="currentPassword" class="form-control" required autocomplete="current-password" />
                    </div>

                    <div class="form-group">
                        <label class="form-label" for="newPassword">New Password (min 6 characters)</label>
                        <input type="password" id="newPassword" name="newPassword" class="form-control" minlength="6" required autocomplete="new-password" />
                    </div>

                    <div class="form-group" style="margin-bottom: 24px;">
                        <label class="form-label" for="confirmPassword">Confirm New Password</label>
                        <input type="password" id="confirmPassword" name="confirmPassword" class="form-control" minlength="6" required autocomplete="new-password" />
                    </div>

                    <button type="submit" class="btn btn-primary" style="width: 100%;">
                        Update Password
                    </button>
                </form>
            </div>

        </div>
    </main>
</div>

<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
