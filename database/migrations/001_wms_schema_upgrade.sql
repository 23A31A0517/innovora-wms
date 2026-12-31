-- Migration 001: WMS Schema Upgrade (Roles, Transactions, POs, Transfers, Notifications, Audit, ML View)
USE inventory_warehouse;

-- Roles
ALTER TABLE users 
MODIFY COLUMN role ENUM('ADMIN', 'WAREHOUSE_MANAGER', 'PURCHASE_MANAGER', 'INVENTORY_STAFF', 'VIEWER') NOT NULL DEFAULT 'INVENTORY_STAFF';

-- Stock Transactions
ALTER TABLE stock_transactions
MODIFY COLUMN transaction_type ENUM('STOCK_IN', 'STOCK_OUT', 'PURCHASE_IN', 'SALE_OUT', 'TRANSFER_IN', 'TRANSFER_OUT', 'ADJUSTMENT', 'RETURN_IN', 'RETURN_OUT') NOT NULL;

-- POs
ALTER TABLE purchase_orders 
MODIFY COLUMN status ENUM('DRAFT', 'CREATED', 'APPROVED', 'ORDERED', 'PARTIALLY_RECEIVED', 'RECEIVED', 'CANCELLED') DEFAULT 'CREATED';

-- Transfers
ALTER TABLE transfers 
MODIFY COLUMN status ENUM('CREATED', 'APPROVED', 'DISPATCHED', 'IN_TRANSIT', 'DELIVERED', 'CANCELLED') DEFAULT 'CREATED';

-- Notifications
CREATE TABLE IF NOT EXISTS notifications (
    notification_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT DEFAULT NULL,
    target_role VARCHAR(50) DEFAULT NULL,
    title VARCHAR(150) NOT NULL,
    message TEXT NOT NULL,
    type VARCHAR(50) NOT NULL DEFAULT 'SYSTEM',
    is_read TINYINT(1) NOT NULL DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Audit Logs
CREATE TABLE IF NOT EXISTS audit_logs (
    log_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT DEFAULT NULL,
    user_name VARCHAR(100) NOT NULL,
    action VARCHAR(50) NOT NULL,
    entity_type VARCHAR(50) NOT NULL,
    entity_id INT DEFAULT NULL,
    description TEXT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- View for ML
CREATE OR REPLACE VIEW v_daily_stock_movement AS
SELECT 
    product_id,
    warehouse_id,
    DATE(created_at) AS movement_date,
    SUM(CASE WHEN transaction_type IN ('STOCK_IN', 'PURCHASE_IN', 'TRANSFER_IN', 'RETURN_IN') THEN quantity ELSE 0 END) AS total_in,
    SUM(CASE WHEN transaction_type IN ('STOCK_OUT', 'SALE_OUT', 'TRANSFER_OUT', 'RETURN_OUT') THEN quantity ELSE 0 END) AS total_out,
    SUM(CASE WHEN transaction_type = 'ADJUSTMENT' THEN quantity ELSE 0 END) AS net_adjustment,
    COUNT(*) AS total_transactions
FROM stock_transactions
GROUP BY product_id, warehouse_id, DATE(created_at);