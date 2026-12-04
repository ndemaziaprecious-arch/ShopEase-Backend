CREATE TABLE product_reviews (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id UUID NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    customer_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    order_id UUID NOT NULL REFERENCES customer_orders(id) ON DELETE RESTRICT,
    rating SMALLINT NOT NULL,
    title VARCHAR(120),
    comment VARCHAR(2000),
    status VARCHAR(15) NOT NULL DEFAULT 'PENDING',
    admin_note VARCHAR(1000),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_review_customer_product UNIQUE(customer_id, product_id),
    CONSTRAINT chk_review_rating CHECK (rating BETWEEN 1 AND 5),
    CONSTRAINT chk_review_status CHECK (status IN ('PENDING','APPROVED','REJECTED'))
);
CREATE INDEX idx_reviews_product_status ON product_reviews(product_id, status, created_at DESC);
