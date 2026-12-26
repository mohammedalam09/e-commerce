ALTER TABLE payments
  ADD COLUMN currency VARCHAR(3) NOT NULL DEFAULT 'USD',
  ADD COLUMN saga_order_id BINARY(16) NULL,
  ADD UNIQUE INDEX uk_payments_saga_order_id (saga_order_id);
