-- Identifies one checkout attempt: the same request sent twice cannot create two orders.
-- Old orders keep NULL, which the unique index allows any number of times.
ALTER TABLE orders ADD COLUMN request_id UUID;
CREATE UNIQUE INDEX uq_orders_user_request ON orders (user_id, request_id);
