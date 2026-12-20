-- Sample products, loaded only by profiles that add classpath:db/seed to spring.flyway.locations (local, dev).
-- Flyway re-runs this script when its content changes; ON CONFLICT on fixed ids keeps it idempotent.
INSERT INTO product (id, brand, model, price, product_type, year) VALUES
(1, 'Apple', 'MacBook Pro 14', 1999.00, 'LAPTOP', 2025),
(2, 'Dell', 'XPS 13', 1299.99, 'LAPTOP', 2024),
(3, 'Lenovo', 'ThinkPad X1 Carbon', 1649.00, 'LAPTOP', 2025),
(4, 'ASUS', 'ZenBook 14', 999.00, 'LAPTOP', 2024),
(5, 'Apple', 'iPhone 17', 899.00, 'SMARTPHONE', 2025),
(6, 'Samsung', 'Galaxy S25', 849.99, 'SMARTPHONE', 2025),
(7, 'Google', 'Pixel 10', 799.00, 'SMARTPHONE', 2025),
(8, 'Apple', 'iPad Air', 599.00, 'TABLET', 2025),
(9, 'Samsung', 'Galaxy Tab S10', 749.99, 'TABLET', 2024),
(10, 'Lenovo', 'Tab P12', 349.00, 'TABLET', 2023)
ON CONFLICT (id) DO NOTHING;

-- Explicit ids do not advance the identity sequence: move it past them so new products get free ids.
SELECT setval(pg_get_serial_sequence('product', 'id'), (SELECT MAX(id) FROM product));
