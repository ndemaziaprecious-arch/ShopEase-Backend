CREATE UNIQUE INDEX uk_subscription_pending_payment
ON payment_transactions(subscription_id)
WHERE status IN ('INITIATED', 'PENDING');