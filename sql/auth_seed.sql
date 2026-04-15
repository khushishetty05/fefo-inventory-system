-- =============================================================
--  auth_seed.sql — Insert the default admin user
--
--  Run AFTER schema.sql and seed.sql.
--  The password hash below is for: admin123
--  Generated with BCrypt (cost factor 10).
--
--  Usage:
--    mysql -u root -p fefo_db < sql/auth_seed.sql
-- =============================================================

-- Delete any existing admin user to make this script re-runnable
DELETE FROM users WHERE username = 'admin';

-- Insert the admin user with a BCrypt-hashed password.
-- Plain-text password: admin123
-- The $2a$10$ prefix means BCrypt with cost factor 10.
INSERT INTO users (username, password, role, outlet_id)
VALUES (
    'admin',
    '$2a$10$BeJEQ8cDHIjtGVFeZUimjedU2ltmWOyUWbrLeI83BWU5k5z2FK4r6',
    'owner',
    1
);

-- Verify the insert
SELECT user_id, username, role, outlet_id FROM users;
