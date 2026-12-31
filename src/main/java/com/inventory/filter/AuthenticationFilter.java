package com.inventory.filter;

import com.inventory.model.User;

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
public class AuthenticationFilter implements Filter {

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {}

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        HttpSession session = httpRequest.getSession(false);
        User loggedInUser = null;

        if (session != null) {
            Object userObject = session.getAttribute("loggedInUser");
            if (userObject instanceof User) {
                loggedInUser = (User) userObject;
            }
        }

        if (loggedInUser == null) {
            httpResponse.sendRedirect(httpRequest.getContextPath() + "/login");
            return;
        }

        if (!loggedInUser.isStatus()) {
            session.invalidate();
            httpResponse.sendRedirect(httpRequest.getContextPath() + "/login?error=account_disabled");
            return;
        }

        chain.doFilter(request, response);
    }

    @Override
    public void destroy() {}
}
