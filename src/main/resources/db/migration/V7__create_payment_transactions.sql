CREATE TABLE payment_transactions (
    id UUID PRIMARY KEY,

    subscription_id UUID NOT NULL,

    payment_method VARCHAR(30) NOT NULL,

    amount_xaf BIGINT NOT NULL,

    phone_number VARCHAR(20) NOT NULL,

    status VARCHAR(30) NOT NULL DEFAULT 'INITIATED',

    transaction_reference VARCHAR(150) NOT NULL UNIQUE,

    provider_reference VARCHAR(150),

    failure_reason TEXT,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    completed_at TIMESTAMPTZ,

    CONSTRAINT fk_payment_subscription
        FOREIGN KEY (subscription_id)
        REFERENCES seller_subscriptions(id),

    CONSTRAINT chk_payment_method
        CHECK (payment_method IN ('MTN_MOMO', 'ORANGE_MONEY')),

    CONSTRAINT chk_payment_status
        CHECK (status IN (
            'INITIATED',
            'PENDING',
            'SUCCESSFUL',
            'FAILED',
            'CANCELLED'
        )),

    CONSTRAINT chk_payment_amount
        CHECK (amount_xaf > 0)
);

CREATE INDEX idx_payment_subscription
    ON payment_transactions(subscription_id);

CREATE INDEX idx_payment_status
    ON payment_transactions(status);