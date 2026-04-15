-- =============================================================
--  FEFO FOOD WASTE MANAGER — seed.sql
--  Run AFTER schema.sql.  Populates every table with enough
--  realistic test data to exercise all features:
--    • 2 outlets, 3 suppliers, 5 items, 10 batches
--    • 2 batches expire within the next 48 hours  ← alert trigger
--    • Some batches are partially consumed already
--    • Sample consumption_logs and a manager user per outlet
--
--  NOTE: The expiry dates for the "near-expiry" batches use
--  DATE_ADD(CURDATE(), INTERVAL N HOUR) so they stay correct
--  no matter when you run the seed script.
-- =============================================================

-- ── 1. OUTLETS ──────────────────────────────────────────────
-- Two kitchen outlets operated by the same owner.
INSERT INTO outlets (name, location) VALUES
    ('Main Street Kitchen',  'Mumbai – Bandra West'),   -- outlet_id = 1
    ('Harbour View Bistro',  'Mumbai – Colaba');         -- outlet_id = 2

-- ── 2. SUPPLIERS ────────────────────────────────────────────
INSERT INTO suppliers (name, contact) VALUES
    ('FreshFarm Pvt Ltd',   '9820011111'),   -- supplier_id = 1  (produce)
    ('DairyBest Co.',       '9820022222'),   -- supplier_id = 2  (dairy)
    ('Ocean Catch Ltd.',    '9820033333');   -- supplier_id = 3  (seafood)

-- ── 3. ITEMS ────────────────────────────────────────────────
-- All 5 items belong to outlet 1 for simplicity; outlet 2 can
-- be added in later phases.
INSERT INTO items (name, unit, outlet_id) VALUES
    ('Chicken Breast',  'kg',     1),   -- item_id = 1
    ('Whole Milk',      'litre',  1),   -- item_id = 2
    ('Fresh Salmon',    'kg',     1),   -- item_id = 3
    ('Roma Tomatoes',   'kg',     1),   -- item_id = 4
    ('Heavy Cream',     'litre',  1);   -- item_id = 5

-- ── 4. BATCHES ──────────────────────────────────────────────
-- Dates are set relative to today so the seed is always valid.
-- Two batches (batch_id 3 and 7) are intentionally set to
-- expire within 36 hours to trigger the 48-hour alert panel.

INSERT INTO batches
    (item_id, supplier_id, quantity_purchased, quantity_remaining,
     purchase_date,               expiry_date,                              cost_per_unit)
VALUES
-- Chicken Breast — two batches; older one is almost empty
    (1, 1,  20.00,  2.50,  DATE_SUB(CURDATE(), INTERVAL 5 DAY),  DATE_ADD(CURDATE(), INTERVAL 4  DAY),  320.00),  -- batch 1 (mostly used)
    (1, 1,  25.00, 25.00,  DATE_SUB(CURDATE(), INTERVAL 1 DAY),  DATE_ADD(CURDATE(), INTERVAL 9  DAY),  315.00),  -- batch 2 (fresh)

-- ⚠️ Whole Milk — expires in ~36 hours  → should appear in alert
    (2, 2,  10.00,  4.00,  DATE_SUB(CURDATE(), INTERVAL 6 DAY),  DATE_ADD(CURDATE(), INTERVAL 36 HOUR), 60.00),   -- batch 3 ← ALERT

-- Fresh Salmon — two batches; newer batch not yet started
    (3, 3,  15.00,  5.00,  DATE_SUB(CURDATE(), INTERVAL 3 DAY),  DATE_ADD(CURDATE(), INTERVAL 3  DAY),  850.00),  -- batch 4
    (3, 3,  12.00, 12.00,  CURDATE(),                             DATE_ADD(CURDATE(), INTERVAL 7  DAY),  830.00),  -- batch 5

-- Roma Tomatoes — two batches
    (4, 1,  30.00, 30.00,  DATE_SUB(CURDATE(), INTERVAL 2 DAY),  DATE_ADD(CURDATE(), INTERVAL 5  DAY),  40.00),   -- batch 6
-- ⚠️ second tomato batch expires in ~20 hours  → should appear in alert
    (4, 1,   8.00,  8.00,  DATE_SUB(CURDATE(), INTERVAL 4 DAY),  DATE_ADD(CURDATE(), INTERVAL 20 HOUR), 38.00),   -- batch 7 ← ALERT

-- Heavy Cream — three batches to test multi-batch FEFO deduction
    (5, 2,   6.00,  0.00,  DATE_SUB(CURDATE(), INTERVAL 8 DAY),  DATE_SUB(CURDATE(), INTERVAL 2  DAY),  150.00),  -- batch 8  (fully used / expired)
    (5, 2,   6.00,  1.50,  DATE_SUB(CURDATE(), INTERVAL 4 DAY),  DATE_ADD(CURDATE(), INTERVAL 6  DAY),  148.00),  -- batch 9  (partially used)
    (5, 2,   8.00,  8.00,  DATE_SUB(CURDATE(), INTERVAL 1 DAY),  DATE_ADD(CURDATE(), INTERVAL 12 DAY),  145.00);  -- batch 10 (full)

-- ── 5. CONSUMPTION_LOGS ─────────────────────────────────────
-- A few historical log entries so reports are not empty.
INSERT INTO consumption_logs (item_id, batch_id, quantity_used, log_date, log_type) VALUES
    (1, 1,  5.00,  DATE_SUB(CURDATE(), INTERVAL 3 DAY), 'billed'),   -- chicken used on day-3
    (1, 1, 10.00,  DATE_SUB(CURDATE(), INTERVAL 2 DAY), 'billed'),   -- chicken used on day-2
    (1, 1,  2.50,  DATE_SUB(CURDATE(), INTERVAL 1 DAY), 'billed'),   -- chicken used on day-1  (batch 1 now at 2.5)
    (2, 3,  6.00,  DATE_SUB(CURDATE(), INTERVAL 5 DAY), 'billed'),   -- milk used (batch 3 now at 4.0)
    (5, 8,  6.00,  DATE_SUB(CURDATE(), INTERVAL 7 DAY), 'billed'),   -- cream fully consumed (batch 8 → 0)
    (5, 9,  4.50,  DATE_SUB(CURDATE(), INTERVAL 3 DAY), 'billed');   -- cream partially consumed (batch 9 → 1.5)

-- ── 6. USERS ────────────────────────────────────────────────
-- Passwords below are BCrypt hashes of the plain-text shown
-- in the comment.  Never store plain-text passwords.
--   manager1 plain-text password: "pass1234"
--   manager2 plain-text password: "pass1234"
--   owner1   plain-text password: "owner5678"
INSERT INTO users (username, password, role, outlet_id) VALUES
    ('manager1',
     '$2a$10$VmCOH4qD1Jfx7yVsGqD8OuGM6fCOOlONMx7bxoB.V7RPhJrYAkHi',
     'manager', 1),

    ('manager2',
     '$2a$10$VmCOH4qD1Jfx7yVsGqD8OuGM6fCOOlONMx7bxoB.V7RPhJrYAkHi',
     'manager', 2),

    ('owner1',
     '$2a$10$0QoTHD7YXkWRMWvXJMOhqODvqw4bGJaRPPIlVoZ5G/gBCvlgzTXoS',
     'owner',   1);  -- owner is anchored to outlet 1 for this demo
