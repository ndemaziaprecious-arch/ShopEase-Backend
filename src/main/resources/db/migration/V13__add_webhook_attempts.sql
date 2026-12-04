ALTER TABLE payment_webhook_events
ADD COLUMN attempts INTEGER NOT NULL DEFAULT 0;

ALTER TABLE payment_webhook_events
ADD CONSTRAINT chk_webhook_attempts
CHECK (attempts >= 0);