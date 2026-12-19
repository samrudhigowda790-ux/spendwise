-- SpendWise MySQL Database Schema (Module D)
-- Run this script in MySQL to initialize the database and tables.

CREATE DATABASE IF NOT EXISTS spendwise;
USE spendwise;

CREATE TABLE IF NOT EXISTS categories (
    category_id INT PRIMARY KEY,
    category_name VARCHAR(100) NOT NULL,
    category_type VARCHAR(10) NOT NULL DEFAULT 'EXPENSE',
    INDEX idx_category_name (category_name),
    CONSTRAINT uq_category_name_type UNIQUE (category_name, category_type),
    CONSTRAINT chk_category_id CHECK (category_id > 0),
    CONSTRAINT chk_category_type CHECK (category_type IN ('INCOME', 'EXPENSE'))
);

CREATE TABLE IF NOT EXISTS budgets (
    id INT AUTO_INCREMENT PRIMARY KEY,
    category_name VARCHAR(100) NOT NULL,
    month VARCHAR(7) NOT NULL,
    budget_amount DECIMAL(12, 2) NOT NULL,
    CONSTRAINT chk_budget_amount CHECK (budget_amount > 0),
    CONSTRAINT uq_budget_category_month UNIQUE (category_name, month),
    CONSTRAINT fk_budget_category FOREIGN KEY (category_name)
        REFERENCES categories (category_name)
        ON UPDATE CASCADE
        ON DELETE RESTRICT
);

CREATE TABLE IF NOT EXISTS transactions (
    id VARCHAR(32) PRIMARY KEY,
    type VARCHAR(10) NOT NULL,
    amount DECIMAL(12, 2) NOT NULL,
    category_name VARCHAR(100) NOT NULL,
    tx_date DATE NOT NULL,
    description VARCHAR(255) DEFAULT '',
    source VARCHAR(100) DEFAULT NULL,
    recurring BOOLEAN DEFAULT FALSE,
    payment_mode VARCHAR(50) DEFAULT NULL,
    vendor VARCHAR(100) DEFAULT NULL,
    CONSTRAINT chk_tx_type CHECK (type IN ('INCOME', 'EXPENSE')),
    CONSTRAINT chk_tx_amount CHECK (amount > 0),
    CONSTRAINT fk_tx_category FOREIGN KEY (category_name)
        REFERENCES categories (category_name)
        ON UPDATE CASCADE
        ON DELETE RESTRICT
);
