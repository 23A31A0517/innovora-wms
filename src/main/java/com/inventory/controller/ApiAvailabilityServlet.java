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

@WebServlet("/api/v1/availability")
public class ApiAvailabilityServlet extends HttpServlet {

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

        String sku = request.getParameter("sku");
        String warehouseStr = request.getParameter("warehouseId");
        int warehouseId = 0;
        if (warehouseStr != null) {
            try { warehouseId = Integer.parseInt(warehouseStr.trim()); } catch (NumberFormatException ignored) {}
        }

        List<Inventory> list = inventoryService.searchInventory(sku, warehouseId, null);

        PrintWriter out = response.getWriter();
        StringBuilder json = new StringBuilder("{\"items\":[");
        for (int i = 0; i < list.size(); i++) {
            Inventory inv = list.get(i);
            json.append("{")
                .append("\"productId\":").append(inv.getProductId()).append(",")
                .append("\"sku\":\"").append(escape(inv.getSku())).append("\",")
                .append("\"productName\":\"").append(escape(inv.getProductName())).append("\",")
                .append("\"warehouseId\":").append(inv.getWarehouseId()).append(",")
                .append("\"warehouseName\":\"").append(escape(inv.getWarehouseName())).append("\",")
                .append("\"onHandQuantity\":").append(inv.getQuantity()).append(",")
                .append("\"reservedQuantity\":").append(inv.getReservedQuantity()).append(",")
                .append("\"availableQuantity\":").append(inv.getAvailableQuantity()).append(",")
                .append("\"inTransitQuantity\":").append(inv.getInTransitQuantity())
                .append("}");
            if (i < list.size() - 1) json.append(",");
        }
        json.append("]}");

        out.print(json.toString());
        out.flush();
    }

    private String escape(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
