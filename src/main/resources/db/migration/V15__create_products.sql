CREATE TABLE products (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    owner_type VARCHAR(20) NOT NULL,

    seller_id UUID,

    category_id UUID NOT NULL,

    name VARCHAR(200) NOT NULL,

    slug VARCHAR(220) NOT NULL,

    sku VARCHAR(100) NOT NULL,

    description TEXT,

    price_xaf NUMERIC(12, 0) NOT NULL,

    compare_at_price_xaf NUMERIC(12, 0),

    status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_products_seller
        FOREIGN KEY (seller_id)
        REFERENCES sellers(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_products_category
        FOREIGN KEY (category_id)
        REFERENCES product_categories(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_products_owner_type
        CHECK (owner_type IN ('SHOP_EASE', 'SELLER')),

    CONSTRAINT chk_products_owner_consistency
        CHECK (
            (owner_type = 'SHOP_EASE' AND seller_id IS NULL)
            OR
            (owner_type = 'SELLER' AND seller_id IS NOT NULL)
        ),

    CONSTRAINT chk_products_price
        CHECK (price_xaf > 0),

    CONSTRAINT chk_products_compare_price
        CHECK (
            compare_at_price_xaf IS NULL
            OR compare_at_price_xaf >= price_xaf
        ),

    CONSTRAINT chk_products_status
        CHECK (
            status IN (
                'DRAFT',
                'PENDING_REVIEW',
                'ACTIVE',
                'REJECTED',
                'ARCHIVED'
            )
        ),

    CONSTRAINT chk_products_name_not_empty
        CHECK (LENGTH(TRIM(name)) > 0),

    CONSTRAINT chk_products_sku_not_empty
        CHECK (LENGTH(TRIM(sku)) > 0),

    CONSTRAINT chk_products_slug_not_empty
        CHECK (LENGTH(TRIM(slug)) > 0)
);

CREATE UNIQUE INDEX uq_products_slug
    ON products (slug);

CREATE UNIQUE INDEX uq_products_shopease_sku
    ON products (sku)
    WHERE seller_id IS NULL;

CREATE UNIQUE INDEX uq_products_seller_sku
    ON products (seller_id, sku)
    WHERE seller_id IS NOT NULL;

CREATE INDEX idx_products_seller
    ON products (seller_id);

CREATE INDEX idx_products_category
    ON products (category_id);

CREATE INDEX idx_products_status
    ON products (status);

CREATE INDEX idx_products_owner_type
    ON products (owner_type);

CREATE INDEX idx_products_created_at
    ON products (created_at DESC);