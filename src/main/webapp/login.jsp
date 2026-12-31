<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="com.inventory.util.CsrfUtil" %>
<%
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
    <title>Sign In | Invora Warehouse Operations</title>
    <link rel="stylesheet" href="<%= cp %>/css/style.css">
</head>
<body class="login-page-body">

<div class="login-container">
    <div class="login-brand-wrapper">
        <%@ include file="/WEB-INF/views/layout/brand.jspf" %>
    </div>

    <div class="login-card">
        <h1>Welcome back</h1>
        <p>Sign in to manage authoritative warehouse inventory.</p>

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

        <form method="post" action="<%= cp %>/login">
            <input type="hidden" name="csrfToken" value="<%= csrf %>" />

            <div class="form-group">
                <label class="form-label" for="email">Email Address</label>
                <input type="email" id="email" name="email" class="form-control" placeholder="name@inventory.com" required autocomplete="email" autofocus />
            </div>

            <div class="form-group" style="margin-bottom: 24px;">
                <label class="form-label" for="password">Password</label>
                <input type="password" id="password" name="password" class="form-control" placeholder="••••••••" required autocomplete="current-password" />
            </div>

            <button type="submit" class="btn btn-primary" style="width: 100%; padding: 10px;">
                Sign In to Invora
            </button>
        </form>
    </div>

    <div class="login-footer-text">
        Invora Warehouse Operations &bull; Commercial Grade Platform
    </div>
</div>

</body>
</html>
