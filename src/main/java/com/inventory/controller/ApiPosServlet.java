package com.inventory.controller;

import com.inventory.dao.ApiClientDAO;
import com.inventory.dao.IntegrationEventDAO;
import com.inventory.service.OrderReservationService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@WebServlet("/api/v1/pos/sale")
public class ApiPosServlet extends HttpServlet {

    private OrderReservationService orderReservationService;
    private IntegrationEventDAO integrationEventDAO;

    @Override
    public void init() {
        orderReservationService = new OrderReservationService();
        integrationEventDAO = new IntegrationEventDAO();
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
        String sourceSystem = client != null ? client.clientIdentifier : "POS";

        StringBuilder body = new StringBuilder();
        try (BufferedReader reader = request.getReader()) {
            String line;
            while ((line = reader.readLine()) != null) body.append(line);
        }
        String bodyText = body.toString();

        String receiptNumber = extractJsonString(bodyText, "receiptNumber");
        int warehouseId = extractJsonInt(bodyText, "warehouseId", 1);
        int productId = extractJsonInt(bodyText, "productId", 0);
        int quantity = extractJsonInt(bodyText, "quantity", 0);

        if (productId <= 0 || quantity <= 0) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.print("{\"status\":400,\"error\":\"Missing or invalid productId or quantity\"}");
            return;
        }

        if (receiptNumber == null || receiptNumber.trim().isEmpty()) {
            receiptNumber = "POS-REC-" + System.currentTimeMillis();
        }

        boolean success = orderReservationService.recordPosSale(receiptNumber, warehouseId, productId, quantity, 1);
        if (success) {
            String resp = "{\"status\":200,\"receiptNumber\":\"" + escape(receiptNumber) + "\",\"action\":\"POS_SALE\",\"quantity\":" + quantity + ",\"message\":\"Stock deducted directly without affecting online order reservations\"}";
            if (idempotencyKey != null) integrationEventDAO.recordEvent(idempotencyKey.trim(), sourceSystem, "POS_SALE", bodyText, "PROCESSED", resp);
            out.print(resp);
        } else {
            response.setStatus(HttpServletResponse.SC_CONFLICT);
            out.print("{\"status\":409,\"error\":\"POS sale rejected. Insufficient unreserved stock available at this warehouse.\"}");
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
