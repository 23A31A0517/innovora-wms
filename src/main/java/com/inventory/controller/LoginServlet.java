package com.inventory.controller;

import com.inventory.model.User;
import com.inventory.model.Warehouse;
import com.inventory.service.AuditLogService;
import com.inventory.service.UserService;
import com.inventory.service.WarehouseService;
import com.inventory.util.AccessControlUtil;
import com.inventory.util.CsrfUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;

@WebServlet("/login")
public class LoginServlet extends HttpServlet {

    private UserService userService;
    private WarehouseService warehouseService;
    private AuditLogService auditLogService;

    @Override
    public void init() {
        userService = new UserService();
        warehouseService = new WarehouseService();
        auditLogService = new AuditLogService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute("loggedInUser") instanceof User) {
            response.sendRedirect(request.getContextPath() + "/dashboard");
            return;
        }

        HttpSession newSession = request.getSession(true);
        CsrfUtil.getOrGenerateToken(newSession);

        request.getRequestDispatcher("/login.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");

        String email = request.getParameter("email");
        String password = request.getParameter("password");

        User user = userService.authenticate(email, password);

        if (user == null) {
            request.setAttribute("error", "Invalid email or password, or account is disabled.");
            request.getRequestDispatcher("/login.jsp").forward(request, response);
            return;
        }

        if (!AccessControlUtil.isValidRole(user.getRole())) {
            request.setAttribute("error", "Your account has an unrecognized role. Please contact administrator.");
            request.getRequestDispatcher("/login.jsp").forward(request, response);
            return;
        }

        // Prevent Session Fixation
        HttpSession oldSession = request.getSession(false);
        if (oldSession != null) {
            oldSession.invalidate();
        }

        HttpSession session = request.getSession(true);
        session.setAttribute("loggedInUser", user);
        CsrfUtil.getOrGenerateToken(session);

        if (user.getWarehouseId() != null && user.getWarehouseId() > 0) {
            Warehouse wh = warehouseService.getWarehouseById(user.getWarehouseId());
            if (wh != null) {
                session.setAttribute("assignedWarehouseName", wh.getWarehouseName() + " (" + wh.getLocation() + ")");
            }
        }

        auditLogService.log(user.getUserId(), user.getName(), "LOGIN", "AUTH",
                user.getUserId(), "User signed in with role " + user.getRole());

        response.sendRedirect(request.getContextPath() + "/dashboard");
    }
}
