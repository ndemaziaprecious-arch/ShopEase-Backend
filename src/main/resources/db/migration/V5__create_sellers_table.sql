CREATE TABLE sellers (

    id UUID PRIMARY KEY,

    user_id UUID NOT NULL UNIQUE,

    business_name VARCHAR(150) NOT NULL,

    business_email VARCHAR(255) NOT NULL,

    business_phone VARCHAR(20) NOT NULL,

    business_registration_number VARCHAR(100),

    business_address TEXT NOT NULL,

    business_description TEXT,

    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',

    reviewed_by UUID,

    reviewed_at TIMESTAMPTZ,

    rejection_reason TEXT,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_seller_user
        FOREIGN KEY (user_id)
        REFERENCES users(id)
        ON DELETE CASCADE,

    CONSTRAINT fk_seller_reviewer
        FOREIGN KEY (reviewed_by)
        REFERENCES users(id),

    CONSTRAINT chk_seller_status
        CHECK (status IN (
            'PENDING',
            'APPROVED',
            'REJECTED',
            'SUSPENDED'
        ))
);

CREATE INDEX idx_sellers_status
ON sellers(status);

CREATE INDEX idx_sellers_created_at
ON sellers(created_at);