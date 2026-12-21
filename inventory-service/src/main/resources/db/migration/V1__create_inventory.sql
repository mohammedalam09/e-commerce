CREATE TABLE inventory_products (
    id UUID PRIMARY KEY,
    sku VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(200) NOT NULL,
    description VARCHAR(2000),
    brand VARCHAR(120),
    color VARCHAR(80),
    size VARCHAR(80),
    price NUMERIC(12, 2) NOT NULL CHECK (price > 0),
    currency VARCHAR(3) NOT NULL,
    available_quantity INTEGER NOT NULL CHECK (available_quantity >= 0),
    reserved_quantity INTEGER NOT NULL CHECK (reserved_quantity >= 0),
    active BOOLEAN NOT NULL,
    version BIGINT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_inventory_products_name ON inventory_products(name);

CREATE TABLE inventory_adjustments (
    id UUID PRIMARY KEY,
    product_id UUID NOT NULL REFERENCES inventory_products(id),
    quantity_delta INTEGER NOT NULL,
    reason VARCHAR(500) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_inventory_adjustments_product_created
    ON inventory_adjustments(product_id, created_at DESC);

CREATE TABLE inventory_reservations (
    order_id UUID PRIMARY KEY,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE inventory_reservation_items (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL REFERENCES inventory_reservations(order_id),
    product_id UUID NOT NULL REFERENCES inventory_products(id),
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    CONSTRAINT uq_reservation_product UNIQUE (order_id, product_id)
);

CREATE INDEX idx_inventory_reservation_items_order_id
    ON inventory_reservation_items(order_id);
