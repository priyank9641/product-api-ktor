-- V1__init.sql
CREATE TABLE products (
    id TEXT PRIMARY KEY,
    name TEXT NOT NULL,
    base_price NUMERIC(12,2) NOT NULL,
    country TEXT NOT NULL
);

CREATE TABLE product_discounts (
    id BIGSERIAL PRIMARY KEY,
    product_id TEXT NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    discount_id TEXT NOT NULL,
    percent NUMERIC(5,2) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT now(),
    CONSTRAINT uq_product_discount UNIQUE (product_id, discount_id)
);

-- initial products
INSERT INTO products (id, name, base_price, country) VALUES
('prod-1', 'Blue Shirt', 1200.00, 'Sweden'),
('prod-2', 'Red Jeans', 2200.00, 'Sweden'),
('prod-3', 'Leather Jacket', 9500.00, 'Germany'),
('prod-4', 'Bistro Table', 4500.00, 'France');
