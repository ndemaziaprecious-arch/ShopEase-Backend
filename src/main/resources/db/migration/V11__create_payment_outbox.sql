CREATE TABLE payment_outbox (

    id UUID PRIMARY KEY,

    payment_id UUID NOT NULL UNIQUE,

    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',

    attempts INTEGER NOT NULL DEFAULT 0,

    next_attempt_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    locked_at TIMESTAMPTZ,

    last_error TEXT,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_payment_outbox_payment
        FOREIGN KEY (payment_id)
        REFERENCES payment_transactions(id)
        ON DELETE CASCADE,

    CONSTRAINT chk_payment_outbox_status
        CHECK (
            status IN (
                'PENDING',
                'PROCESSING',
                'COMPLETED',
                'FAILED'
            )
        ),

    CONSTRAINT chk_payment_outbox_attempts
        CHECK (attempts >= 0)
);

CREATE INDEX idx_payment_outbox_pending
ON payment_outbox(status, next_attempt_at);

CREATE INDEX idx_payment_outbox_locked
ON payment_outbox(status, locked_at);