package com.inventory.filter;

import com.inventory.dao.ApiClientDAO;

import javax.servlet.*;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebFilter("/api/v1/*")
public class ApiAuthenticationFilter implements Filter {

    private ApiClientDAO apiClientDAO;

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        apiClientDAO = new ApiClientDAO();
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        String path = httpRequest.getRequestURI().substring(httpRequest.getContextPath().length());

        // Allow public health check without credentials
        if ("/api/v1/health".equals(path)) {
            chain.doFilter(request, response);
            return;
        }

        // Require API Key in header X-Invora-API-Key or Authorization: Bearer
        String apiKey = httpRequest.getHeader("X-Invora-API-Key");
        if (apiKey == null || apiKey.trim().isEmpty()) {
            String authHeader = httpRequest.getHeader("Authorization");
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                apiKey = authHeader.substring(7).trim();
            }
        }

        ApiClientDAO.ApiClientInfo client = apiClientDAO.validateApiKey(apiKey);
        if (client == null) {
            httpResponse.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            httpResponse.setContentType("application/json");
            httpResponse.setCharacterEncoding("UTF-8");
            httpResponse.getWriter().write("{\"status\":401,\"error\":\"Unauthorized\",\"message\":\"Missing or invalid API key in X-Invora-API-Key header\"}");
            return;
        }

        // Attach client info to request for audit / idempotency tracking
        httpRequest.setAttribute("apiClient", client);
        chain.doFilter(request, response);
    }

    @Override
    public void destroy() {}
}
