package com.inventory.filter;

import com.inventory.model.User;
import com.inventory.util.AccessControlUtil;
import com.inventory.util.CsrfUtil;

import javax.servlet.*;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;

@WebFilter(urlPatterns = {
        "/admin",
        "/dashboard",
        "/products",
        "/inventory",
        "/stock-transactions",
        "/transfers",
        "/stock-counts",
        "/orders",
        "/shipments",
        "/suppliers",
        "/reports",
        "/audit-logs",
        "/search",
        "/profile",
        "/change-password",
        "/settings",
        "/support",
        "/tasks",
        "/receiving",
        "/putaway",
        "/picking",
        "/dispatch"
})
public class AuthorizationFilter implements Filter {

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {}

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        HttpSession session = httpRequest.getSession(false);
        User user = null;

        if (session != null) {
            Object userObject = session.getAttribute("loggedInUser");
            if (userObject instanceof User) {
                user = (User) userObject;
            }
        }

        if (user == null) {
            httpResponse.sendRedirect(httpRequest.getContextPath() + "/login");
            return;
        }

        String path = httpRequest.getRequestURI().substring(httpRequest.getContextPath().length());
        String method = httpRequest.getMethod().toUpperCase();

        // 1. Validate CSRF token for state-changing browser requests (POST/PUT/DELETE)
        if ("POST".equals(method) && !"/login".equals(path) && !"/logout".equals(path) && !path.startsWith("/api/")) {
            if (!CsrfUtil.isValid(httpRequest)) {
                httpResponse.sendError(HttpServletResponse.SC_FORBIDDEN,
                        "Invalid or missing CSRF token. Please refresh and try again.");
                return;
            }
        }

        // 2. Enforce warehouse assignment for all non-ADMIN roles on operational paths
        if (!AccessControlUtil.hasValidWarehouseAssignment(user)
                && !path.startsWith("/profile")
                && !path.startsWith("/change-password")
                && !path.startsWith("/support")) {
            httpResponse.sendError(HttpServletResponse.SC_FORBIDDEN,
                    "Your account is not assigned to an active warehouse.");
            return;
        }

        // 3. Centralized RBAC check
        if (!AccessControlUtil.isRouteAuthorized(user, path, method)) {
            if (AccessControlUtil.isViewer(user) && !AccessControlUtil.isReadOnlyHttpMethod(method)) {
                httpResponse.sendError(HttpServletResponse.SC_FORBIDDEN,
                        "Viewer role is strictly read-only. Modifications are forbidden.");
            } else {
                httpResponse.sendError(HttpServletResponse.SC_FORBIDDEN,
                        "Access Denied: You do not have permission to perform this action on " + path);
            }
            return;
        }

        chain.doFilter(request, response);
    }

    @Override
    public void destroy() {}
}
