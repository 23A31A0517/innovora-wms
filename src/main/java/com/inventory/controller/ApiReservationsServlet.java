package com.inventory.controller;

import com.inventory.dao.ApiClientDAO;
import com.inventory.dao.IntegrationEventDAO;
import com.inventory.model.OrderReservation;
import com.inventory.model.OrderReservationItem;
import com.inventory.service.OrderReservationService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@WebServlet("/api/v1/reservations/*")
public class ApiReservationsServlet extends HttpServlet {

    private OrderReservationService orderReservationService;
    private IntegrationEventDAO integrationEventDAO;

    @Override
    public void init() {
        orderReservationService = new OrderReservationService();
        integrationEventDAO = new IntegrationEventDAO();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        String pathInfo = request.getPathInfo();
        PrintWriter out = response.getWriter();

        if (pathInfo != null && pathInfo.length() > 1) {
            String orderRef = pathInfo.substring(1);
            OrderReservation res = orderReservationService.findByOrderReference(orderRef);
            if (res == null) {
                response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                out.print("{\"status\":404,\"error\":\"Reservation not found\"}");
                return;
            }

            out.print("{" +
                    "\"orderReference\":\"" + escape(res.getOrderReference()) + "\"," +
                    "\"warehouseId\":" + res.getWarehouseId() + "," +
                    "\"warehouseName\":\"" + escape(res.getWarehouseName()) + "\"," +
                    "\"status\":\"" + res.getStatus() + "\"," +
                    "\"notes\":\"" + escape(res.getNotes()) + "\"," +
                    "\"createdAt\":\"" + (res.getCreatedAt() != null ? res.getCreatedAt().toString() : "") + "\"" +
                    "}");
            return;
        }

        String warehouseStr = request.getParameter("warehouseId");
        Integer whId = null;
        if (warehouseStr != null) {
            try { whId = Integer.parseInt(warehouseStr.trim()); } catch (NumberFormatException ignored) {}
        }

        List<OrderReservation> list = orderReservationService.getAllReservations(whId);
        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            OrderReservation r = list.get(i);
            json.append("{")
                .append("\"orderReference\":\"").append(escape(r.getOrderReference())).append("\",")
                .append("\"warehouseId\":").append(r.getWarehouseId()).append(",")
                .append("\"warehouseName\":\"").append(escape(r.getWarehouseName())).append("\",")
                .append("\"status\":\"").append(r.getStatus()).append("\"")
                .append("}");
            if (i < list.size() - 1) json.append(",");
        }
        json.append("]");
        out.print(json.toString());
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        PrintWriter out = response.getWriter();

        String idempotencyKey = request.getHeader("Idempotency-Key");
        if (idempotencyKey != null && !idempotencyKey.trim().isEmpty()) {
            IntegrationEventDAO.EventRecord cached = integrationEventDAO.getEventByIdempotencyKey(idempotencyKey.trim());
            if (cached != null) {
                out.print(cached.responsePayload != null ? cached.responsePayload : "{\"status\":200,\"message\":\"Already processed\"}");
                return;
            }
        }

        ApiClientDAO.ApiClientInfo client = (ApiClientDAO.ApiClientInfo) request.getAttribute("apiClient");
        String sourceSystem = client != null ? client.clientIdentifier : "ECOMMERCE";

        String pathInfo = request.getPathInfo();

        // 1. Dispatch confirmation: POST /api/v1/reservations/{ref}/dispatch
        if (pathInfo != null && pathInfo.endsWith("/dispatch")) {
            String[] parts = pathInfo.split("/");
            if (parts.length >= 2) {
                String orderRef = parts[1];
                boolean success = orderReservationService.dispatchReservation(orderRef, 1);
                if (success) {
                    String resp = "{\"status\":200,\"orderReference\":\"" + escape(orderRef) + "\",\"action\":\"DISPATCH\",\"message\":\"Stock deducted and reservation released\"}";
                    if (idempotencyKey != null) integrationEventDAO.recordEvent(idempotencyKey.trim(), sourceSystem, "DISPATCH", orderRef, "PROCESSED", resp);
                    out.print(resp);
                } else {
                    response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                    out.print("{\"status\":400,\"error\":\"Dispatch failed. Reservation not found or not in RESERVED status.\"}");
                }
                return;
            }
        }

        // 2. Cancellation: POST /api/v1/reservations/{ref}/cancel
        if (pathInfo != null && pathInfo.endsWith("/cancel")) {
            String[] parts = pathInfo.split("/");
            if (parts.length >= 2) {
                String orderRef = parts[1];
                boolean success = orderReservationService.cancelReservation(orderRef, 1);
                if (success) {
                    String resp = "{\"status\":200,\"orderReference\":\"" + escape(orderRef) + "\",\"action\":\"CANCEL\",\"message\":\"Reservation released\"}";
                    if (idempotencyKey != null) integrationEventDAO.recordEvent(idempotencyKey.trim(), sourceSystem, "CANCEL", orderRef, "PROCESSED", resp);
                    out.print(resp);
                } else {
                    response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                    out.print("{\"status\":400,\"error\":\"Cancellation failed. Reservation not found or already closed.\"}");
                }
                return;
            }
        }

        // 3. New Reservation: POST /api/v1/reservations
        StringBuilder body = new StringBuilder();
        try (BufferedReader reader = request.getReader()) {
            String line;
            while ((line = reader.readLine()) != null) body.append(line);
        }
        String bodyText = body.toString();

        String orderReference = extractJsonString(bodyText, "orderReference");
        int warehouseId = extractJsonInt(bodyText, "warehouseId", 1);
        int productId = extractJsonInt(bodyText, "productId", 0);
        int quantity = extractJsonInt(bodyText, "quantity", 0);
        String notes = extractJsonString(bodyText, "notes");

        if (orderReference == null || orderReference.trim().isEmpty() || productId <= 0 || quantity <= 0) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.print("{\"status\":400,\"error\":\"Missing required fields: orderReference, productId, quantity\"}");
            return;
        }

        List<OrderReservationItem> items = new ArrayList<>();
        items.add(new OrderReservationItem(productId, quantity));

        boolean success = orderReservationService.createReservation(orderReference, warehouseId, items, notes, 1);
        if (success) {
            String resp = "{\"status\":201,\"orderReference\":\"" + escape(orderReference) + "\",\"action\":\"RESERVE\",\"message\":\"Stock reserved atomically\"}";
            if (idempotencyKey != null) integrationEventDAO.recordEvent(idempotencyKey.trim(), sourceSystem, "RESERVE", bodyText, "PROCESSED", resp);
            response.setStatus(HttpServletResponse.SC_CREATED);
            out.print(resp);
        } else {
            response.setStatus(HttpServletResponse.SC_CONFLICT);
            out.print("{\"status\":409,\"error\":\"Reservation rejected. Insufficient available stock or duplicate orderReference.\"}");
        }
    }

    private String extractJsonString(String json, String key) {
        Pattern pattern = Pattern.compile("\"" + key + "\"\\s*:\\s*\"([^\"]+)\"");
        Matcher matcher = pattern.matcher(json);
        return matcher.find() ? matcher.group(1) : null;
    }

    private int extractJsonInt(String json, String key, int def) {
        Pattern pattern = Pattern.compile("\"" + key + "\"\\s*:\\s*([0-9]+)");
        Matcher matcher = pattern.matcher(json);
        if (matcher.find()) {
            try { return Integer.parseInt(matcher.group(1)); } catch (NumberFormatException ignored) {}
        }
        return def;
    }

    private String escape(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
