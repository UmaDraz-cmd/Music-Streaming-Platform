-- Default roles and paid plans.
INSERT INTO roles (name) VALUES
    ('ROLE_USER'),
    ('ROLE_ADMIN')
ON CONFLICT (name) DO NOTHING;

INSERT INTO plans (code, name, price_cents, display_order, active) VALUES
    ('PREMIUM', 'Premium', 99900, 1, TRUE),
    ('FAMILY',  'Family', 149900, 2, TRUE)
ON CONFLICT (code) DO NOTHING;
