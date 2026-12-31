package com.inventory.controller;

import com.inventory.model.User;
import com.inventory.service.SearchService;
import com.inventory.util.AccessControlUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Map;

@WebServlet("/search")
public class SearchServlet extends HttpServlet {

    private SearchService searchService;

    @Override
    public void init() {
        searchService = new SearchService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        User user = AccessControlUtil.getLoggedInUser(request);
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        String query = request.getParameter("query");
        Integer scopeWarehouseId = AccessControlUtil.resolveScopeWarehouseId(user, null);
        boolean includeOrders = !AccessControlUtil.isStaff(user);
        boolean includeSuppliers = !AccessControlUtil.isStaff(user);

        Map<String, List<Map<String, String>>> results =
                searchService.globalSearch(query, scopeWarehouseId, includeOrders, includeSuppliers);

        request.setAttribute("query", query);
        request.setAttribute("results", results);

        request.getRequestDispatcher("/WEB-INF/views/search-results.jsp").forward(request, response);
    }
}
