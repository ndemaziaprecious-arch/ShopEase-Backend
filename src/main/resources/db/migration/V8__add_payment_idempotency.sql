ALTER TABLE payment_transactions
ADD COLUMN idempotency_key VARCHAR(100);

-- Preserve any existing payment records.
UPDATE payment_transactions
SET idempotency_key = 'LEGACY-' || id::TEXT
WHERE idempotency_key IS NULL;

ALTER TABLE payment_transactions
ALTER COLUMN idempotency_key SET NOT NULL;

ALTER TABLE payment_transactions
ADD CONSTRAINT uk_payment_idempotency_key
UNIQUE (idempotency_key);