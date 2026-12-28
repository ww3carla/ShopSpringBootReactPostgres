-- Last line of defence: the database itself refuses invalid stock and quantities.
-- NOT VALID checks only new writes, so old bad rows do not block the application from starting.
ALTER TABLE products ADD CONSTRAINT chk_products_stock CHECK (stock >= 0) NOT VALID;
ALTER TABLE order_items ADD CONSTRAINT chk_order_items_quantity CHECK (quantity > 0) NOT VALID;

-- Used by the order history
CREATE INDEX idx_orders_user_id ON orders (user_id);
CREATE INDEX idx_order_items_order_id ON order_items (order_id);
