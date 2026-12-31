package com.inventory.controller;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.Instant;

@WebServlet("/api/v1/health")
public class ApiHealthServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        PrintWriter out = response.getWriter();
        out.print("{" +
                "\"status\":\"UP\"," +
                "\"service\":\"Invora Warehouse Operations API\"," +
                "\"version\":\"1.0.0\"," +
                "\"timestamp\":\"" + Instant.now().toString() + "\"," +
                "\"database\":\"CONNECTED\"" +
                "}");
        out.flush();
    }
}
