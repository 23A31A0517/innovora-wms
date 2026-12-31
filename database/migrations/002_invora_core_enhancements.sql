-- Migration 002: Invora Core Enhancements
-- Adds reserved/in-transit quantities, atomic reservations, stock counts, API clients, and idempotency ledger.

USE inventory_warehouse;

-- 1. Ensure inventory supports reserved and in-transit tracking
SET @exist := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='inventory_warehouse' AND table_name='inventory' AND column_name='reserved_quantity');
SET @sql := IF(@exist = 0, 'ALTER TABLE inventory ADD COLUMN reserved_quantity INT NOT NULL DEFAULT 0', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @exist := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='inventory_warehouse' AND table_name='inventory' AND column_name='in_transit_quantity');
SET @sql := IF(@exist = 0, 'ALTER TABLE inventory ADD COLUMN in_transit_quantity INT NOT NULL DEFAULT 0', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 2. Transfers status check and alignment
ALTER TABLE transfers 
MODIFY COLUMN status ENUM('DRAFT', 'CREATED', 'APPROVED', 'DISPATCHED', 'IN_TRANSIT', 'DELIVERED', 'CANCELLED') NOT NULL DEFAULT 'CREATED';

-- 3. Order Reservations (Atomic online order reservation support)
CREATE TABLE IF NOT EXISTS order_reservations (
    reservation_id INT AUTO_INCREMENT PRIMARY KEY,
    order_reference VARCHAR(100) NOT NULL UNIQUE,
    warehouse_id INT NOT NULL,
    status ENUM('RESERVED', 'DISPATCHED', 'CANCELLED') NOT NULL DEFAULT 'RESERVED',
    notes VARCHAR(255) DEFAULT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (warehouse_id) REFERENCES warehouses(warehouse_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS order_reservation_items (
    item_id INT AUTO_INCREMENT PRIMARY KEY,
    reservation_id INT NOT NULL,
    product_id INT NOT NULL,
    quantity INT NOT NULL,
    dispatched_quantity INT NOT NULL DEFAULT 0,
    FOREIGN KEY (reservation_id) REFERENCES order_reservations(reservation_id) ON DELETE CASCADE,
    FOREIGN KEY (product_id) REFERENCES products(product_id),
    CONSTRAINT chk_res_item_qty CHECK (quantity > 0 AND dispatched_quantity >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 4. Physical Stock Counts and Discrepancy Audits
CREATE TABLE IF NOT EXISTS stock_counts (
    count_id INT AUTO_INCREMENT PRIMARY KEY,
    warehouse_id INT NOT NULL,
    conducted_by INT NOT NULL,
    status ENUM('IN_PROGRESS', 'COMPLETED', 'CANCELLED') NOT NULL DEFAULT 'IN_PROGRESS',
    notes VARCHAR(255) DEFAULT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMP NULL DEFAULT NULL,
    FOREIGN KEY (warehouse_id) REFERENCES warehouses(warehouse_id),
    FOREIGN KEY (conducted_by) REFERENCES users(user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS stock_count_items (
    item_id INT AUTO_INCREMENT PRIMARY KEY,
    count_id INT NOT NULL,
    product_id INT NOT NULL,
    system_quantity INT NOT NULL,
    counted_quantity INT NOT NULL,
    discrepancy INT NOT NULL,
    adjustment_transaction_id INT DEFAULT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (count_id) REFERENCES stock_counts(count_id) ON DELETE CASCADE,
    FOREIGN KEY (product_id) REFERENCES products(product_id),
    FOREIGN KEY (adjustment_transaction_id) REFERENCES stock_transactions(transaction_id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 5. API Clients for E-Commerce & POS System Service Authentication
CREATE TABLE IF NOT EXISTS api_clients (
    client_id INT AUTO_INCREMENT PRIMARY KEY,
    client_name VARCHAR(100) NOT NULL,
    client_identifier VARCHAR(100) NOT NULL UNIQUE,
    api_key_hash VARCHAR(255) NOT NULL,
    role VARCHAR(50) NOT NULL DEFAULT 'INTEGRATION_CLIENT',
    status TINYINT(1) NOT NULL DEFAULT 1,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 6. Integration Events for Idempotency and Duplicate-Event Protection
CREATE TABLE IF NOT EXISTS integration_events (
    event_id INT AUTO_INCREMENT PRIMARY KEY,
    idempotency_key VARCHAR(128) NOT NULL UNIQUE,
    source_system VARCHAR(50) NOT NULL,
    event_type VARCHAR(50) NOT NULL,
    payload TEXT,
    response_payload TEXT,
    status ENUM('PENDING', 'PROCESSED', 'FAILED') NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    processed_at TIMESTAMP NULL DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Insert a default demo API client for integrations if none exists (API key: invora_secret_demo_key_2026)
-- Hash using SHA-256 for simple API key verification
INSERT IGNORE INTO api_clients (client_id, client_name, client_identifier, api_key_hash, role, status)
VALUES (1, 'E-Commerce Storefront', 'ecommerce-main', SHA2('invora_secret_demo_key_2026', 256), 'ECOMMERCE_CLIENT', 1);

INSERT IGNORE INTO api_clients (client_id, client_name, client_identifier, api_key_hash, role, status)
VALUES (2, 'Retail POS System', 'pos-terminal-01', SHA2('invora_pos_demo_key_2026', 256), 'POS_CLIENT', 1);
