CREATE TABLE categories (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    name_key VARCHAR(100) NOT NULL,
    type VARCHAR(10) NOT NULL,
    CONSTRAINT uq_category_name_type UNIQUE (name_key, type),
    CONSTRAINT uq_category_id_type UNIQUE (id, type),
    CONSTRAINT chk_category_type CHECK (type IN ('INCOME', 'EXPENSE'))
);

INSERT INTO categories (name, name_key, type) VALUES
('Salary', 'salary', 'INCOME'),
('Freelance', 'freelance', 'INCOME'),
('Allowance', 'allowance', 'INCOME'),
('Gifts', 'gifts', 'INCOME'),
('Other Income', 'other income', 'INCOME'),
('Food & Drinks', 'food & drinks', 'EXPENSE'),
('Transportation', 'transportation', 'EXPENSE'),
('Shopping', 'shopping', 'EXPENSE'),
('Entertainment', 'entertainment', 'EXPENSE'),
('Bills & Utilities', 'bills & utilities', 'EXPENSE'),
('Education', 'education', 'EXPENSE'),
('Healthcare', 'healthcare', 'EXPENSE'),
('Other', 'other', 'EXPENSE');

ALTER TABLE transactions ADD COLUMN category_id BIGINT;

UPDATE transactions SET category_id =
    (SELECT id FROM categories WHERE name_key = 'other income' AND type = 'INCOME')
WHERE type = 'INCOME';

UPDATE transactions SET category_id =
    (SELECT id FROM categories WHERE name_key = 'other' AND type = 'EXPENSE')
WHERE type = 'EXPENSE';

ALTER TABLE transactions MODIFY COLUMN category_id BIGINT NOT NULL;
ALTER TABLE transactions ADD CONSTRAINT fk_transaction_category
    FOREIGN KEY (category_id, type) REFERENCES categories (id, type);

CREATE INDEX idx_transaction_category_date ON transactions (category_id, transaction_date, type);
CREATE INDEX idx_transaction_date_type ON transactions (transaction_date, type);
