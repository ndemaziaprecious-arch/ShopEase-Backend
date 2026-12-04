CREATE TABLE product_images (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    product_id UUID NOT NULL,

    image_url VARCHAR(1000) NOT NULL,

    public_id VARCHAR(255) NOT NULL,

    display_order INTEGER NOT NULL DEFAULT 0,

    is_primary BOOLEAN NOT NULL DEFAULT FALSE,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_product_images_product
        FOREIGN KEY (product_id)
        REFERENCES products(id)
        ON DELETE CASCADE,

    CONSTRAINT chk_product_images_display_order
        CHECK (display_order >= 0),

    CONSTRAINT chk_product_images_url_not_empty
        CHECK (LENGTH(TRIM(image_url)) > 0),

    CONSTRAINT chk_product_images_public_id_not_empty
        CHECK (LENGTH(TRIM(public_id)) > 0),

    CONSTRAINT uq_product_images_public_id
        UNIQUE (public_id)
);

CREATE INDEX idx_product_images_product
    ON product_images (product_id);

CREATE INDEX idx_product_images_display_order
    ON product_images (product_id, display_order);

CREATE UNIQUE INDEX uq_product_images_one_primary
    ON product_images (product_id)
    WHERE is_primary = TRUE;