CREATE TABLE payments (
  id BINARY(16) PRIMARY KEY,
  order_id BINARY(16) NOT NULL,
  customer_id BINARY(16) NOT NULL,
  amount DECIMAL(12,2) NOT NULL,
  payment_method VARCHAR(30) NOT NULL,
  status VARCHAR(30) NOT NULL,
  idempotency_key VARCHAR(128),
  created_at TIMESTAMP(6) NOT NULL,
  updated_at TIMESTAMP(6) NOT NULL,
  CONSTRAINT uk_payment_customer_idempotency UNIQUE (customer_id, idempotency_key),
  INDEX idx_payments_customer_created (customer_id, created_at)
);
