<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List" %>
<%@ page import="java.util.Map" %>
<%@ page import="com.inventory.util.HtmlUtil" %>
<%
    request.setAttribute("activeNav", "");
    String query = (String) request.getAttribute("query");
    Map<String, List<Map<String, String>>> results = (Map<String, List<Map<String, String>>>) request.getAttribute("results");
    String cp = request.getContextPath();
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Search Results | Innovora WMS</title>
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
                    <h1>Search Results</h1>
                    <p>Authorized workspace lookup for: <strong><%= HtmlUtil.escape(query) %></strong></p>
                </div>
            </div>

            <% if (results != null && !results.isEmpty()) { %>
                <% for (Map.Entry<String, List<Map<String, String>>> entry : results.entrySet()) { %>
                    <div class="data-card">
                        <div class="card-header-bar">
                            <div class="card-header-title"><%= HtmlUtil.escape(entry.getKey().toUpperCase()) %> (<%= entry.getValue().size() %> matches)</div>
                        </div>
                        <div class="table-responsive">
                            <table class="invora-table">
                                <tbody>
                                    <% for (Map<String, String> row : entry.getValue()) { %>
                                    <tr>
                                        <td style="font-weight:700;color:var(--text-primary);"><%= HtmlUtil.escape(row.get("title")) %></td>
                                        <td><%= HtmlUtil.escape(row.get("subtitle")) %></td>
                                        <td style="text-align:right;">
                                            <a href="<%= cp %>/<%= HtmlUtil.escape(row.get("link")) %>" class="btn btn-secondary btn-sm">Open</a>
                                        </td>
                                    </tr>
                                    <% } %>
                                </tbody>
                            </table>
                        </div>
                    </div>
                <% } %>
            <% } else { %>
                <div class="data-card empty-state-box">
                    No matching records found for "<%= HtmlUtil.escape(query) %>" within your authorized scope.
                </div>
            <% } %>

        </div>
    </main>
</div>

<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
