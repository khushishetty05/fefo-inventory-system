-- =============================================================
--  FEFO FOOD WASTE MANAGER — schema.sql
--  Run this file first to create the database structure.
--  All foreign keys enforce referential integrity so orphan
--  records can never exist.
-- =============================================================

-- Drop tables in reverse dependency order so FK constraints
-- don't block the drops during re-runs.
DROP TABLE IF EXISTS consumption_logs;
DROP TABLE IF EXISTS batches;
DROP TABLE IF EXISTS items;
DROP TABLE IF EXISTS users;
DROP TABLE IF EXISTS suppliers;
DROP TABLE IF EXISTS outlets;

-- -------------------------------------------------------------
-- 1. outlets
--    Represents a physical kitchen / restaurant location.
--    Every item and user belongs to exactly one outlet.
-- -------------------------------------------------------------
CREATE TABLE outlets (
    outlet_id  INT          AUTO_INCREMENT PRIMARY KEY,
    name       VARCHAR(100) NOT NULL,
    location   VARCHAR(100) NOT NULL
);

-- -------------------------------------------------------------
-- 2. suppliers
--    Companies or vendors who supply ingredient batches.
--    A supplier is shared across outlets (no outlet_id here).
-- -------------------------------------------------------------
CREATE TABLE suppliers (
    supplier_id INT          AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    contact     VARCHAR(15)  NOT NULL   -- phone number
);

-- -------------------------------------------------------------
-- 3. items  (ingredients / products tracked by the kitchen)
--    Each item belongs to one outlet and is measured in a
--    specific unit (kg, litre, piece, etc.).
-- -------------------------------------------------------------
CREATE TABLE items (
    item_id   INT          AUTO_INCREMENT PRIMARY KEY,
    name      VARCHAR(100) NOT NULL,
    unit      VARCHAR(20)  NOT NULL,       -- e.g. "kg", "litre", "piece"
    outlet_id INT          NOT NULL,
    FOREIGN KEY (outlet_id) REFERENCES outlets(outlet_id)
);

-- -------------------------------------------------------------
-- 4. batches  (one row per purchase / delivery)
--    FEFO logic reads this table ordered by expiry_date ASC
--    so the soonest-to-expire batch is consumed first.
--    quantity_remaining starts equal to quantity_purchased and
--    decreases with each consumption event.
-- -------------------------------------------------------------
CREATE TABLE batches (
    batch_id            INT            AUTO_INCREMENT PRIMARY KEY,
    item_id             INT            NOT NULL,
    supplier_id         INT            NOT NULL,
    quantity_purchased  DECIMAL(10,2)  NOT NULL,   -- original delivery qty
    quantity_remaining  DECIMAL(10,2)  NOT NULL,   -- decreases over time
    purchase_date       DATE           NOT NULL,
    expiry_date         DATE           NOT NULL,   -- FEFO key field
    cost_per_unit       DECIMAL(10,2)  NOT NULL,
    FOREIGN KEY (item_id)    REFERENCES items(item_id),
    FOREIGN KEY (supplier_id) REFERENCES suppliers(supplier_id)
);

-- -------------------------------------------------------------
-- 5. consumption_logs
--    Every time the FEFO algorithm deducts from a batch it
--    writes one row here. A single POST /api/consume call may
--    produce MULTIPLE rows if it spans several batches.
--    log_type distinguishes normal usage ('billed') from
--    deliberate waste disposal ('wastage').
-- -------------------------------------------------------------
CREATE TABLE consumption_logs (
    log_id        INT            AUTO_INCREMENT PRIMARY KEY,
    item_id       INT            NOT NULL,
    batch_id      INT            NOT NULL,   -- which batch was consumed
    quantity_used DECIMAL(10,2)  NOT NULL,
    log_date      DATE           NOT NULL,
    log_type      ENUM('billed','wastage') NOT NULL,
    FOREIGN KEY (item_id)  REFERENCES items(item_id),
    FOREIGN KEY (batch_id) REFERENCES batches(batch_id)
);

-- -------------------------------------------------------------
-- 6. users
--    Simple role-based access: 'owner' sees all reports,
--    'manager' can log usage and view alerts for their outlet.
--    Passwords must be stored as BCrypt hashes (never plain text).
-- -------------------------------------------------------------
CREATE TABLE users (
    user_id   INT          AUTO_INCREMENT PRIMARY KEY,
    username  VARCHAR(50)  NOT NULL UNIQUE,
    password  VARCHAR(255) NOT NULL,   -- BCrypt hash
    role      ENUM('owner','manager') NOT NULL,
    outlet_id INT          NOT NULL,
    FOREIGN KEY (outlet_id) REFERENCES outlets(outlet_id)
);
