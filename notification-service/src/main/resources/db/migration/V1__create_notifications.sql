CREATE TABLE notifications (
  id BINARY(16) PRIMARY KEY,
  customer_id BINARY(16) NOT NULL,
  event_type VARCHAR(100) NOT NULL,
  channel VARCHAR(20) NOT NULL,
  recipient VARCHAR(254) NOT NULL,
  subject VARCHAR(200),
  message VARCHAR(4000) NOT NULL,
  status VARCHAR(20) NOT NULL,
  retry_count INTEGER NOT NULL,
  created_at TIMESTAMP(6) NOT NULL,
  sent_at TIMESTAMP(6),
  INDEX idx_notifications_customer_created (customer_id, created_at)
);
