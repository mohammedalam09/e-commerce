ALTER TABLE inventory_reservation_items
    ADD COLUMN sku VARCHAR(64),
    ADD COLUMN unit_price NUMERIC(12, 2),
    ADD COLUMN currency VARCHAR(3);
