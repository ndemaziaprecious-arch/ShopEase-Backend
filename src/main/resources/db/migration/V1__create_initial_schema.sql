-- =========================================
-- SHOPEASE INITIAL DATABASE SCHEMA
-- =========================================


-- =========================================
-- 1. USERS TABLE
-- =========================================

CREATE TABLE users (

    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    first_name VARCHAR(100) NOT NULL,

    last_name VARCHAR(100) NOT NULL,

    email VARCHAR(254) NOT NULL,

    password_hash VARCHAR(255) NOT NULL,

    phone_number VARCHAR(20),

    email_verified BOOLEAN NOT NULL DEFAULT FALSE,

    account_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_user_status
        CHECK (
            account_status IN (
                'PENDING',
                'ACTIVE',
                'SUSPENDED',
                'DELETED'
            )
        )
);


-- Ensure email uniqueness regardless of letter case.

CREATE UNIQUE INDEX uq_users_email_lower
ON users (LOWER(email));


-- =========================================
-- 2. ROLES TABLE
-- =========================================

CREATE TABLE roles (

    id SMALLINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    name VARCHAR(30) NOT NULL UNIQUE,

    description VARCHAR(150)
);


-- =========================================
-- 3. USER ROLES TABLE
-- =========================================

CREATE TABLE user_roles (

    user_id UUID NOT NULL,

    role_id SMALLINT NOT NULL,

    assigned_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (user_id, role_id),

    CONSTRAINT fk_user_roles_user
        FOREIGN KEY (user_id)
        REFERENCES users(id)
        ON DELETE CASCADE,

    CONSTRAINT fk_user_roles_role
        FOREIGN KEY (role_id)
        REFERENCES roles(id)
        ON DELETE RESTRICT
);


-- =========================================
-- 4. INITIAL ROLES
-- =========================================

INSERT INTO roles (name, description)
VALUES
    ('CUSTOMER', 'Regular ShopEase customer'),
    ('SELLER', 'ShopEase marketplace seller'),
    ('ADMIN', 'ShopEase administrator'),
    ('SUPER_ADMIN', 'ShopEase system administrator');