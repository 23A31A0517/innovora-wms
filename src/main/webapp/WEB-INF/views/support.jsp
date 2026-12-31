<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%
    request.setAttribute("activeNav", "support");
    String cp = request.getContextPath();
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Help & Support | Invora</title>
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
                    <h1>Operational Help & Technical Documentation</h1>
                    <p>Guidance on inventory rules, transfer lifecycles, and access permissions.</p>
                </div>
            </div>

            <div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(300px, 1fr)); gap: 20px;">
                <div class="data-card" style="padding: 24px;">
                    <div style="display: flex; align-items: center; gap: 12px; margin-bottom: 12px;">
                        <div class="stat-icon blue">
                            <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="2"><path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20"></path><path d="M6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15A2.5 2.5 0 0 1 6.5 2z"></path></svg>
                        </div>
                        <h3 style="font-size: 16px; font-weight: 700;">Inventory Availability Rule</h3>
                    </div>
                    <p style="color: var(--text-secondary); line-height: 1.5; font-size: 13px;">
                        <strong>Available = On-Hand - Reserved</strong><br>
                        Online order reservations commit stock immediately without altering physical on-hand units until dispatch.
                    </p>
                </div>

                <div class="data-card" style="padding: 24px;">
                    <div style="display: flex; align-items: center; gap: 12px; margin-bottom: 12px;">
                        <div class="stat-icon green">
                            <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="2"><rect x="1" y="3" width="15" height="13"></rect><polygon points="16 8 20 8 23 11 23 16 16 16 16 8"></polygon></svg>
                        </div>
                        <h3 style="font-size: 16px; font-weight: 700;">Transfer Operations</h3>
                    </div>
                    <p style="color: var(--text-secondary); line-height: 1.5; font-size: 13px;">
                        Dispatched transfers decrement source on-hand stock and increase in-transit stock. Destination stock increments upon verified receipt.
                    </p>
                </div>

                <div class="data-card" style="padding: 24px;">
                    <div style="display: flex; align-items: center; gap: 12px; margin-bottom: 12px;">
                        <div class="stat-icon amber">
                            <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"></path></svg>
                        </div>
                        <h3 style="font-size: 16px; font-weight: 700;">Role Authorization</h3>
                    </div>
                    <p style="color: var(--text-secondary); line-height: 1.5; font-size: 13px;">
                        Warehouse managers and inventory staff are scoped strictly to their assigned facilities on the server. Viewers have read-only access.
                    </p>
                </div>
            </div>

        </div>
    </main>
</div>

<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
