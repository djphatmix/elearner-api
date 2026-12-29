-- Platform super admin: belongs to no account and manages school accounts.
-- password is a BCrypt hash of the initial password; change it after first login.
INSERT INTO profile (account_id, first_name, last_name, contact_number, email_address, password, role, status, created_at, updated_at)
VALUES (
    NULL,
    'Tumelo',
    'Matsinyane',
    NULL,
    'tumelo.matsinyane@gmail.com',
    '$2y$10$CMIMP5vudEvoRZrh8nIiC.EAEbwz5Yb4gEQKiowcQ78gQGc3yAzky',
    'SUPER_ADMIN',
    'ACTIVE',
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
);
