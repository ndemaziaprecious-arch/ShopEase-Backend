CREATE TABLE product_categories (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    name VARCHAR(100) NOT NULL,

    slug VARCHAR(120) NOT NULL,

    description VARCHAR(500),

    parent_category_id UUID,

    is_active BOOLEAN NOT NULL DEFAULT TRUE,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_product_categories_slug UNIQUE (slug),

    CONSTRAINT chk_product_categories_name_not_empty
        CHECK (LENGTH(TRIM(name)) > 0),

    CONSTRAINT chk_product_categories_slug_not_empty
        CHECK (LENGTH(TRIM(slug)) > 0),

    CONSTRAINT chk_product_categories_not_own_parent
        CHECK (parent_category_id IS NULL OR parent_category_id <> id),

    CONSTRAINT fk_product_categories_parent
        FOREIGN KEY (parent_category_id)
        REFERENCES product_categories(id)
        ON DELETE RESTRICT
);

CREATE UNIQUE INDEX uq_product_categories_name_lower
    ON product_categories (LOWER(name));

CREATE INDEX idx_product_categories_parent
    ON product_categories (parent_category_id);

CREATE INDEX idx_product_categories_active
    ON product_categories (is_active);