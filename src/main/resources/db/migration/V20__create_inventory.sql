CREATE TABLE product_inventory (
    product_id UUID PRIMARY KEY REFERENCES products(id) ON DELETE CASCADE,
    stock_on_hand INTEGER NOT NULL DEFAULT 0,
    reserved_quantity INTEGER NOT NULL DEFAULT 0,
    low_stock_threshold INTEGER NOT NULL DEFAULT 5,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_inventory_on_hand CHECK (stock_on_hand >= 0),
    CONSTRAINT chk_inventory_reserved CHECK (reserved_quantity >= 0 AND reserved_quantity <= stock_on_hand),
    CONSTRAINT chk_inventory_threshold CHECK (low_stock_threshold >= 0)
);

INSERT INTO product_inventory(product_id)
SELECT id FROM products
ON CONFLICT (product_id) DO NOTHING;

CREATE OR REPLACE FUNCTION create_product_inventory_row()
RETURNS TRIGGER AS $$
BEGIN
    INSERT INTO product_inventory(product_id) VALUES (NEW.id)
    ON CONFLICT (product_id) DO NOTHING;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_products_create_inventory
AFTER INSERT ON products
FOR EACH ROW EXECUTE FUNCTION create_product_inventory_row();
