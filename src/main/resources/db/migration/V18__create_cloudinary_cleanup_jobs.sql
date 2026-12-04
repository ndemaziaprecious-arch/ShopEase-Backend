CREATE TABLE cloudinary_cleanup_jobs (
    id UUID PRIMARY KEY,

    public_id VARCHAR(500) NOT NULL,

    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',

    attempts INTEGER NOT NULL DEFAULT 0,

    next_attempt_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    last_error VARCHAR(2000),

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_cloudinary_cleanup_status
        CHECK (status IN ('PENDING', 'COMPLETED')),

    CONSTRAINT chk_cloudinary_cleanup_attempts
        CHECK (attempts >= 0)
);

CREATE INDEX idx_cloudinary_cleanup_pending
ON cloudinary_cleanup_jobs (next_attempt_at, created_at)
WHERE status = 'PENDING';

CREATE UNIQUE INDEX uq_cloudinary_cleanup_public_id_pending
ON cloudinary_cleanup_jobs (public_id)
WHERE status = 'PENDING';