package com.inventory.controller;

import com.inventory.model.StockTransaction;
import com.inventory.service.StockTransactionService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;

@WebServlet("/api/v1/stock")
public class ApiStockServlet extends HttpServlet {

    private StockTransactionService stockTransactionService;

    @Override
    public void init() {
        stockTransactionService = new StockTransactionService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        List<StockTransaction> transactions = stockTransactionService.getAllTransactions();

        PrintWriter out = response.getWriter();
        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < transactions.size(); i++) {
            StockTransaction t = transactions.get(i);
            json.append("{")
                .append("\"transactionId\":").append(t.getTransactionId()).append(",")
                .append("\"productId\":").append(t.getProductId()).append(",")
                .append("\"warehouseId\":").append(t.getWarehouseId()).append(",")
                .append("\"transactionType\":\"").append(escapeJson(t.getTransactionType())).append("\",")
                .append("\"quantity\":").append(t.getQuantity()).append(",")
                .append("\"referenceType\":\"").append(escapeJson(t.getReferenceType())).append("\",")
                .append("\"reason\":\"").append(escapeJson(t.getReason())).append("\"")
                .append("}");
            if (i < transactions.size() - 1) json.append(",");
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