-- ============================================================
-- Payment App Schema (MySQL)
-- Run once manually or let spring.jpa.hibernate.ddl-auto=update
-- handle table creation automatically.
-- ============================================================

CREATE DATABASE IF NOT EXISTS payment_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE payment_db;

-- ── Accounts ─────────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS accounts (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    account_number VARCHAR(50)  NOT NULL UNIQUE,
    holder_name    VARCHAR(100) NOT NULL,
    balance        DECIMAL(15,2) NOT NULL DEFAULT 0.00,
    created_at     DATETIME     NOT NULL,
    updated_at     DATETIME     NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_accounts_number (account_number)
) ENGINE=InnoDB;

-- ── Transactions ──────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS transactions (
    id                  BIGINT        NOT NULL AUTO_INCREMENT,
    transaction_id      VARCHAR(50)   NOT NULL UNIQUE,
    account_id          BIGINT        NOT NULL,
    amount              DECIMAL(15,2) NOT NULL,
    payment_method      VARCHAR(20)   NOT NULL,
    status              VARCHAR(20)   NOT NULL DEFAULT 'PENDING',
    description         VARCHAR(255)  NOT NULL,
    failure_reason      VARCHAR(500),
    processed_by_thread VARCHAR(100),
    created_at          DATETIME      NOT NULL,
    completed_at        DATETIME,
    PRIMARY KEY (id),
    FOREIGN KEY (account_id) REFERENCES accounts(id),
    INDEX idx_txn_account (account_id),
    INDEX idx_txn_status  (status),
    INDEX idx_txn_created (created_at)
) ENGINE=InnoDB;

-- ── Seed Data ─────────────────────────────────────────────────────────────────
INSERT IGNORE INTO accounts (account_number, holder_name, balance, created_at, updated_at)
VALUES
    ('ACC001', 'Rahul Sharma',   50000.00, NOW(), NOW()),
    ('ACC002', 'Priya Mehta',   100000.00, NOW(), NOW()),
    ('ACC003', 'Amit Verma',     25000.00, NOW(), NOW());
