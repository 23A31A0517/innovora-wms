package com.inventory.controller;

import com.inventory.model.Product;
import com.inventory.service.ProductService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;

@WebServlet("/api/v1/products")
public class ApiProductsServlet extends HttpServlet {

    private ProductService productService;

    @Override
    public void init() {
        productService = new ProductService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        List<Product> products = productService.getAllProducts();

        PrintWriter out = response.getWriter();
        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < products.size(); i++) {
            Product p = products.get(i);
            json.append("{")
                .append("\"productId\":").append(p.getProductId()).append(",")
                .append("\"sku\":\"").append(escapeJson(p.getSku())).append("\",")
                .append("\"productName\":\"").append(escapeJson(p.getProductName())).append("\",")
                .append("\"category\":\"").append(escapeJson(p.getCategory())).append("\",")
                .append("\"price\":").append(p.getPrice()).append(",")
                .append("\"minimumStock\":").append(p.getMinimumStock())
                .append("}");
            if (i < products.size() - 1) json.append(",");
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