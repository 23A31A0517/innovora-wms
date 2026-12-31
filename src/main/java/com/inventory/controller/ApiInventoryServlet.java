package com.inventory.controller;

import com.inventory.model.Inventory;
import com.inventory.service.InventoryService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;

@WebServlet("/api/v1/inventory")
public class ApiInventoryServlet extends HttpServlet {

    private InventoryService inventoryService;

    @Override
    public void init() {
        inventoryService = new InventoryService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        String query = request.getParameter("query");
        String warehouseStr = request.getParameter("warehouseId");
        int warehouseId = 0;
        if (warehouseStr != null) {
            try { warehouseId = Integer.parseInt(warehouseStr); } catch (NumberFormatException ignored) {}
        }

        List<Inventory> inventoryList = inventoryService.searchInventory(query, warehouseId, null);

        PrintWriter out = response.getWriter();
        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < inventoryList.size(); i++) {
            Inventory inv = inventoryList.get(i);
            json.append("{")
                .append("\"inventoryId\":").append(inv.getInventoryId()).append(",")
                .append("\"productId\":").append(inv.getProductId()).append(",")
                .append("\"productName\":\"").append(escapeJson(inv.getProductName())).append("\",")
                .append("\"warehouseId\":").append(inv.getWarehouseId()).append(",")
                .append("\"warehouseName\":\"").append(escapeJson(inv.getWarehouseName())).append("\",")
                .append("\"quantity\":").append(inv.getQuantity())
                .append("}");
            if (i < inventoryList.size() - 1) json.append(",");
        }
        json.append("]");

        out.print(json.toString());
        out.flush();
    }

    private String escapeJson(String input) {
        if (input == null) return "";
        return input.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}