CREATE TABLE order_payments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id UUID NOT NULL REFERENCES customer_orders(id) ON DELETE RESTRICT,
    method VARCHAR(20) NOT NULL,
    amount_xaf NUMERIC(14,0) NOT NULL,
    phone_number VARCHAR(20) NOT NULL,
    idempotency_key VARCHAR(100) NOT NULL UNIQUE,
    transaction_reference VARCHAR(150) NOT NULL UNIQUE,
    provider_reference VARCHAR(150),
    status VARCHAR(20) NOT NULL DEFAULT 'INITIATED',
    failure_reason VARCHAR(1000),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMPTZ,
    CONSTRAINT uq_order_payment_order UNIQUE(order_id),
    CONSTRAINT chk_order_payment_method CHECK (method = 'MTN_MOMO'),
    CONSTRAINT chk_order_payment_amount CHECK (amount_xaf > 0),
    CONSTRAINT chk_order_payment_status CHECK (status IN ('INITIATED','PENDING','SUCCESSFUL','FAILED','CANCELLED'))
);
CREATE INDEX idx_order_payment_status ON order_payments(status, created_at);
