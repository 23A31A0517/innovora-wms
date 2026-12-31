-- Migration 003: INNOVORA WMS Enterprise Modernization
-- Incremental schema enhancements. Review before execution; MySQL DDL may auto-commit.
-- Execute against inventory_warehouse after approval.

USE inventory_warehouse;

-- 1. Purchase Orders: support full enterprise lifecycle (DRAFT -> SUBMITTED -> PENDING_APPROVAL -> APPROVED -> PARTIALLY_RECEIVED -> RECEIVED / REJECTED / CANCELLED)
ALTER TABLE purchase_orders
    MODIFY COLUMN status ENUM(
        'DRAFT', 'CREATED', 'SUBMITTED', 'PENDING_APPROVAL',
        'APPROVED', 'ORDERED', 'PARTIALLY_RECEIVED', 'RECEIVED',
        'REJECTED', 'CANCELLED'
    ) NOT NULL DEFAULT 'DRAFT';

SET @col := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='inventory_warehouse' AND table_name='purchase_orders' AND column_name='po_number');
SET @sql := IF(@col = 0, 'ALTER TABLE purchase_orders ADD COLUMN po_number VARCHAR(50) NULL AFTER purchase_order_id', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='inventory_warehouse' AND table_name='purchase_orders' AND column_name='expected_date');
SET @sql := IF(@col = 0, 'ALTER TABLE purchase_orders ADD COLUMN expected_date DATE NULL', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='inventory_warehouse' AND table_name='purchase_orders' AND column_name='approved_by');
SET @sql := IF(@col = 0, 'ALTER TABLE purchase_orders ADD COLUMN approved_by INT NULL', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='inventory_warehouse' AND table_name='purchase_orders' AND column_name='approved_at');
SET @sql := IF(@col = 0, 'ALTER TABLE purchase_orders ADD COLUMN approved_at TIMESTAMP NULL DEFAULT NULL', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='inventory_warehouse' AND table_name='purchase_orders' AND column_name='rejected_reason');
SET @sql := IF(@col = 0, 'ALTER TABLE purchase_orders ADD COLUMN rejected_reason VARCHAR(255) NULL', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='inventory_warehouse' AND table_name='purchase_orders' AND column_name='notes');
SET @sql := IF(@col = 0, 'ALTER TABLE purchase_orders ADD COLUMN notes VARCHAR(255) NULL', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- Backfill po_number for existing rows where NULL
UPDATE purchase_orders SET po_number = CONCAT('PO-', LPAD(purchase_order_id, 5, '0')) WHERE po_number IS NULL OR po_number = '';

-- 2. Purchase Order Items: support partial receiving tracking
SET @col := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='inventory_warehouse' AND table_name='purchase_order_items' AND column_name='received_quantity');
SET @sql := IF(@col = 0, 'ALTER TABLE purchase_order_items ADD COLUMN received_quantity INT NOT NULL DEFAULT 0', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 3. Suppliers: support enterprise supplier profiles
SET @col := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='inventory_warehouse' AND table_name='suppliers' AND column_name='supplier_code');
SET @sql := IF(@col = 0, 'ALTER TABLE suppliers ADD COLUMN supplier_code VARCHAR(40) NULL AFTER supplier_id', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='inventory_warehouse' AND table_name='suppliers' AND column_name='contact_person');
SET @sql := IF(@col = 0, 'ALTER TABLE suppliers ADD COLUMN contact_person VARCHAR(100) NULL AFTER supplier_name', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='inventory_warehouse' AND table_name='suppliers' AND column_name='payment_terms');
SET @sql := IF(@col = 0, 'ALTER TABLE suppliers ADD COLUMN payment_terms VARCHAR(100) NULL', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='inventory_warehouse' AND table_name='suppliers' AND column_name='status');
SET @sql := IF(@col = 0, 'ALTER TABLE suppliers ADD COLUMN status TINYINT(1) NOT NULL DEFAULT 1', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='inventory_warehouse' AND table_name='suppliers' AND column_name='notes');
SET @sql := IF(@col = 0, 'ALTER TABLE suppliers ADD COLUMN notes VARCHAR(255) NULL', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

UPDATE suppliers SET supplier_code = CONCAT('SUP-', LPAD(supplier_id, 4, '0')) WHERE supplier_code IS NULL OR supplier_code = '';
-- Enforce unique supplier codes.
SET @idx := (
    SELECT COUNT(*)
    FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'suppliers'
      AND index_name = 'uq_suppliers_supplier_code'
);

SET @sql := IF(@idx = 0,
    'CREATE UNIQUE INDEX uq_suppliers_supplier_code ON suppliers (supplier_code)',
    'SELECT 1');

PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 4. Shipments: support full Inbound & Outbound workflows, expected date, assignee, notes
ALTER TABLE shipments
    MODIFY COLUMN status ENUM(
        'CREATED', 'EXPECTED', 'IN_TRANSIT', 'ARRIVED', 'RECEIVING',
        'PARTIALLY_RECEIVED', 'RECEIVED', 'PUTAWAY',
        'ORDER_ALLOCATED', 'PICKING', 'PACKING', 'READY_FOR_DISPATCH',
        'DISPATCHED', 'DELIVERED', 'CANCELLED'
    ) NOT NULL DEFAULT 'EXPECTED';

SET @col := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='inventory_warehouse' AND table_name='shipments' AND column_name='expected_date');
SET @sql := IF(@col = 0, 'ALTER TABLE shipments ADD COLUMN expected_date DATE NULL', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='inventory_warehouse' AND table_name='shipments' AND column_name='received_date');
SET @sql := IF(@col = 0, 'ALTER TABLE shipments ADD COLUMN received_date DATE NULL', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='inventory_warehouse' AND table_name='shipments' AND column_name='assigned_to');
SET @sql := IF(@col = 0, 'ALTER TABLE shipments ADD COLUMN assigned_to INT NULL', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='inventory_warehouse' AND table_name='shipments' AND column_name='carrier');
SET @sql := IF(@col = 0, 'ALTER TABLE shipments ADD COLUMN carrier VARCHAR(100) NULL', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='inventory_warehouse' AND table_name='shipments' AND column_name='notes');
SET @sql := IF(@col = 0, 'ALTER TABLE shipments ADD COLUMN notes VARCHAR(255) NULL', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 5. Audit Logs: add module, warehouse_id, severity, previous_value, new_value (append-only)
SET @col := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='inventory_warehouse' AND table_name='audit_logs' AND column_name='module');
SET @sql := IF(@col = 0, 'ALTER TABLE audit_logs ADD COLUMN module VARCHAR(50) NULL AFTER action', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='inventory_warehouse' AND table_name='audit_logs' AND column_name='warehouse_id');
SET @sql := IF(@col = 0, 'ALTER TABLE audit_logs ADD COLUMN warehouse_id INT NULL AFTER entity_id', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='inventory_warehouse' AND table_name='audit_logs' AND column_name='severity');
SET @sql := IF(@col = 0, 'ALTER TABLE audit_logs ADD COLUMN severity VARCHAR(20) NOT NULL DEFAULT ''INFO'' AFTER warehouse_id', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='inventory_warehouse' AND table_name='audit_logs' AND column_name='previous_value');
SET @sql := IF(@col = 0, 'ALTER TABLE audit_logs ADD COLUMN previous_value TEXT NULL', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='inventory_warehouse' AND table_name='audit_logs' AND column_name='new_value');
SET @sql := IF(@col = 0, 'ALTER TABLE audit_logs ADD COLUMN new_value TEXT NULL', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 6. Receiving Discrepancies table
CREATE TABLE IF NOT EXISTS receiving_discrepancies (
    discrepancy_id INT AUTO_INCREMENT PRIMARY KEY,
    shipment_id INT DEFAULT NULL,
    purchase_order_id INT DEFAULT NULL,
    warehouse_id INT NOT NULL,
    product_id INT NOT NULL,
    expected_quantity INT NOT NULL DEFAULT 0,
    received_quantity INT NOT NULL DEFAULT 0,
    damaged_quantity INT NOT NULL DEFAULT 0,
    missing_quantity INT NOT NULL DEFAULT 0,
    notes VARCHAR(255) DEFAULT NULL,
    status ENUM('OPEN', 'RESOLVED') NOT NULL DEFAULT 'OPEN',
    reported_by INT NOT NULL,
    resolved_by INT DEFAULT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    resolved_at TIMESTAMP NULL DEFAULT NULL,
    FOREIGN KEY (warehouse_id) REFERENCES warehouses(warehouse_id),
    FOREIGN KEY (product_id) REFERENCES products(product_id),
    FOREIGN KEY (reported_by) REFERENCES users(user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 7. Warehouse Staff Operational Tasks table
CREATE TABLE IF NOT EXISTS warehouse_tasks (
    task_id INT AUTO_INCREMENT PRIMARY KEY,
    task_reference VARCHAR(50) NOT NULL,
    task_type ENUM('RECEIVING', 'PUTAWAY', 'PICKING', 'PACKING', 'DISPATCH', 'STOCK_COUNT') NOT NULL,
    reference_type VARCHAR(40) DEFAULT NULL,
    reference_id INT DEFAULT NULL,
    warehouse_id INT NOT NULL,
    assigned_to INT DEFAULT NULL,
    priority ENUM('LOW', 'MEDIUM', 'HIGH', 'URGENT') NOT NULL DEFAULT 'MEDIUM',
    status ENUM('PENDING', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED') NOT NULL DEFAULT 'PENDING',
    due_date DATE DEFAULT NULL,
    notes VARCHAR(255) DEFAULT NULL,
    created_by INT DEFAULT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMP NULL DEFAULT NULL,
    FOREIGN KEY (warehouse_id) REFERENCES warehouses(warehouse_id),
    FOREIGN KEY (assigned_to) REFERENCES users(user_id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Helpful indexes for audit logs, shipments, and tasks.
-- Check index names before creation so rerunning this section is safe.

SET @idx := (
    SELECT COUNT(*) FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'audit_logs'
      AND index_name = 'idx_audit_logs_created'
);
SET @sql := IF(@idx = 0,
    'CREATE INDEX idx_audit_logs_created ON audit_logs (created_at)',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @idx := (
    SELECT COUNT(*) FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'audit_logs'
      AND index_name = 'idx_audit_logs_action'
);
SET @sql := IF(@idx = 0,
    'CREATE INDEX idx_audit_logs_action ON audit_logs (action)',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @idx := (
    SELECT COUNT(*) FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'shipments'
      AND index_name = 'idx_shipments_wh_status'
);
SET @sql := IF(@idx = 0,
    'CREATE INDEX idx_shipments_wh_status ON shipments (warehouse_id, status)',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @idx := (
    SELECT COUNT(*) FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'warehouse_tasks'
      AND index_name = 'idx_tasks_wh_status'
);
SET @sql := IF(@idx = 0,
    'CREATE INDEX idx_tasks_wh_status ON warehouse_tasks (warehouse_id, status)',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ============================================================
-- 8. Inventory putaway accounting
-- Physical quantity includes received goods.
-- Pending putaway quantity is excluded from available stock.
-- Available = quantity - reserved_quantity - putaway_pending_quantity.
-- ============================================================

SET @col := (
    SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'inventory'
      AND column_name = 'putaway_pending_quantity'
);
SET @sql := IF(
    @col = 0,
    'ALTER TABLE inventory ADD COLUMN putaway_pending_quantity INT NOT NULL DEFAULT 0 AFTER reserved_quantity',
    'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- Enforce valid inventory balances. Existing rows are preserved.
SET @constraint_count := (
    SELECT COUNT(*) FROM information_schema.table_constraints
    WHERE constraint_schema = DATABASE()
      AND table_name = 'inventory'
      AND constraint_name = 'chk_inventory_reserved_pending'
);
SET @sql := IF(
    @constraint_count = 0,
    'ALTER TABLE inventory ADD CONSTRAINT chk_inventory_reserved_pending CHECK (quantity >= 0 AND reserved_quantity >= 0 AND putaway_pending_quantity >= 0 AND reserved_quantity + putaway_pending_quantity <= quantity)',
    'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ============================================================
-- 9. Inbound shipment lines
-- PO-linked lines reference the exact purchase_order_item_id.
-- Standalone inbound lines have purchase_order_item_id = NULL.
-- ============================================================

CREATE TABLE IF NOT EXISTS shipment_items (
    shipment_item_id INT NOT NULL AUTO_INCREMENT,
    shipment_id INT NOT NULL,
    purchase_order_item_id INT DEFAULT NULL,
    product_id INT NOT NULL,
    expected_quantity INT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (shipment_item_id),
    UNIQUE KEY uq_shipment_po_line (shipment_id, purchase_order_item_id),
    KEY idx_shipment_items_product (product_id),
    KEY idx_shipment_items_po_line (purchase_order_item_id),
    CONSTRAINT fk_shipment_items_shipment
        FOREIGN KEY (shipment_id) REFERENCES shipments(shipment_id),
    CONSTRAINT fk_shipment_items_po_line
        FOREIGN KEY (purchase_order_item_id)
        REFERENCES purchase_order_items(purchase_order_item_id),
    CONSTRAINT fk_shipment_items_product
        FOREIGN KEY (product_id) REFERENCES products(product_id),
    CONSTRAINT chk_shipment_items_expected
        CHECK (expected_quantity > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ============================================================
-- 10. Immutable shipment-item inspection history
-- Every inspection records good, damaged, and missing quantities.
-- Application transaction must lock the shipment item and ensure
-- cumulative inspected quantity never exceeds expected_quantity.
-- ============================================================

CREATE TABLE IF NOT EXISTS shipment_item_inspections (
    inspection_id INT NOT NULL AUTO_INCREMENT,
    shipment_item_id INT NOT NULL,
    good_quantity INT NOT NULL DEFAULT 0,
    damaged_quantity INT NOT NULL DEFAULT 0,
    missing_quantity INT NOT NULL DEFAULT 0,
    notes VARCHAR(255) DEFAULT NULL,
    inspected_by INT NOT NULL,
    inspected_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (inspection_id),
    UNIQUE KEY uq_inspection_per_shipment_item (shipment_item_id),
    KEY idx_inspections_inspected_by (inspected_by),
    CONSTRAINT fk_inspections_shipment_item
        FOREIGN KEY (shipment_item_id)
        REFERENCES shipment_items(shipment_item_id),
    CONSTRAINT fk_inspections_user
        FOREIGN KEY (inspected_by) REFERENCES users(user_id),
    CONSTRAINT chk_inspections_quantities
        CHECK (
            good_quantity >= 0
            AND damaged_quantity >= 0
            AND missing_quantity >= 0
            AND good_quantity + damaged_quantity + missing_quantity > 0
        )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ============================================================
-- 11. Link discrepancies to exact shipment item, PO line,
-- and inspection event. Nullable PO references support
-- standalone inbound shipments.
-- ============================================================

SET @col := (
    SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'receiving_discrepancies'
      AND column_name = 'shipment_item_id'
);
SET @sql := IF(
    @col = 0,
    'ALTER TABLE receiving_discrepancies ADD COLUMN shipment_item_id INT NULL AFTER shipment_id',
    'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col := (
    SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'receiving_discrepancies'
      AND column_name = 'purchase_order_item_id'
);
SET @sql := IF(
    @col = 0,
    'ALTER TABLE receiving_discrepancies ADD COLUMN purchase_order_item_id INT NULL AFTER purchase_order_id',
    'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col := (
    SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'receiving_discrepancies'
      AND column_name = 'inspection_id'
);
SET @sql := IF(
    @col = 0,
    'ALTER TABLE receiving_discrepancies ADD COLUMN inspection_id INT NULL AFTER shipment_item_id',
    'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @idx := (
    SELECT COUNT(*) FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'receiving_discrepancies'
      AND index_name = 'uq_discrepancy_inspection'
);
SET @sql := IF(
    @idx = 0,
    'CREATE UNIQUE INDEX uq_discrepancy_inspection ON receiving_discrepancies (inspection_id)',
    'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @constraint_count := (
    SELECT COUNT(*) FROM information_schema.table_constraints
    WHERE constraint_schema = DATABASE()
      AND table_name = 'receiving_discrepancies'
      AND constraint_name = 'fk_discrepancy_shipment_item'
);
SET @sql := IF(
    @constraint_count = 0,
    'ALTER TABLE receiving_discrepancies ADD CONSTRAINT fk_discrepancy_shipment_item FOREIGN KEY (shipment_item_id) REFERENCES shipment_items(shipment_item_id)',
    'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @constraint_count := (
    SELECT COUNT(*) FROM information_schema.table_constraints
    WHERE constraint_schema = DATABASE()
      AND table_name = 'receiving_discrepancies'
      AND constraint_name = 'fk_discrepancy_po_line'
);
SET @sql := IF(
    @constraint_count = 0,
    'ALTER TABLE receiving_discrepancies ADD CONSTRAINT fk_discrepancy_po_line FOREIGN KEY (purchase_order_item_id) REFERENCES purchase_order_items(purchase_order_item_id)',
    'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @constraint_count := (
    SELECT COUNT(*) FROM information_schema.table_constraints
    WHERE constraint_schema = DATABASE()
      AND table_name = 'receiving_discrepancies'
      AND constraint_name = 'fk_discrepancy_inspection'
);
SET @sql := IF(
    @constraint_count = 0,
    'ALTER TABLE receiving_discrepancies ADD CONSTRAINT fk_discrepancy_inspection FOREIGN KEY (inspection_id) REFERENCES shipment_item_inspections(inspection_id)',
    'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ============================================================
-- 12. Receiving and putaway indexes
-- ============================================================


SET @idx := (
    SELECT COUNT(*) FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'shipment_item_inspections'
      AND index_name = 'idx_inspections_item_date'
);
SET @sql := IF(
    @idx = 0,
    'CREATE INDEX idx_inspections_item_date ON shipment_item_inspections (shipment_item_id, inspected_at)',
    'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

