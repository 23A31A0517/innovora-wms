             <%@ page import="com.inventory.model.Supplier" %>
<%@ page import="java.util.List" %>
<%@ page import="com.inventory.model.Shipment" %>
<%@ page import="com.inventory.model.PurchaseOrder" %>
                    <%@ page import="com.inventory.model.User" %>
                        <%@ page import="com.inventory.model.Warehouse" %>
                            <%@ page import="com.inventory.util.AccessControlUtil" %>
                                <%@ page import="com.inventory.util.CsrfUtil" %>
                                    <%@ page import="com.inventory.util.HtmlUtil" %>
                                        <% request.setAttribute("activeNav", "shipments" ); User currentUser=(session
                                            !=null) ? (User) session.getAttribute("loggedInUser") : null; boolean
                                            canManageShipments=Boolean.TRUE.equals(request.getAttribute("canManageShipments"));
                                            List<Shipment> shipments = (List<Shipment>)
                                                request.getAttribute("shipments");
                                                List<Warehouse> warehouses = (List<Warehouse>)
                                                        request.getAttribute("warehouses");
                                                        List<Supplier> suppliers = (List<Supplier>)
                                                                request.getAttribute("suppliers");
                                                                List<PurchaseOrder> openOrders = (List<PurchaseOrder>)
                                                                        request.getAttribute("openOrders");
                                                                        List<User> staffUsers = (List<User>)
                                                                                request.getAttribute("staffUsers");

                                                                                String paramType = (String)
                                                                                request.getAttribute("paramType");
                                                                                Integer paramWarehouseId = (Integer)
                                                                                request.getAttribute("paramWarehouseId");
                                                                                Integer paramSupplierId = (Integer)
                                                                                request.getAttribute("paramSupplierId");
                                                                                String paramStatus = (String)
                                                                                request.getAttribute("paramStatus");
                                                                                String paramExpectedDate = (String)
                                                                                request.getAttribute("paramExpectedDate");
                                                                                boolean paramDelayed =
                                                                                Boolean.TRUE.equals(request.getAttribute("paramDelayed"));

                                                                                String message =
                                                                                request.getParameter("message");
                                                                                String errorParam =
                                                                                request.getParameter("error");
                                                                                String csrf =
                                                                                CsrfUtil.getOrGenerateToken(session);
                                                                                String cp = request.getContextPath();

                                                                                int totalShipments = shipments != null ?
                                                                                shipments.size() : 0;
                                                                                int inboundCount = 0;
                                                                                int outboundCount = 0;
                                                                                int delayedCount = 0;
                                                                                if (shipments != null) {
                                                                                for (Shipment s : shipments) {
                                                                                if
                                                                                ("INBOUND".equals(s.getShipmentType()))
                                                                                inboundCount++;
                                                                                else if
                                                                                ("OUTBOUND".equals(s.getShipmentType()))
                                                                                outboundCount++;
                                                                                if (s.isDelayed()) delayedCount++;
                                                                                }
                                                                                }
                                                                                %>
                                                                                <!DOCTYPE html>
                                                                                <html lang="en">

                                                                                <head>
                                                                                    <meta charset="UTF-8">
                                                                                    <meta name="viewport"
                                                                                        content="width=device-width, initial-scale=1.0">
                                                                                    <title>Shipments | Innovora WMS
                                                                                    </title>
                                                                                    <link rel="stylesheet"
                                                                                        href="<%= cp %>/css/style.css">
                                                                                </head>

                                                                                <body>

                                                                                    <div class="app-shell">
                                                                                        <%@ include
                                                                                            file="/WEB-INF/views/layout/sidebar.jspf"
                                                                                            %>

                                                                                            <main class="main-content">
                                                                                                <%@ include
                                                                                                    file="/WEB-INF/views/layout/header.jspf"
                                                                                                    %>

                                                                                                    <div
                                                                                                        class="content-container">

                                                                                                        <div
                                                                                                            class="breadcrumb-bar">
                                                                                                            <a
                                                                                                                href="<%= cp %>/dashboard">Dashboard</a>
                                                                                                            <span>/</span>
                                                                                                            <span>Shipments</span>
                                                                                                        </div>

                                                                                                        <div
                                                                                                            class="page-header">
                                                                                                            <div
                                                                                                                class="page-title-group">
                                                                                                                <h1>Shipments
                                                                                                                </h1>
                                                                                                                <p>
                                                                                                                    <%= canManageShipments
                                                                                                                        ? "Schedule inbound deliveries, coordinate receiving responsibilities, and track outbound dispatch."
                                                                                                                        : "Read-only enterprise oversight of inbound and outbound shipments."
                                                                                                                        %>
                                                                                                                </p>
                                                                                                            </div>
                                                                                                            <div
                                                                                                                class="page-actions">
                                                                                                                <% if
                                                                                                                    (canManageShipments)
                                                                                                                    { %>
                                                                                                                    <button
                                                                                                                        type="button"
                                                                                                                        class="btn btn-primary"
                                                                                                                        onclick="openModal('createShipmentModal')">
                                                                                                                        Schedule
                                                                                                                        Shipment
                                                                                                                    </button>
                                                                                                                    <% }
                                                                                                                        %>
                                                                                                            </div>
                                                                                                        </div>

                                                                                                        <% if
                                                                                                            (errorParam
                                                                                                            !=null &&
                                                                                                            !errorParam.isEmpty())
                                                                                                            { %>
                                                                                                            <div
                                                                                                                class="alert-toast error">
                                                                                                                <span>
                                                                                                                    <%= HtmlUtil.escape(errorParam)
                                                                                                                        %>
                                                                                                                </span>
                                                                                                            </div>
                                                                                                            <% } %>
                                                                                                                <% if
                                                                                                                    (message
                                                                                                                    !=null
                                                                                                                    &&
                                                                                                                    !message.isEmpty())
                                                                                                                    { %>
                                                                                                                    <div
                                                                                                                        class="alert-toast success">
                                                                                                                        <span>
                                                                                                                            <%= HtmlUtil.escape(message)
                                                                                                                                %>
                                                                                                                        </span>
                                                                                                                    </div>
                                                                                                                    <% }
                                                                                                                        %>

                                                                                                                        <!-- Summary KPIs -->
                                                                                                                        <div
                                                                                                                            class="stats-grid-4">
                                                                                                                            <div
                                                                                                                                class="stat-card">
                                                                                                                                <div
                                                                                                                                    class="stat-top">
                                                                                                                                    <span
                                                                                                                                        class="stat-label">Filtered
                                                                                                                                        Shipments</span>
                                                                                                                                </div>
                                                                                                                                <div
                                                                                                                                    class="stat-value">
                                                                                                                                    <%= totalShipments
                                                                                                                                        %>
                                                                                                                                </div>
                                                                                                                                <div
                                                                                                                                    class="stat-footer">
                                                                                                                                    Matching
                                                                                                                                    active
                                                                                                                                    criteria
                                                                                                                                </div>
                                                                                                                            </div>
                                                                                                                            <div
                                                                                                                                class="stat-card">
                                                                                                                                <div
                                                                                                                                    class="stat-top">
                                                                                                                                    <span
                                                                                                                                        class="stat-label">Inbound
                                                                                                                                        Shipments</span>
                                                                                                                                </div>
                                                                                                                                <div
                                                                                                                                    class="stat-value">
                                                                                                                                    <%= inboundCount
                                                                                                                                        %>
                                                                                                                                </div>
                                                                                                                                <div
                                                                                                                                    class="stat-footer">
                                                                                                                                    Supplier
                                                                                                                                    &amp;
                                                                                                                                    PO
                                                                                                                                    deliveries
                                                                                                                                </div>
                                                                                                                            </div>
                                                                                                                            <div
                                                                                                                                class="stat-card">
                                                                                                                                <div
                                                                                                                                    class="stat-top">
                                                                                                                                    <span
                                                                                                                                        class="stat-label">Outbound
                                                                                                                                        Shipments</span>
                                                                                                                                </div>
                                                                                                                                <div
                                                                                                                                    class="stat-value">
                                                                                                                                    <%= outboundCount
                                                                                                                                        %>
                                                                                                                                </div>
                                                                                                                                <div
                                                                                                                                    class="stat-footer">
                                                                                                                                    Customer
                                                                                                                                    &amp;
                                                                                                                                    order
                                                                                                                                    dispatches
                                                                                                                                </div>
                                                                                                                            </div>
                                                                                                                            <div
                                                                                                                                class="stat-card">
                                                                                                                                <div
                                                                                                                                    class="stat-top">
                                                                                                                                    <span
                                                                                                                                        class="stat-label">Delayed
                                                                                                                                        Shipments</span>
                                                                                                                                </div>
                                                                                                                                <div class="stat-value"
                                                                                                                                    <% if (delayedCount > 0) { %>style="color:var(--color-danger);"<% } %>>
                                                                                                                                    <%= delayedCount %>
                                                                                                                                </div>
                                                                                                                                <div
                                                                                                                                    class="stat-footer">
                                                                                                                                    Past
                                                                                                                                    expected
                                                                                                                                    arrival
                                                                                                                                    date
                                                                                                                                </div>
                                                                                                                            </div>
                                                                                                                        </div>

                                                                                                                        <!-- Filter Bar -->
                                                                                                                        <form
                                                                                                                            method="get"
                                                                                                                            action="<%= cp %>/shipments"
                                                                                                                            class="filter-bar">
                                                                                                                            <div
                                                                                                                                class="filter-field">
                                                                                                                                <label>Type</label>
                                                                                                                                <select
                                                                                                                                    name="type"
                                                                                                                                    class="form-control">
                                                                                                                                    <option
                                                                                                                                        value="ALL">
                                                                                                                                        All
                                                                                                                                        Types
                                                                                                                                    </option>
                                                                                                                                    <option
                                                                                                                                        value="INBOUND"
                                                                                                                                        <%="INBOUND"
                                                                                                                                        .equals(paramType)
                                                                                                                                        ? "selected"
                                                                                                                                        : ""
                                                                                                                                        %>
                                                                                                                                        >Inbound
                                                                                                                                    </option>
                                                                                                                                    <option
                                                                                                                                        value="OUTBOUND"
                                                                                                                                        <%="OUTBOUND"
                                                                                                                                        .equals(paramType)
                                                                                                                                        ? "selected"
                                                                                                                                        : ""
                                                                                                                                        %>
                                                                                                                                        >Outbound
                                                                                                                                    </option>
                                                                                                                                </select>
                                                                                                                            </div>

                                                                                                                            <% if
                                                                                                                                (AccessControlUtil.isAdmin(currentUser))
                                                                                                                                {
                                                                                                                                %>
                                                                                                                                <div
                                                                                                                                    class="filter-field">
                                                                                                                                    <label>Warehouse</label>
                                                                                                                                    <select
                                                                                                                                        name="warehouseId"
                                                                                                                                        class="form-control">
                                                                                                                                        <option
                                                                                                                                            value="">
                                                                                                                                            All
                                                                                                                                            Warehouses
                                                                                                                                        </option>
                                                                                                                                        <% if
                                                                                                                                            (warehouses
                                                                                                                                            !=null)
                                                                                                                                            {
                                                                                                                                            for
                                                                                                                                            (Warehouse
                                                                                                                                            wh
                                                                                                                                            :
                                                                                                                                            warehouses)
                                                                                                                                            {
                                                                                                                                            %>
                                                                                                                                            <option
                                                                                                                                                value="<%= wh.getWarehouseId() %>"
                                                                                                                                                <%=(paramWarehouseId
                                                                                                                                                !=null
                                                                                                                                                &&
                                                                                                                                                paramWarehouseId==wh.getWarehouseId())
                                                                                                                                                ? "selected"
                                                                                                                                                : ""
                                                                                                                                                %>
                                                                                                                                                >
                                                                                                                                                <%= HtmlUtil.escape(wh.getWarehouseName())
                                                                                                                                                    %>
                                                                                                                                            </option>
                                                                                                                                            <% } }
                                                                                                                                                %>
                                                                                                                                    </select>
                                                                                                                                </div>
                                                                                                                                <% }
                                                                                                                                    %>

                                                                                                                                    <div
                                                                                                                                        class="filter-field">
                                                                                                                                        <label>Supplier</label>
                                                                                                                                        <select
                                                                                                                                            name="supplierId"
                                                                                                                                            class="form-control">
                                                                                                                                            <option
                                                                                                                                                value="">
                                                                                                                                                All
                                                                                                                                                Suppliers
                                                                                                                                            </option>
                                                                                                                                            <% if
                                                                                                                                                (suppliers
                                                                                                                                                !=null)
                                                                                                                                                {
                                                                                                                                                for
                                                                                                                                                (Supplier
                                                                                                                                                sup
                                                                                                                                                :
                                                                                                                                                suppliers)
                                                                                                                                                {
                                                                                                                                                %>
                                                                                                                                                <option
                                                                                                                                                    value="<%= sup.getSupplierId() %>"
                                                                                                                                                    <%=(paramSupplierId
                                                                                                                                                    !=null
                                                                                                                                                    &&
                                                                                                                                                    paramSupplierId==sup.getSupplierId())
                                                                                                                                                    ? "selected"
                                                                                                                                                    : ""
                                                                                                                                                    %>
                                                                                                                                                    >
                                                                                                                                                    <%= HtmlUtil.escape(sup.getSupplierName())
                                                                                                                                                        %>
                                                                                                                                                </option>
                                                                                                                                                <% } }
                                                                                                                                                    %>
                                                                                                                                        </select>
                                                                                                                                    </div>

                                                                                                                                    <div
                                                                                                                                        class="filter-field">
                                                                                                                                        <label>Status</label>
                                                                                                                                        <select
                                                                                                                                            name="status"
                                                                                                                                            class="form-control">
                                                                                                                                            <option
                                                                                                                                                value="ALL">
                                                                                                                                                All
                                                                                                                                                Statuses
                                                                                                                                            </option>
                                                                                                                                            <option
                                                                                                                                                value="EXPECTED"
                                                                                                                                                <%="EXPECTED"
                                                                                                                                                .equals(paramStatus)
                                                                                                                                                ? "selected"
                                                                                                                                                : ""
                                                                                                                                                %>
                                                                                                                                                >Expected
                                                                                                                                            </option>
                                                                                                                                            <option
                                                                                                                                                value="CREATED"
                                                                                                                                                <%="CREATED"
                                                                                                                                                .equals(paramStatus)
                                                                                                                                                ? "selected"
                                                                                                                                                : ""
                                                                                                                                                %>
                                                                                                                                                >Created
                                                                                                                                            </option>
                                                                                                                                            <option
                                                                                                                                                value="IN_TRANSIT"
                                                                                                                                                <%="IN_TRANSIT"
                                                                                                                                                .equals(paramStatus)
                                                                                                                                                ? "selected"
                                                                                                                                                : ""
                                                                                                                                                %>
                                                                                                                                                >In
                                                                                                                                                Transit
                                                                                                                                            </option>
                                                                                                                                            <option
                                                                                                                                                value="ARRIVED"
                                                                                                                                                <%="ARRIVED"
                                                                                                                                                .equals(paramStatus)
                                                                                                                                                ? "selected"
                                                                                                                                                : ""
                                                                                                                                                %>
                                                                                                                                                >Arrived
                                                                                                                                            </option>
                                                                                                                                            <option
                                                                                                                                                value="RECEIVING"
                                                                                                                                                <%="RECEIVING"
                                                                                                                                                .equals(paramStatus)
                                                                                                                                                ? "selected"
                                                                                                                                                : ""
                                                                                                                                                %>
                                                                                                                                                >Receiving
                                                                                                                                            </option>
                                                                                                                                            <option
                                                                                                                                                value="RECEIVED"
                                                                                                                                                <%="RECEIVED"
                                                                                                                                                .equals(paramStatus)
                                                                                                                                                ? "selected"
                                                                                                                                                : ""
                                                                                                                                                %>
                                                                                                                                                >Received
                                                                                                                                            </option>
                                                                                                                                            <option
                                                                                                                                                value="DISPATCHED"
                                                                                                                                                <%="DISPATCHED"
                                                                                                                                                .equals(paramStatus)
                                                                                                                                                ? "selected"
                                                                                                                                                : ""
                                                                                                                                                %>
                                                                                                                                                >Dispatched
                                                                                                                                            </option>
                                                                                                                                            <option
                                                                                                                                                value="DELIVERED"
                                                                                                                                                <%="DELIVERED"
                                                                                                                                                .equals(paramStatus)
                                                                                                                                                ? "selected"
                                                                                                                                                : ""
                                                                                                                                                %>
                                                                                                                                                >Delivered
                                                                                                                                            </option>
                                                                                                                                            <option
                                                                                                                                                value="CANCELLED"
                                                                                                                                                <%="CANCELLED"
                                                                                                                                                .equals(paramStatus)
                                                                                                                                                ? "selected"
                                                                                                                                                : ""
                                                                                                                                                %>
                                                                                                                                                >Cancelled
                                                                                                                                            </option>
                                                                                                                                        </select>
                                                                                                                                    </div>

                                                                                                                                    <div
                                                                                                                                        class="filter-field">
                                                                                                                                        <label>Expected
                                                                                                                                            Date</label>
                                                                                                                                        <input
                                                                                                                                            type="date"
                                                                                                                                            name="expectedDate"
                                                                                                                                            class="form-control"
                                                                                                                                            value="<%= paramExpectedDate != null ? HtmlUtil.escape(paramExpectedDate) : "" %>" />
                                                                                                                                    </div>

                                                                                                                                    <div class="filter-field"
                                                                                                                                        style="min-width:120px;flex:0 0 auto;">
                                                                                                                                        <label>Delay
                                                                                                                                            Status</label>
                                                                                                                                        <select
                                                                                                                                            name="delayed"
                                                                                                                                            class="form-control">
                                                                                                                                            <option
                                                                                                                                                value="false"
                                                                                                                                                <%=!paramDelayed
                                                                                                                                                ? "selected"
                                                                                                                                                : ""
                                                                                                                                                %>
                                                                                                                                                >All
                                                                                                                                            </option>
                                                                                                                                            <option
                                                                                                                                                value="true"
                                                                                                                                                <%=paramDelayed
                                                                                                                                                ? "selected"
                                                                                                                                                : ""
                                                                                                                                                %>
                                                                                                                                                >Delayed
                                                                                                                                                Only
                                                                                                                                            </option>
                                                                                                                                        </select>
                                                                                                                                    </div>

                                                                                                                                    <div
                                                                                                                                        style="display:flex;gap:8px;">
                                                                                                                                        <button
                                                                                                                                            type="submit"
                                                                                                                                            class="btn btn-secondary">Filter</button>
                                                                                                                                        <a href="<%= cp %>/shipments"
                                                                                                                                            class="btn btn-secondary">Reset</a>
                                                                                                                                    </div>
                                                                                                                        </form>

                                                                                                                        <!-- Shipments Table -->
                                                                                                                        <div
                                                                                                                            class="data-card">
                                                                                                                            <div
                                                                                                                                class="card-header-bar">
                                                                                                                                <div
                                                                                                                                    class="card-header-title">
                                                                                                                                    Shipment
                                                                                                                                    Register
                                                                                                                                </div>
                                                                                                                                <input
                                                                                                                                    type="search"
                                                                                                                                    id="shipmentQuickSearch"
                                                                                                                                    class="form-control"
                                                                                                                                    style="max-width:260px;"
                                                                                                                                    placeholder="Quick search tracking or PO..."
                                                                                                                                    oninput="filterShipmentTable()" />
                                                                                                                            </div>
                                                                                                                            <div
                                                                                                                                class="table-responsive">
                                                                                                                                <table
                                                                                                                                    class="invora-table"
                                                                                                                                    id="shipmentTable">
                                                                                                                                    <thead>
                                                                                                                                        <tr>
                                                                                                                                            <th>ID
                                                                                                                                            </th>
                                                                                                                                            <th>Type
                                                                                                                                            </th>
                                                                                                                                            <th>PO
                                                                                                                                                /
                                                                                                                                                Supplier
                                                                                                                                            </th>
                                                                                                                                            <th>Warehouse
                                                                                                                                            </th>
                                                                                                                                            <th>Tracking
                                                                                                                                            </th>
                                                                                                                                            <th>Expected
                                                                                                                                                /
                                                                                                                                                Shipped
                                                                                                                                            </th>
                                                                                                                                            <th>Assigned
                                                                                                                                                Staff
                                                                                                                                            </th>
                                                                                                                                            <th>Status
                                                                                                                                            </th>
                                                                                                                                            <th>Workflow
                                                                                                                                                Actions
                                                                                                                                            </th>
                                                                                                                                        </tr>
                                                                                                                                    </thead>
                                                                                                                                    <tbody>
                                                                                                                                        <% if
                                                                                                                                            (shipments
                                                                                                                                            !=null
                                                                                                                                            &&
                                                                                                                                            !shipments.isEmpty())
                                                                                                                                            {
                                                                                                                                            %>
                                                                                                                                            <% for
                                                                                                                                                (Shipment
                                                                                                                                                s
                                                                                                                                                :
                                                                                                                                                shipments)
                                                                                                                                                {
                                                                                                                                                String
                                                                                                                                                st=s.getStatus()
                                                                                                                                                !=null
                                                                                                                                                ?
                                                                                                                                                s.getStatus()
                                                                                                                                                : ""
                                                                                                                                                ;
                                                                                                                                                String
                                                                                                                                                stClass="badge-neutral"
                                                                                                                                                ;
                                                                                                                                                if
                                                                                                                                                ("RECEIVED".equals(st)
                                                                                                                                                || "DELIVERED"
                                                                                                                                                .equals(st)
                                                                                                                                                || "PUTAWAY"
                                                                                                                                                .equals(st))
                                                                                                                                                stClass="badge-success"
                                                                                                                                                ;
                                                                                                                                                else
                                                                                                                                                if
                                                                                                                                                ("IN_TRANSIT".equals(st)
                                                                                                                                                || "ARRIVED"
                                                                                                                                                .equals(st)
                                                                                                                                                || "RECEIVING"
                                                                                                                                                .equals(st)
                                                                                                                                                || "DISPATCHED"
                                                                                                                                                .equals(st))
                                                                                                                                                stClass="badge-info"
                                                                                                                                                ;
                                                                                                                                                else
                                                                                                                                                if
                                                                                                                                                ("EXPECTED".equals(st)
                                                                                                                                                || "CREATED"
                                                                                                                                                .equals(st)
                                                                                                                                                || "ORDER_ALLOCATED"
                                                                                                                                                .equals(st))
                                                                                                                                                stClass="badge-warning"
                                                                                                                                                ;
                                                                                                                                                else
                                                                                                                                                if
                                                                                                                                                ("CANCELLED".equals(st))
                                                                                                                                                stClass="badge-danger"
                                                                                                                                                ;
                                                                                                                                                %>
                                                                                                                                                <tr>
                                                                                                                                                    <td
                                                                                                                                                        style="font-weight:700;color:var(--text-primary);">
                                                                                                                                                        #
                                                                                                                                                        <%= s.getShipmentId()
                                                                                                                                                            %>
                                                                                                                                                    </td>
                                                                                                                                                    <td>
                                                                                                                                                        <span
                                                                                                                                                            class="badge <% if ("INBOUND".equals(s.getShipmentType())) { %>badge-success<% } else { %>badge-info<% } %>">
                                                                                                                                                            <%= HtmlUtil.escape(s.getShipmentType())
                                                                                                                                                                %>
                                                                                                                                                        </span>
                                                                                                                                                    </td>
                                                                                                                                                    <td>
                                                                                                                                                        <%= s.getPoNumber()
                                                                                                                                                            !=null
                                                                                                                                                            ?
                                                                                                                                                            HtmlUtil.escape(s.getPoNumber())
                                                                                                                                                            : "-"
                                                                                                                                                            %>
                                                                                                                                                            <% if
                                                                                                                                                                (s.getSupplierName()
                                                                                                                                                                !=null)
                                                                                                                                                                {
                                                                                                                                                                %>
                                                                                                                                                                <div
                                                                                                                                                                    style="font-size:11px;color:var(--text-muted);">
                                                                                                                                                                    <%= HtmlUtil.escape(s.getSupplierName())
                                                                                                                                                                        %>
                                                                                                                                                                </div>
                                                                                                                                                                <% }
                                                                                                                                                                    %>
                                                                                                                                                    </td>
                                                                                                                                                    <td>
                                                                                                                                                        <%= HtmlUtil.escape(s.getWarehouseName() != null ? s.getWarehouseName() : ("Warehouse #" + s.getWarehouseId()))
                                                                                                                                                            %>
                                                                                                                                                    </td>
                                                                                                                                                    <td>
                                                                                                                                                        <%= s.getTrackingNumber()
                                                                                                                                                            !=null
                                                                                                                                                            &&
                                                                                                                                                            !s.getTrackingNumber().isBlank()
                                                                                                                                                            ?
                                                                                                                                                            HtmlUtil.escape(s.getTrackingNumber())
                                                                                                                                                            : "-"
                                                                                                                                                            %>
                                                                                                                                                    </td>
                                                                                                                                                    <td>
                                                                                                                                                        <div>
                                                                                                                                                            ETA:
                                                                                                                                                            <%= s.getExpectedDate()
                                                                                                                                                                !=null
                                                                                                                                                                ?
                                                                                                                                                                s.getExpectedDate().toString()
                                                                                                                                                                :
                                                                                                                                                                (s.getDeliveredDate()
                                                                                                                                                                !=null
                                                                                                                                                                ?
                                                                                                                                                                s.getDeliveredDate().toString()
                                                                                                                                                                : "-"
                                                                                                                                                                )
                                                                                                                                                                %>
                                                                                                                                                        </div>
                                                                                                                                                        <% if
                                                                                                                                                            (s.isDelayed())
                                                                                                                                                            {
                                                                                                                                                            %>
                                                                                                                                                            <span
                                                                                                                                                                class="badge badge-danger">DELAYED</span>
                                                                                                                                                            <% }
                                                                                                                                                                %>
                                                                                                                                                    </td>
                                                                                                                                                    <td>
                                                                                                                                                        <%= s.getAssignedToName()
                                                                                                                                                            !=null
                                                                                                                                                            ?
                                                                                                                                                            HtmlUtil.escape(s.getAssignedToName())
                                                                                                                                                            : "Unassigned"
                                                                                                                                                            %>
                                                                                                                                                    </td>
                                                                                                                                                    <td><span
                                                                                                                                                            class="badge <%= stClass %>">
                                                                                                                                                            <%= HtmlUtil.escape(st.replace("_", " "
                                                                                                                                                                ))
                                                                                                                                                                %>
                                                                                                                                                        </span>
                                                                                                                                                    </td>
                                                                                                                                                    <td>
                                                                                                                                                        <% if
                                                                                                                                                            (!canManageShipments)
                                                                                                                                                            {
                                                                                                                                                            %>
                                                                                                                                                            <span
                                                                                                                                                                style="color:var(--text-muted);font-size:12px;">Read-only</span>
                                                                                                                                                            <% } else
                                                                                                                                                                {
                                                                                                                                                                %>
                                                                                                                                                                <div
                                                                                                                                                                    style="display:flex;flex-wrap:wrap;gap:6px;">
                                                                                                                                                                    <% if
                                                                                                                                                                        ("INBOUND".equals(s.getShipmentType()))
                                                                                                                                                                        {
                                                                                                                                                                        %>
                                                                                                                                                                        <% if
                                                                                                                                                                            ("EXPECTED".equals(st)
                                                                                                                                                                            || "CREATED"
                                                                                                                                                                            .equals(st))
                                                                                                                                                                            {
                                                                                                                                                                            %>
                                                                                                                                                                            <form
                                                                                                                                                                                method="post"
                                                                                                                                                                                action="<%= cp %>/shipments"
                                                                                                                                                                                style="margin:0;">
                                                                                                                                                                                <input
                                                                                                                                                                                    type="hidden"
                                                                                                                                                                                    name="csrfToken"
                                                                                                                                                                                    value="<%= csrf %>" />
                                                                                                                                                                                <input
                                                                                                                                                                                    type="hidden"
                                                                                                                                                                                    name="action"
                                                                                                                                                                                    value="transitionStatus" />
                                                                                                                                                                                <input
                                                                                                                                                                                    type="hidden"
                                                                                                                                                                                    name="shipmentId"
                                                                                                                                                                                    value="<%= s.getShipmentId() %>" />
                                                                                                                                                                                <input
                                                                                                                                                                                    type="hidden"
                                                                                                                                                                                    name="targetStatus"
                                                                                                                                                                                    value="IN_TRANSIT" />
                                                                                                                                                                                <button
                                                                                                                                                                                    type="submit"
                                                                                                                                                                                    class="btn btn-secondary btn-sm">Mark
                                                                                                                                                                                    In
                                                                                                                                                                                    Transit</button>
                                                                                                                                                                            </form>
                                                                                                                                                                            <% }
                                                                                                                                                                                %>
                                                                                                                                                                                <% if
                                                                                                                                                                                    ("IN_TRANSIT".equals(st))
                                                                                                                                                                                    {
                                                                                                                                                                                    %>
                                                                                                                                                                                    <form
                                                                                                                                                                                        method="post"
                                                                                                                                                                                        action="<%= cp %>/shipments"
                                                                                                                                                                                        style="margin:0;">
                                                                                                                                                                                        <input
                                                                                                                                                                                            type="hidden"
                                                                                                                                                                                            name="csrfToken"
                                                                                                                                                                                            value="<%= csrf %>" />
                                                                                                                                                                                        <input
                                                                                                                                                                                            type="hidden"
                                                                                                                                                                                            name="action"
                                                                                                                                                                                            value="transitionStatus" />
                                                                                                                                                                                        <input
                                                                                                                                                                                            type="hidden"
                                                                                                                                                                                            name="shipmentId"
                                                                                                                                                                                            value="<%= s.getShipmentId() %>" />
                                                                                                                                                                                        <input
                                                                                                                                                                                            type="hidden"
                                                                                                                                                                                            name="targetStatus"
                                                                                                                                                                                            value="ARRIVED" />
                                                                                                                                                                                        <button
                                                                                                                                                                                            type="submit"
                                                                                                                                                                                            class="btn btn-primary btn-sm">Mark
                                                                                                                                                                                            Arrived</button>
                                                                                                                                                                                    </form>
                                                                                                                                                                                    <% }
                                                                                                                                                                                        %>
                                                                                                                                                                                        <% if
                                                                                                                                                                                            ("ARRIVED".equals(st)
                                                                                                                                                                                            || "RECEIVING"
                                                                                                                                                                                            .equals(st))
                                                                                                                                                                                            {
                                                                                                                                                                                            %>
                                                                                                                                                                                            <a href="<%= cp %>/receiving"
                                                                                                                                                                                                class="btn btn-primary btn-sm">Verify
                                                                                                                                                                                                &amp;
                                                                                                                                                                                                Receive</a>
                                                                                                                                                                                            <% }
                                                                                                                                                                                                %>
                                                                                                                                                                                                <% } else
                                                                                                                                                                                                    {
                                                                                                                                                                                                    %>
                                                                                                                                                                                                    <% if ("ORDER_ALLOCATED".equals(st) || "CREATED".equals(st)) { %>
                                                                                                                                                                                                    <a href="<%= cp %>/picking" class="btn btn-primary btn-sm">Open Picking</a>
                                                                                                                                                                                                    <% } %>
                                                                                                                                                                                                            <% if
                                                                                                                                                                                                                ("DISPATCHED".equals(st))
                                                                                                                                                                                                                {
                                                                                                                                                                                                                %>
                                                                                                                                                                                                                <form
                                                                                                                                                                                                                    method="post"
                                                                                                                                                                                                                    action="<%= cp %>/shipments"
                                                                                                                                                                                                                    style="margin:0;">
                                                                                                                                                                                                                    <input
                                                                                                                                                                                                                        type="hidden"
                                                                                                                                                                                                                        name="csrfToken"
                                                                                                                                                                                                                        value="<%= csrf %>" />
                                                                                                                                                                                                                    <input
                                                                                                                                                                                                                        type="hidden"
                                                                                                                                                                                                                        name="action"
                                                                                                                                                                                                                        value="transitionStatus" />
                                                                                                                                                                                                                    <input
                                                                                                                                                                                                                        type="hidden"
                                                                                                                                                                                                                        name="shipmentId"
                                                                                                                                                                                                                        value="<%= s.getShipmentId() %>" />
                                                                                                                                                                                                                    <input
                                                                                                                                                                                                                        type="hidden"
                                                                                                                                                                                                                        name="targetStatus"
                                                                                                                                                                                                                        value="DELIVERED" />
                                                                                                                                                                                                                    <button
                                                                                                                                                                                                                        type="submit"
                                                                                                                                                                                                                        class="btn btn-secondary btn-sm">Mark
                                                                                                                                                                                                                        Delivered</button>
                                                                                                                                                                                                                </form>
                                                                                                                                                                                                                <% }
                                                                                                                                                                                                                    %>
                                                                                                                                                                                                                    <% }
                                                                                                                                                                                                                        %>

                                                                                                                                                                                                                        <% if (
    ("INBOUND".equals(s.getShipmentType())
        && ("EXPECTED".equals(st) || "CREATED".equals(st)
            || "IN_TRANSIT".equals(st) || "ARRIVED".equals(st)))
    || ("OUTBOUND".equals(s.getShipmentType())
        && ("ORDER_ALLOCATED".equals(st) || "CREATED".equals(st)
            || "PICKING".equals(st) || "PACKING".equals(st)
            || "READY_FOR_DISPATCH".equals(st)))
) { %>
                                                                                                                                                                                                                            <form
                                                                                                                                                                                                                                method="post"
                                                                                                                                                                                                                                action="<%= cp %>/shipments"
                                                                                                                                                                                                                                style="margin:0;"
                                                                                                                                                                                                                                onsubmit="return confirm('Cancel shipment #<%= s.getShipmentId() %>?');">
                                                                                                                                                                                                                                <input
                                                                                                                                                                                                                                    type="hidden"
                                                                                                                                                                                                                                    name="csrfToken"
                                                                                                                                                                                                                                    value="<%= csrf %>" />
                                                                                                                                                                                                                                <input
                                                                                                                                                                                                                                    type="hidden"
                                                                                                                                                                                                                                    name="action"
                                                                                                                                                                                                                                    value="transitionStatus" />
                                                                                                                                                                                                                                <input
                                                                                                                                                                                                                                    type="hidden"
                                                                                                                                                                                                                                    name="shipmentId"
                                                                                                                                                                                                                                    value="<%= s.getShipmentId() %>" />
                                                                                                                                                                                                                                <input
                                                                                                                                                                                                                                    type="hidden"
                                                                                                                                                                                                                                    name="targetStatus"
                                                                                                                                                                                                                                    value="CANCELLED" />
                                                                                                                                                                                                                                <button
                                                                                                                                                                                                                                    type="submit"
                                                                                                                                                                                                                                    class="btn btn-danger btn-sm">Cancel</button>
                                                                                                                                                                                                                            </form>
                                                                                                                                                                                                                            <% }
                                                                                                                                                                                                                                %>
                                                                                                                                                                </div>
                                                                                                                                                                <% }
                                                                                                                                                                    %>
                                                                                                                                                    </td>
                                                                                                                                                </tr>
                                                                                                                                                <% }
                                                                                                                                                    %>
                                                                                                                                                    <% } else
                                                                                                                                                        {
                                                                                                                                                        %>
                                                                                                                                                        <tr>
                                                                                                                                                            <td colspan="9"
                                                                                                                                                                class="empty-state-box">
                                                                                                                                                                No
                                                                                                                                                                shipments
                                                                                                                                                                found
                                                                                                                                                                matching
                                                                                                                                                                the
                                                                                                                                                                current
                                                                                                                                                                filters.
                                                                                                                                                            </td>
                                                                                                                                                        </tr>
                                                                                                                                                        <% }
                                                                                                                                                            %>
                                                                                                                                    </tbody>
                                                                                                                                </table>
                                                                                                                            </div>
                                                                                                                        </div>

                                                                                                    </div>
                                                                                            </main>
                                                                                    </div>

                                                                                    <% if (canManageShipments) { %>
                                                                                        <!-- Modal: Schedule Shipment -->
                                                                                        <div class="modal-backdrop"
                                                                                            id="createShipmentModal">
                                                                                            <div class="modal-dialog">
                                                                                                <div
                                                                                                    class="modal-header">
                                                                                                    <div
                                                                                                        class="modal-title">
                                                                                                        Schedule
                                                                                                        Warehouse
                                                                                                        Shipment</div>
                                                                                                    <button
                                                                                                        type="button"
                                                                                                        class="modal-close-btn"
                                                                                                        onclick="closeModal('createShipmentModal')">&times;</button>
                                                                                                </div>
                                                                                                <form method="post"
                                                                                                    action="<%= cp %>/shipments">
                                                                                                    <input type="hidden"
                                                                                                        name="csrfToken"
                                                                                                        value="<%= csrf %>" />
                                                                                                    <input type="hidden"
                                                                                                        name="action"
                                                                                                        value="createShipment" />
                                                                                                    <div
                                                                                                        class="modal-body">
                                                                                                        <div
                                                                                                            style="display:grid;grid-template-columns:1fr 1fr;gap:12px;">
                                                                                                            <div
                                                                                                                class="form-group">
                                                                                                                <label
                                                                                                                    class="form-label">Shipment
                                                                                                                    Type</label>
                                                                                                                <select
                                                                                                                    name="shipmentType"
                                                                                                                    class="form-control"
                                                                                                                    required>
                                                                                                                    <option
                                                                                                                        value="INBOUND">
                                                                                                                        INBOUND
                                                                                                                    </option>
                                                                                                                    <option
                                                                                                                        value="OUTBOUND">
                                                                                                                        OUTBOUND
                                                                                                                    </option>
                                                                                                                </select>
                                                                                                            </div>
                                                                                                            <div
                                                                                                                class="form-group">
                                                                                                                <label
                                                                                                                    class="form-label">Warehouse</label>
                                                                                                                <select
                                                                                                                    name="warehouseId"
                                                                                                                    class="form-control"
                                                                                                                    required>
                                                                                                                    <% if
                                                                                                                        (warehouses
                                                                                                                        !=null)
                                                                                                                        {
                                                                                                                        for
                                                                                                                        (Warehouse
                                                                                                                        wh
                                                                                                                        :
                                                                                                                        warehouses)
                                                                                                                        {
                                                                                                                        if
                                                                                                                        (AccessControlUtil.canAccessWarehouse(currentUser,
                                                                                                                        wh.getWarehouseId()))
                                                                                                                        {
                                                                                                                        %>
                                                                                                                        <option
                                                                                                                            value="<%= wh.getWarehouseId() %>">
                                                                                                                            <%= HtmlUtil.escape(wh.getWarehouseName())
                                                                                                                                %>
                                                                                                                        </option>
                                                                                                                        <% } }
                                                                                                                            }
                                                                                                                            %>
                                                                                                                </select>
                                                                                                            </div>
                                                                                                        </div>

                                                                                                        <div
                                                                                                            class="form-group">
                                                                                                            <label
                                                                                                                class="form-label">Linked
                                                                                                                Purchase
                                                                                                                Order
                                                                                                                (Optional)</label>
                                                                                                            <select
                                                                                                                name="purchaseOrderId"
                                                                                                                class="form-control">
                                                                                                                <option
                                                                                                                    value="">
                                                                                                                    None
                                                                                                                    /
                                                                                                                    Standalone
                                                                                                                    Shipment
                                                                                                                </option>
                                                                                                                <% if
                                                                                                                    (openOrders
                                                                                                                    !=null)
                                                                                                                    {
                                                                                                                    for
                                                                                                                    (PurchaseOrder
                                                                                                                    po :
                                                                                                                    openOrders)
                                                                                                                    { %>
                                                                                                                    <option
                                                                                                                        value="<%= po.getPurchaseOrderId() %>">
                                                                                                                        <%= HtmlUtil.escape(po.getPoNumber())
                                                                                                                            %>
                                                                                                                            —
                                                                                                                            <%= HtmlUtil.escape(po.getSupplierName())
                                                                                                                                %>
                                                                                                                    </option>
                                                                                                                    <% } }
                                                                                                                        %>
                                                                                                            </select>
                                                                                                        </div>

                                                                                                        <div
                                                                                                            style="display:grid;grid-template-columns:1fr 1fr;gap:12px;">
                                                                                                            <div
                                                                                                                class="form-group">
                                                                                                                <label
                                                                                                                    class="form-label">Tracking
                                                                                                                    Number</label>
                                                                                                                <input
                                                                                                                    type="text"
                                                                                                                    name="trackingNumber"
                                                                                                                    class="form-control"
                                                                                                                    placeholder="e.g. TRK-2026-001" />
                                                                                                            </div>
                                                                                                            <div
                                                                                                                class="form-group">
                                                                                                                <label
                                                                                                                    class="form-label">Carrier</label>
                                                                                                                <input
                                                                                                                    type="text"
                                                                                                                    name="carrier"
                                                                                                                    class="form-control"
                                                                                                                    placeholder="e.g. BlueDart / FedEx" />
                                                                                                            </div>
                                                                                                        </div>

                                                                                                        <div
                                                                                                            style="display:grid;grid-template-columns:1fr 1fr;gap:12px;">
                                                                                                            <div
                                                                                                                class="form-group">
                                                                                                                <label
                                                                                                                    class="form-label">Shipped
                                                                                                                    Date</label>
                                                                                                                <input
                                                                                                                    type="date"
                                                                                                                    name="shippedDate"
                                                                                                                    class="form-control" />
                                                                                                            </div>
                                                                                                            <div
                                                                                                                class="form-group">
                                                                                                                <label
                                                                                                                    class="form-label">Expected
                                                                                                                    Arrival
                                                                                                                    Date</label>
                                                                                                                <input
                                                                                                                    type="date"
                                                                                                                    name="expectedDate"
                                                                                                                    class="form-control" />
                                                                                                            </div>
                                                                                                        </div>

                                                                                                        <% if
                                                                                                            (staffUsers
                                                                                                            !=null &&
                                                                                                            !staffUsers.isEmpty())
                                                                                                            { %>
                                                                                                            <div
                                                                                                                class="form-group">
                                                                                                                <label
                                                                                                                    class="form-label">Assign
                                                                                                                    Receiving
                                                                                                                    /
                                                                                                                    Dispatch
                                                                                                                    Staff</label>
                                                                                                                <select
                                                                                                                    name="assignedTo"
                                                                                                                    class="form-control">
                                                                                                                    <option
                                                                                                                        value="">
                                                                                                                        Unassigned
                                                                                                                    </option>
                                                                                                                    <% for
                                                                                                                        (User
                                                                                                                        st
                                                                                                                        :
                                                                                                                        staffUsers)
                                                                                                                        {
                                                                                                                        %>
                                                                                                                        <option
                                                                                                                            value="<%= st.getUserId() %>">
                                                                                                                            <%= HtmlUtil.escape(st.getName())
                                                                                                                                %>
                                                                                                                        </option>
                                                                                                                        <% }
                                                                                                                            %>
                                                                                                                </select>
                                                                                                            </div>
                                                                                                            <% } %>

                                                                                                                <div
                                                                                                                    class="form-group">
                                                                                                                    <label
                                                                                                                        class="form-label">Notes</label>
                                                                                                                    <input
                                                                                                                        type="text"
                                                                                                                        name="notes"
                                                                                                                        class="form-control"
                                                                                                                        maxlength="255"
                                                                                                                        placeholder="Dock or handling instructions" />
                                                                                                                </div>
                                                                                                    </div>
                                                                                                    <div
                                                                                                        class="modal-footer">
                                                                                                        <button
                                                                                                            type="button"
                                                                                                            class="btn btn-secondary"
                                                                                                            onclick="closeModal('createShipmentModal')">Cancel</button>
                                                                                                        <button
                                                                                                            type="submit"
                                                                                                            class="btn btn-primary">Schedule
                                                                                                            Shipment</button>
                                                                                                    </div>
                                                                                                </form>
                                                                                            </div>
                                                                                        </div>
                                                                                        <% } %>

                                                                                            <script>
                                                                                                function filterShipmentTable() {
                                                                                                    const q = (document.getElementById('shipmentQuickSearch').value || '').toLowerCase().trim();
                                                                                                    document.querySelectorAll('#shipmentTable tbody tr').forEach(function (row) {
                                                                                                        if (row.querySelector('td[colspan]')) return;
                                                                                                        row.style.display = row.textContent.toLowerCase().includes(q) ? '' : 'none';
                                                                                                    });
                                                                                                }
                                                                                            </script>

                                                                                            <%@ include
                                                                                                file="/WEB-INF/views/layout/footer.jspf"
                                                                                                %>