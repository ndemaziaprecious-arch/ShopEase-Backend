ALTER TABLE products
ADD COLUMN rejection_reason VARCHAR(1000);

ALTER TABLE products
ADD CONSTRAINT chk_product_rejection_reason
CHECK (
    rejection_reason IS NULL
    OR (
        status = 'REJECTED'
        AND LENGTH(TRIM(rejection_reason)) > 0
    )
);