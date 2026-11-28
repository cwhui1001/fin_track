CREATE TABLE users (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(254) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT uq_user_email UNIQUE (email)
);

-- NULL owners deliberately quarantine all pre-authentication records.
-- Registration never adopts these records. Assignment requires an explicit,
-- audited administrator operation outside the public API.
ALTER TABLE categories ADD COLUMN user_id BIGINT;
ALTER TABLE transactions ADD COLUMN user_id BIGINT;
ALTER TABLE budgets ADD COLUMN user_id BIGINT;

ALTER TABLE categories ADD CONSTRAINT fk_category_user FOREIGN KEY (user_id) REFERENCES users(id);
ALTER TABLE transactions ADD CONSTRAINT fk_transaction_user FOREIGN KEY (user_id) REFERENCES users(id);
ALTER TABLE budgets ADD CONSTRAINT fk_budget_user FOREIGN KEY (user_id) REFERENCES users(id);

ALTER TABLE categories DROP CONSTRAINT uq_category_name_type;
ALTER TABLE categories ADD CONSTRAINT uq_category_owner_name_type UNIQUE (user_id, name_key, type);
ALTER TABLE categories ADD CONSTRAINT uq_category_id_type_owner UNIQUE (id, type, user_id);

-- Keep the original type FKs to protect legacy rows as well.
ALTER TABLE transactions ADD CONSTRAINT fk_transaction_owner_category
    FOREIGN KEY (category_id, type, user_id) REFERENCES categories(id, type, user_id);
ALTER TABLE budgets ADD CONSTRAINT fk_budget_owner_category
    FOREIGN KEY (category_id, category_type, user_id) REFERENCES categories(id, type, user_id);

CREATE INDEX idx_transaction_owner_date ON transactions (user_id, transaction_date, type);
CREATE INDEX idx_transaction_owner_category ON transactions (user_id, category_id, transaction_date);
CREATE INDEX idx_budget_owner_period ON budgets (user_id, budget_year, budget_month);
