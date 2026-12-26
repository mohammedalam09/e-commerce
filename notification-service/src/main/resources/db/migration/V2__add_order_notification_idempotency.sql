ALTER TABLE notifications
  ADD COLUMN order_id BINARY(16) NULL,
  ADD UNIQUE INDEX uk_notifications_order_id (order_id);
