CREATE TABLE shipments (
  id BINARY(16) PRIMARY KEY,
  order_id BINARY(16) NOT NULL UNIQUE,
  customer_id BINARY(16) NOT NULL,
  recipient_name VARCHAR(120) NOT NULL,
  phone_number VARCHAR(32) NOT NULL,
  address_line1 VARCHAR(255) NOT NULL,
  city VARCHAR(120) NOT NULL,
  state VARCHAR(120) NOT NULL,
  country VARCHAR(120) NOT NULL,
  postal_code VARCHAR(24) NOT NULL,
  tracking_number VARCHAR(128),
  status VARCHAR(30) NOT NULL,
  created_at TIMESTAMP(6) NOT NULL,
  updated_at TIMESTAMP(6) NOT NULL,
  INDEX idx_shipments_customer_created (customer_id, created_at)
);
