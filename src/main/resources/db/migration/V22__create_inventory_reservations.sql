CREATE TABLE inventory_reservations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id UUID NOT NULL REFERENCES customer_orders(id) ON DELETE CASCADE,
    product_id UUID NOT NULL REFERENCES products(id) ON DELETE RESTRICT,
    quantity INTEGER NOT NULL,
    status VARCHAR(15) NOT NULL DEFAULT 'RESERVED',
    reserved_until TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_inventory_reservation_qty CHECK (quantity > 0),
    CONSTRAINT chk_inventory_reservation_status CHECK (status IN ('RESERVED','COMMITTED','RELEASED'))
);
CREATE INDEX idx_inventory_reservation_order ON inventory_reservations(order_id);
CREATE INDEX idx_inventory_reservation_expiry ON inventory_reservations(status, reserved_until);
