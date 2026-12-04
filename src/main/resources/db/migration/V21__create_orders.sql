CREATE TABLE customer_orders (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_number VARCHAR(40) NOT NULL UNIQUE,
    customer_id UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    status VARCHAR(30) NOT NULL,
    payment_method VARCHAR(20) NOT NULL,
    subtotal_xaf NUMERIC(14,0) NOT NULL,
    shipping_fee_xaf NUMERIC(14,0) NOT NULL DEFAULT 0,
    total_xaf NUMERIC(14,0) NOT NULL,
    recipient_name VARCHAR(150) NOT NULL,
    recipient_phone VARCHAR(20) NOT NULL,
    address_line1 VARCHAR(250) NOT NULL,
    address_line2 VARCHAR(250),
    city VARCHAR(100) NOT NULL,
    region VARCHAR(100) NOT NULL,
    country VARCHAR(100) NOT NULL DEFAULT 'Cameroon',
    delivery_note VARCHAR(1000),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_order_amounts CHECK (subtotal_xaf >= 0 AND shipping_fee_xaf >= 0 AND total_xaf = subtotal_xaf + shipping_fee_xaf),
    CONSTRAINT chk_order_status CHECK (status IN ('PENDING_PAYMENT','CONFIRMED','PROCESSING','SHIPPED','DELIVERED','CANCELLED','RETURN_REQUESTED','REFUNDED')),
    CONSTRAINT chk_order_payment_method CHECK (payment_method IN ('CASH_ON_DELIVERY','MTN_MOMO'))
);
CREATE INDEX idx_orders_customer_created ON customer_orders(customer_id, created_at DESC);
CREATE INDEX idx_orders_status_created ON customer_orders(status, created_at DESC);

CREATE TABLE customer_order_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id UUID NOT NULL REFERENCES customer_orders(id) ON DELETE CASCADE,
    product_id UUID REFERENCES products(id) ON DELETE SET NULL,
    seller_id UUID REFERENCES sellers(id) ON DELETE SET NULL,
    product_name VARCHAR(200) NOT NULL,
    product_sku VARCHAR(100) NOT NULL,
    unit_price_xaf NUMERIC(12,0) NOT NULL,
    quantity INTEGER NOT NULL,
    line_total_xaf NUMERIC(14,0) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_order_item_price CHECK (unit_price_xaf > 0),
    CONSTRAINT chk_order_item_quantity CHECK (quantity BETWEEN 1 AND 99),
    CONSTRAINT chk_order_item_total CHECK (line_total_xaf = unit_price_xaf * quantity)
);
CREATE INDEX idx_order_items_order ON customer_order_items(order_id);
CREATE INDEX idx_order_items_seller ON customer_order_items(seller_id);
CREATE INDEX idx_order_items_product ON customer_order_items(product_id);

CREATE TABLE order_status_history (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id UUID NOT NULL REFERENCES customer_orders(id) ON DELETE CASCADE,
    previous_status VARCHAR(30),
    new_status VARCHAR(30) NOT NULL,
    note VARCHAR(1000),
    changed_by UUID REFERENCES users(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_order_history_order ON order_status_history(order_id, created_at);

CREATE TABLE seller_order_fulfillments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id UUID NOT NULL REFERENCES customer_orders(id) ON DELETE CASCADE,
    seller_id UUID NOT NULL REFERENCES sellers(id) ON DELETE RESTRICT,
    status VARCHAR(20) NOT NULL DEFAULT 'NEW',
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_order_seller_fulfillment UNIQUE(order_id, seller_id),
    CONSTRAINT chk_fulfillment_status CHECK (status IN ('NEW','PROCESSING','READY_FOR_PICKUP','COMPLETED'))
);
CREATE INDEX idx_fulfillment_seller_status ON seller_order_fulfillments(seller_id, status);
