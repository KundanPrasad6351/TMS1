-- Aegis Capital Banking Transaction Management System Schema
-- MySQL 9 Schema

CREATE DATABASE IF NOT EXISTS aegis_banking
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE aegis_banking;

-- Drop existing tables to ensure a clean setup mapping the new requirements
DROP TABLE IF EXISTS pin_reset_tokens;
DROP TABLE IF EXISTS password_reset_tokens;
DROP TABLE IF EXISTS transactions;
DROP TABLE IF EXISTS accounts;
DROP TABLE IF EXISTS account_applications;
DROP TABLE IF EXISTS beneficiaries;
DROP TABLE IF EXISTS users;

-- 1. users table
CREATE TABLE users (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    username        VARCHAR(50) NOT NULL UNIQUE,
    full_name       VARCHAR(150) NOT NULL,
    date_of_birth   DATE,
    gender          VARCHAR(20),
    email           VARCHAR(255) NOT NULL UNIQUE,
    phone           VARCHAR(15) NOT NULL UNIQUE,
    password_hash   VARCHAR(255) NOT NULL,
    role            ENUM('USER', 'ADMIN') NOT NULL DEFAULT 'USER',
    enabled         BOOLEAN NOT NULL DEFAULT TRUE,
    address         TEXT,
    aadhaar_number  VARCHAR(12),
    pan_number      VARCHAR(10),
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_users_username (username),
    INDEX idx_users_email (email),
    INDEX idx_users_role (role)
) ENGINE=InnoDB;

-- 2. account_applications table
CREATE TABLE account_applications (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT NOT NULL,
    full_name       VARCHAR(150) NOT NULL,
    address         TEXT NOT NULL,
    aadhaar_number  VARCHAR(12) NOT NULL,
    pan_number      VARCHAR(10) NOT NULL,
    email           VARCHAR(255) NOT NULL,
    phone           VARCHAR(15) NOT NULL,
    date_of_birth   DATE NOT NULL,
    gender          VARCHAR(20) NOT NULL,
    account_type    ENUM('SAVINGS', 'CURRENT', 'BUSINESS', 'SALARY') NOT NULL,
    status          ENUM('PENDING', 'APPROVED', 'REJECTED') NOT NULL DEFAULT 'PENDING',
    reviewed_by     BIGINT,
    reviewed_at     TIMESTAMP NULL DEFAULT NULL,
    remarks         TEXT,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_applications_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 3. accounts table
CREATE TABLE accounts (
    id                   BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id              BIGINT NOT NULL,
    account_number       VARCHAR(14) NOT NULL UNIQUE,
    account_type         ENUM('SAVINGS', 'CURRENT', 'BUSINESS', 'SALARY') NOT NULL,
    balance              DECIMAL(19,2) NOT NULL DEFAULT 0.00,
    transaction_pin_hash VARCHAR(255) NOT NULL,
    status               ENUM('ACTIVE', 'FROZEN', 'CLOSED') NOT NULL DEFAULT 'ACTIVE',
    created_at           TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at           TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_accounts_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_accounts_number (account_number)
) ENGINE=InnoDB;

-- 4. transactions table
CREATE TABLE transactions (
    id                    BIGINT AUTO_INCREMENT PRIMARY KEY,
    transaction_reference VARCHAR(50) NOT NULL UNIQUE,
    sender_account_id     BIGINT NULL,
    receiver_account_id   BIGINT NULL,
    amount                DECIMAL(19,2) NOT NULL,
    description           VARCHAR(255),
    transaction_type      ENUM('TRANSFER', 'SELF_TRANSFER', 'DEPOSIT', 'WITHDRAWAL') NOT NULL,
    status                ENUM('SUCCESS', 'FAILED', 'PENDING') NOT NULL DEFAULT 'SUCCESS',
    performed_by_admin    BOOLEAN NOT NULL DEFAULT FALSE,
    created_at            TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_tx_sender FOREIGN KEY (sender_account_id) REFERENCES accounts(id) ON DELETE SET NULL,
    CONSTRAINT fk_tx_receiver FOREIGN KEY (receiver_account_id) REFERENCES accounts(id) ON DELETE SET NULL,
    INDEX idx_tx_reference (transaction_reference)
) ENGINE=InnoDB;

-- 5. password_reset_tokens table
CREATE TABLE password_reset_tokens (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT NOT NULL,
    token       VARCHAR(255) NOT NULL UNIQUE,
    expiry_time TIMESTAMP NOT NULL,
    used        BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_pwd_token_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 6. pin_reset_tokens table
CREATE TABLE pin_reset_tokens (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    account_id  BIGINT NOT NULL,
    token       VARCHAR(255) NOT NULL UNIQUE,
    expiry_time TIMESTAMP NOT NULL,
    used        BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_pin_token_account FOREIGN KEY (account_id) REFERENCES accounts(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 7. beneficiaries table (needed for User beneficiaries tab)
CREATE TABLE beneficiaries (
    id                          BIGINT AUTO_INCREMENT PRIMARY KEY,
    nickname                    VARCHAR(100) NOT NULL,
    beneficiary_account_number  VARCHAR(20) NOT NULL,
    bank_name                   VARCHAR(150) NOT NULL,
    ifsc_code                   VARCHAR(20) NOT NULL,
    user_id                     BIGINT NOT NULL,
    created_at                  TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at                  TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_beneficiaries_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- Insert default admin user (username: admin, password: Admin@123)
INSERT INTO users (username, full_name, date_of_birth, gender, email, phone, password_hash, role, enabled)
VALUES ('admin', 'System Administrator', '1985-05-15', 'MALE', 'admin@aegiscapital.com', '+1-555-0100',
        '$2a$10$4MqNHzbKN.mJFLFD1ubhceO9Krn7cD5Z.xLKVvdGFYsSV4.DHnMte', 'ADMIN', TRUE)
ON DUPLICATE KEY UPDATE id=id;
