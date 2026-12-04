CREATE TABLE payment_webhook_events (
    id UUID PRIMARY KEY,

    provider VARCHAR(30) NOT NULL,

    provider_event_id VARCHAR(150) NOT NULL,

    transaction_reference VARCHAR(150),

    processing_status VARCHAR(20) NOT NULL DEFAULT 'RECEIVED',

    received_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    processed_at TIMESTAMPTZ,

    failure_reason TEXT,

    CONSTRAINT uk_provider_event
        UNIQUE (provider, provider_event_id),

    CONSTRAINT chk_webhook_provider
        CHECK (provider IN ('MTN_MOMO', 'ORANGE_MONEY')),

    CONSTRAINT chk_webhook_status
        CHECK (processing_status IN (
            'RECEIVED',
            'PROCESSING',
            'PROCESSED',
            'FAILED'
        ))
);

CREATE INDEX idx_webhook_transaction
    ON payment_webhook_events(transaction_reference);

CREATE INDEX idx_webhook_status
    ON payment_webhook_events(processing_status);