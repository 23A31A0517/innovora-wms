package com.inventory.controller;

import com.inventory.model.User;
import com.inventory.service.UserService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;

@WebServlet("/change-password")
public class ChangePasswordServlet extends HttpServlet {

    private UserService userService;

    @Override
    public void init() {
        userService = new UserService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        User user = (session != null) ? (User) session.getAttribute("loggedInUser") : null;
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        request.getRequestDispatcher("/WEB-INF/views/change-password.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");
        HttpSession session = request.getSession(false);
        User user = (session != null) ? (User) session.getAttribute("loggedInUser") : null;

        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        String currentPassword = request.getParameter("currentPassword");
        String newPassword = request.getParameter("newPassword");
        String confirmPassword = request.getParameter("confirmPassword");

        String error = null;

        if (currentPassword == null || currentPassword.trim().isEmpty()) {
            error = "Please enter your current password.";
        } else if (newPassword == null || newPassword.isEmpty()) {
            error = "Please enter a new password.";
        } else if (newPassword.length() < 6) {
            error = "New password must be at least 6 characters.";
        } else if (confirmPassword == null || confirmPassword.isEmpty()) {
            error = "Please confirm your new password.";
        } else if (!newPassword.equals(confirmPassword)) {
            error = "New password and confirmation do not match.";
        } else if (currentPassword.equals(newPassword)) {
            error = "New password must be different from current password.";
        } else {
            boolean passwordChanged = userService.changePassword(
                    user.getUserId(),
                    currentPassword,
                    newPassword,
                    confirmPassword
            );

            if (!passwordChanged) {
                error = "Current password entered is incorrect.";
            }
        }

        if (error != null) {
            request.setAttribute("error", error);
        } else {
            request.setAttribute("success", "Your password has been changed successfully.");
        }

        request.getRequestDispatcher("/WEB-INF/views/change-password.jsp").forward(request, response);
    }
}
