CREATE TABLE budgets (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    category_id BIGINT NOT NULL,
    category_type VARCHAR(10) NOT NULL DEFAULT 'EXPENSE',
    budget_year INT NOT NULL,
    budget_month INT NOT NULL,
    limit_amount DECIMAL(19, 2) NOT NULL,
    CONSTRAINT uq_budget_category_period UNIQUE (category_id, budget_year, budget_month),
    CONSTRAINT fk_budget_category FOREIGN KEY (category_id, category_type) REFERENCES categories (id, type),
    CONSTRAINT chk_budget_category_type CHECK (category_type = 'EXPENSE'),
    CONSTRAINT chk_budget_limit CHECK (limit_amount > 0),
    CONSTRAINT chk_budget_year CHECK (budget_year BETWEEN 1000 AND 9999),
    CONSTRAINT chk_budget_month CHECK (budget_month BETWEEN 1 AND 12)
);
CREATE INDEX idx_budget_period ON budgets (budget_year, budget_month);
