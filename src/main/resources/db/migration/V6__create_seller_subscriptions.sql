CREATE TABLE seller_subscription_plans (
    id UUID PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    code VARCHAR(50) NOT NULL UNIQUE,
    description TEXT,
    price_xaf BIGINT NOT NULL,
    product_limit INTEGER,
    duration_days INTEGER NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_plan_price CHECK (price_xaf >= 0),
    CONSTRAINT chk_plan_duration CHECK (duration_days > 0),
    CONSTRAINT chk_plan_product_limit CHECK (
        product_limit IS NULL OR product_limit > 0
    )
);

CREATE TABLE seller_subscriptions (
    id UUID PRIMARY KEY,
    seller_id UUID NOT NULL,
    plan_id UUID NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING_PAYMENT',
    started_at TIMESTAMPTZ,
    expires_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_subscription_seller
        FOREIGN KEY (seller_id) REFERENCES sellers(id),

    CONSTRAINT fk_subscription_plan
        FOREIGN KEY (plan_id) REFERENCES seller_subscription_plans(id),

    CONSTRAINT chk_subscription_status CHECK (
        status IN (
            'PENDING_PAYMENT',
            'ACTIVE',
            'EXPIRED',
            'CANCELLED'
        )
    )
);

CREATE INDEX idx_seller_subscriptions_seller
    ON seller_subscriptions(seller_id);

CREATE INDEX idx_seller_subscriptions_status
    ON seller_subscriptions(status);

CREATE INDEX idx_seller_subscriptions_expiry
    ON seller_subscriptions(expires_at);