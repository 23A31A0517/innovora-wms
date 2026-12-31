
<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List" %>
<%@ page import="com.inventory.model.Shipment" %>
<%@ page import="com.inventory.model.ShipmentItem" %>
<%@ page import="com.inventory.util.CsrfUtil" %>
<%@ page import="com.inventory.util.HtmlUtil" %>
<%
    request.setAttribute("activeNav", "receiving");

    List<Shipment> inboundShipments =
            (List<Shipment>) request.getAttribute("inboundShipments");

    String message = request.getParameter("message");
    String errorParam = request.getParameter("error");
    String csrf = CsrfUtil.getOrGenerateToken(session);
    String cp = request.getContextPath();
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Inbound Receiving | Innovora WMS</title>
    <link rel="stylesheet" href="<%= cp %>/css/style.css">
    <style>
        .receiving-shipment {
            margin-bottom: 22px;
        }

        .receiving-shipment-header {
            display: flex;
            justify-content: space-between;
            align-items: center;
            flex-wrap: wrap;
            gap: 12px;
            padding: 16px 20px;
            border-bottom: 1px solid var(--border-color, #e5e7eb);
        }

        .receiving-shipment-meta {
            display: flex;
            flex-wrap: wrap;
            gap: 16px;
            font-size: 13px;
            color: var(--text-secondary, #6b7280);
            margin-top: 6px;
        }

        .inspection-form {
            display: grid;
            grid-template-columns: repeat(3, minmax(75px, 1fr)) minmax(150px, 1.5fr) auto;
            align-items: end;
            gap: 8px;
            min-width: 520px;
        }

        .inspection-form .form-group {
            margin-bottom: 0;
        }

        .inspection-form label {
            display: block;
            font-size: 11px;
            margin-bottom: 5px;
        }

        .inspection-form input {
            width: 100%;
            min-width: 0;
        }

        .inspection-complete {
            color: #15803d;
            font-weight: 600;
        }

        .inspection-pending {
            color: #b45309;
            font-weight: 600;
        }

        @media (max-width: 760px) {
            .inspection-form {
                grid-template-columns: repeat(2, minmax(100px, 1fr));
                min-width: 0;
            }

            .inspection-form button {
                grid-column: 1 / -1;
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

            <div class="breadcrumb-bar">
                <a href="<%= cp %>/dashboard">My Dashboard</a>
                <span>/</span>
                <span>Receiving</span>
            </div>

            <div class="page-header">
                <div class="page-title-group">
                    <h1>Inbound Receiving</h1>
                    <p>
                        Inspect each shipment item, record good, damaged and missing
                        quantities, and post accepted goods to putaway inventory.
                    </p>
                </div>
            </div>

            <% if (errorParam != null && !errorParam.isEmpty()) { %>
                <div class="alert-toast error">
                    <span><%= HtmlUtil.escape(errorParam) %></span>
                </div>
            <% } %>

            <% if (message != null && !message.isEmpty()) { %>
                <div class="alert-toast success">
                    <span><%= HtmlUtil.escape(message) %></span>
                </div>
            <% } %>

            <div class="data-card">
                <div class="card-header-bar">
                    <div class="card-header-title">
                        Inbound Shipments Awaiting Inspection
                    </div>
                    <span class="badge badge-info">
                        <%= inboundShipments != null ? inboundShipments.size() : 0 %> Active
                    </span>
                </div>

                <% if (inboundShipments != null && !inboundShipments.isEmpty()) { %>

                    <% for (Shipment shipment : inboundShipments) {
                        List<ShipmentItem> items = shipment.getItems();
                        String status = shipment.getStatus() != null
                                ? shipment.getStatus().replace("_", " ")
                                : "UNKNOWN";
                    %>

                    <div class="receiving-shipment">

                        <div class="receiving-shipment-header">
                            <div>
                                <strong>
                                    Shipment #<%= shipment.getShipmentId() %>
                                </strong>

                                <div class="receiving-shipment-meta">
                                    <span>
                                        Tracking:
                                        <%= shipment.getTrackingNumber() != null
                                                ? HtmlUtil.escape(shipment.getTrackingNumber())
                                                : "-" %>
                                    </span>

                                    <span>
                                        Purchase Order:
                                        <%= shipment.getPoNumber() != null
                                                ? HtmlUtil.escape(shipment.getPoNumber())
                                                : "Standalone" %>
                                    </span>

                                    <span>
                                        Supplier:
                                        <%= shipment.getSupplierName() != null
                                                ? HtmlUtil.escape(shipment.getSupplierName())
                                                : "-" %>
                                    </span>

                                    <span>
                                        Status: <%= HtmlUtil.escape(status) %>
                                    </span>
                                </div>
                            </div>

                            <span class="badge badge-warning">
                                <%= items != null ? items.size() : 0 %> Items
                            </span>
                        </div>

                        <% if (items == null || items.isEmpty()) { %>

                            <div class="empty-state-box" style="padding:20px;">
                                No shipment items have been allocated to this shipment.
                            </div>

                        <% } else { %>

                            <div class="table-responsive">
                                <table class="invora-table">
                                    <thead>
                                        <tr>
                                            <th>Product</th>
                                            <th>Expected</th>
                                            <th>Inspection</th>
                                        </tr>
                                    </thead>

                                    <tbody>
                                    <% for (ShipmentItem item : items) {
                                        int expected = item.getExpectedQuantity();
                                        int good = item.getInspectedGoodQuantity();
                                        int damaged = item.getInspectedDamagedQuantity();
                                        int missing = item.getInspectedMissingQuantity();

                                        boolean inspected =
                                                good + damaged + missing > 0;
                                    %>

                                        <tr>
                                            <td>
                                                <strong>
                                                    <%= HtmlUtil.escape(item.getProductName() != null
                                                            ? item.getProductName()
                                                            : "Product #" + item.getProductId()) %>
                                                </strong>

                                                <div style="font-size:12px;color:#6b7280;">
                                                    SKU:
                                                    <%= item.getSku() != null
                                                            ? HtmlUtil.escape(item.getSku())
                                                            : "-" %>
                                                    <br>
                                                    Item #<%= item.getShipmentItemId() %>
                                                </div>
                                            </td>

                                            <td>
                                                <strong><%= expected %></strong>
                                            </td>

                                            <td>
                                                <% if (inspected) { %>

                                                    <div class="inspection-complete">
                                                        <span>Inspection completed</span>
                                                    </div>

                                                    <div style="font-size:13px;margin-top:6px;">
                                                        Good: <strong><%= good %></strong>
                                                        &nbsp; Damaged: <strong><%= damaged %></strong>
                                                        &nbsp; Missing: <strong><%= missing %></strong>
                                                    </div>

                                                <% } else { %>

                                                    <div class="inspection-pending"
                                                         style="margin-bottom:10px;">
                                                        Inspection pending
                                                    </div>

                                                    <form
                                                        class="inspection-form"
                                                        method="post"
                                                        action="<%= cp %>/receiving"
                                                        data-expected="<%= expected %>"
                                                        onsubmit="return validateInspection(this);">

                                                        <input type="hidden"
                                                               name="csrfToken"
                                                               value="<%= csrf %>">

                                                        <input type="hidden"
                                                               name="action"
                                                               value="inspectShipmentItem">

                                                        <input type="hidden"
                                                               name="shipmentId"
                                                               value="<%= shipment.getShipmentId() %>">

                                                        <input type="hidden"
                                                               name="shipmentItemId"
                                                               value="<%= item.getShipmentItemId() %>">

                                                        <div class="form-group">
                                                            <label>Good Qty</label>
                                                            <input type="number"
                                                                   name="goodQuantity"
                                                                   class="form-control"
                                                                   min="0"
                                                                   max="<%= expected %>"
                                                                   value="<%= expected %>"
                                                                   required>
                                                        </div>

                                                        <div class="form-group">
                                                            <label>Damaged Qty</label>
                                                            <input type="number"
                                                                   name="damagedQuantity"
                                                                   class="form-control"
                                                                   min="0"
                                                                   max="<%= expected %>"
                                                                   value="0"
                                                                   required>
                                                        </div>

                                                        <div class="form-group">
                                                            <label>Missing Qty</label>
                                                            <input type="number"
                                                                   name="missingQuantity"
                                                                   class="form-control"
                                                                   min="0"
                                                                   max="<%= expected %>"
                                                                   value="0"
                                                                   required>
                                                        </div>

                                                        <div class="form-group">
                                                            <label>Inspection Notes</label>
                                                            <input type="text"
                                                                   name="notes"
                                                                   class="form-control"
                                                                   maxlength="255"
                                                                   placeholder="Optional notes">
                                                        </div>

                                                        <button type="submit"
                                                                class="btn btn-primary btn-sm">
                                                            Confirm Inspection
                                                        </button>

                                                    </form>

                                                <% } %>
                                            </td>
                                        </tr>

                                    <% } %>
                                    </tbody>
                                </table>
                            </div>

                        <% } %>
                    </div>

                    <% } %>

                <% } else { %>

                    <div class="empty-state-box" style="padding:30px;">
                        No inbound shipments are currently awaiting inspection.
                    </div>

                <% } %>
            </div>

        </div>
    </main>
</div>

<script>
    function validateInspection(form) {
        const expected = Number(form.dataset.expected);

        const good = Number(form.elements["goodQuantity"].value);
        const damaged = Number(form.elements["damagedQuantity"].value);
        const missing = Number(form.elements["missingQuantity"].value);

        if (![good, damaged, missing].every(Number.isInteger)
                || good < 0 || damaged < 0 || missing < 0) {
            alert("Enter valid non-negative whole quantities.");
            return false;
        }

        if (good + damaged + missing !== expected) {
            alert(
                "The quantities must add up to the expected quantity of "
                + expected + "."
            );
            return false;
        }

        return confirm(
            "Confirm inspection? This shipment item can only be inspected once."
        );
    }
</script>

<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
</body>
</html>
