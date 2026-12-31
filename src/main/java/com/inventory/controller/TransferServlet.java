package com.inventory.controller;

import com.inventory.model.Product;
import com.inventory.model.Transfer;
import com.inventory.model.User;
import com.inventory.model.Warehouse;
import com.inventory.service.ProductService;
import com.inventory.service.TransferService;
import com.inventory.service.WarehouseService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.util.List;

@WebServlet("/transfers")
public class TransferServlet extends HttpServlet {

    private TransferService transferService;
    private ProductService productService;
    private WarehouseService warehouseService;

    @Override
    public void init() {
        transferService = new TransferService();
        productService = new ProductService();
        warehouseService = new WarehouseService();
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

        Integer scopedWarehouseId = "ADMIN".equals(user.getRole()) ? null : user.getWarehouseId();
        List<Transfer> transfers = transferService.getAllTransfers(scopedWarehouseId);
        List<Product> products = productService.getAllProducts();
        List<Warehouse> warehouses = warehouseService.getActiveWarehouses();

        request.setAttribute("transfers", transfers);
        request.setAttribute("products", products);
        request.setAttribute("warehouses", warehouses);

        request.getRequestDispatcher("/WEB-INF/views/transfers.jsp").forward(request, response);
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

        if ("VIEWER".equals(user.getRole())) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Viewers cannot manage transfers.");
            return;
        }

        String action = request.getParameter("action");

        try {
            if ("createTransfer".equals(action)) {
                int productId = Integer.parseInt(request.getParameter("productId"));
                int sourceWarehouseId = Integer.parseInt(request.getParameter("sourceWarehouseId"));
                int destinationWarehouseId = Integer.parseInt(request.getParameter("destinationWarehouseId"));
                int quantity = Integer.parseInt(request.getParameter("quantity"));
                String trackingId = request.getParameter("trackingId");

                // Enforce warehouse scoping: staff/manager can only dispatch from their warehouse
                if (!"ADMIN".equals(user.getRole()) && user.getWarehouseId() != null && user.getWarehouseId() != sourceWarehouseId) {
                    response.sendError(HttpServletResponse.SC_FORBIDDEN, "Unauthorized source warehouse");
                    return;
                }

                boolean success = transferService.createTransfer(productId, sourceWarehouseId, destinationWarehouseId, quantity, user.getUserId(), trackingId);
                if (success) {
                    response.sendRedirect(request.getContextPath() + "/transfers?message=Transfer+request+created+successfully");
                    return;
                } else {
                    request.setAttribute("error", "Failed to create transfer. Ensure source has available stock and destination differs.");
                }

            } else if ("approveTransfer".equals(action)) {
                int transferId = Integer.parseInt(request.getParameter("transferId"));
                boolean success = transferService.approveTransfer(transferId, user.getUserId());
                if (success) {
                    response.sendRedirect(request.getContextPath() + "/transfers?message=Transfer+approved");
                    return;
                } else {
                    request.setAttribute("error", "Unable to approve transfer.");
                }

            } else if ("dispatchTransfer".equals(action)) {
                int transferId = Integer.parseInt(request.getParameter("transferId"));
                boolean success = transferService.dispatchTransfer(transferId, user.getUserId());
                if (success) {
                    response.sendRedirect(request.getContextPath() + "/transfers?message=Transfer+dispatched+and+in-transit");
                    return;
                } else {
                    request.setAttribute("error", "Unable to dispatch transfer. Verify available stock.");
                }

            } else if ("receiveTransfer".equals(action)) {
                int transferId = Integer.parseInt(request.getParameter("transferId"));
                boolean success = transferService.receiveTransfer(transferId, user.getUserId());
                if (success) {
                    response.sendRedirect(request.getContextPath() + "/transfers?message=Transfer+received+and+stocked");
                    return;
                } else {
                    request.setAttribute("error", "Unable to receive transfer. Verify transfer status.");
                }

            } else if ("cancelTransfer".equals(action)) {
                int transferId = Integer.parseInt(request.getParameter("transferId"));
                boolean success = transferService.cancelTransfer(transferId, user.getUserId());
                if (success) {
                    response.sendRedirect(request.getContextPath() + "/transfers?message=Transfer+cancelled");
                    return;
                } else {
                    request.setAttribute("error", "Unable to cancel transfer. Only non-dispatched transfers can be cancelled.");
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            request.setAttribute("error", "Error processing transfer: " + e.getMessage());
        }

        doGet(request, response);
    }
}
