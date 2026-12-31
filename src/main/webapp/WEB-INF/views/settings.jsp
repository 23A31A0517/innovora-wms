<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="com.inventory.model.User" %>
<%
    request.setAttribute("activeNav", "settings");
    User user = (session != null) ? (User) session.getAttribute("loggedInUser") : null;
    String cp = request.getContextPath();
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>System Settings | Invora</title>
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
                    <h1>Application & Integration Settings</h1>
                    <p>Review system configuration, environment parameters, and integration interfaces.</p>
                </div>
            </div>

            <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 24px;">
                <!-- Environment Config Card -->
                <div class="data-card" style="padding: 24px;">
                    <h3 style="font-size: 16px; font-weight: 700; margin-bottom: 16px;">Runtime Environment</h3>
                    <div style="display: flex; flex-direction: column; gap: 12px;">
                        <div style="display: flex; justify-content: space-between; border-bottom: 1px solid var(--border-color); padding-bottom: 8px;">
                            <span style="color: var(--text-muted);">Application Version</span>
                            <span style="font-weight: 700;">Invora WMS v1.0 Enterprise</span>
                        </div>
                        <div style="display: flex; justify-content: space-between; border-bottom: 1px solid var(--border-color); padding-bottom: 8px;">
                            <span style="color: var(--text-muted);">Java Runtime</span>
                            <span style="font-weight: 700;">Java 17 (LTS)</span>
                        </div>
                        <div style="display: flex; justify-content: space-between; border-bottom: 1px solid var(--border-color); padding-bottom: 8px;">
                            <span style="color: var(--text-muted);">Application Container</span>
                            <span style="font-weight: 700;">Apache Tomcat 9.0 (javax.servlet)</span>
                        </div>
                        <div style="display: flex; justify-content: space-between; border-bottom: 1px solid var(--border-color); padding-bottom: 8px;">
                            <span style="color: var(--text-muted);">Database Engine</span>
                            <span style="font-weight: 700;">MySQL 8.0 InnoDB</span>
                        </div>
                        <div style="display: flex; justify-content: space-between; padding-bottom: 8px;">
                            <span style="color: var(--text-muted);">Password Hashing</span>
                            <span class="badge badge-success">BCRYPT 12-ROUNDS</span>
                        </div>
                    </div>
                </div>

                <!-- API & E-Commerce Integration Card -->
                <div class="data-card" style="padding: 24px;">
                    <h3 style="font-size: 16px; font-weight: 700; margin-bottom: 16px;">Integration Foundations</h3>
                    <p style="color: var(--text-secondary); margin-bottom: 16px; font-size: 13px;">
                        Invora provides authenticated REST endpoints for future E-Commerce Storefronts and Point-of-Sale (POS) systems.
                    </p>
                    <div style="display: flex; flex-direction: column; gap: 10px;">
                        <div style="background: var(--bg-surface-alt); padding: 10px 14px; border-radius: var(--radius-md); font-size: 12px;">
                            <strong>REST API Base:</strong> <code><%= cp %>/api/v1</code>
                        </div>
                        <div style="background: var(--bg-surface-alt); padding: 10px 14px; border-radius: var(--radius-md); font-size: 12px;">
                            <strong>Authentication Header:</strong> <code>X-Invora-API-Key: &lt;key&gt;</code>
                        </div>
                        <div style="background: var(--bg-surface-alt); padding: 10px 14px; border-radius: var(--radius-md); font-size: 12px;">
                            <strong>Health Check Endpoint:</strong> <code>GET <%= cp %>/api/v1/health</code>
                        </div>
                        <div style="background: var(--bg-surface-alt); padding: 10px 14px; border-radius: var(--radius-md); font-size: 12px;">
                            <strong>Idempotency Header:</strong> <code>Idempotency-Key: &lt;uuid&gt;</code>
                        </div>
                    </div>
                </div>
            </div>

        </div>
    </main>
</div>

<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
