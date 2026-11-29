CREATE TABLE savings_goals (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 user_id BIGINT NOT NULL,
 name VARCHAR(100) NOT NULL,
 target_amount DECIMAL(19,2) NOT NULL,
 saved_amount DECIMAL(19,2) NOT NULL DEFAULT 0,
 target_date DATE NOT NULL,
 description VARCHAR(1000) NOT NULL,
 CONSTRAINT fk_goal_user FOREIGN KEY (user_id) REFERENCES users(id),
 CONSTRAINT ck_goal_target CHECK (target_amount > 0),
 CONSTRAINT ck_goal_saved CHECK (saved_amount >= 0)
);
CREATE INDEX idx_goal_owner ON savings_goals(user_id, id);
CREATE TABLE savings_contributions (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 goal_id BIGINT NOT NULL,
 kind VARCHAR(12) NOT NULL,
 amount DECIMAL(19,2) NOT NULL,
 balance_after DECIMAL(19,2) NOT NULL,
 note VARCHAR(255) NOT NULL,
 created_at TIMESTAMP(6) NOT NULL,
 CONSTRAINT fk_contribution_goal FOREIGN KEY (goal_id) REFERENCES savings_goals(id) ON DELETE CASCADE,
 CONSTRAINT ck_contribution_kind CHECK (kind IN ('CONTRIBUTION','WITHDRAWAL')),
 CONSTRAINT ck_contribution_amount CHECK (amount > 0),
 CONSTRAINT ck_contribution_balance CHECK (balance_after >= 0)
);
CREATE INDEX idx_contribution_goal ON savings_contributions(goal_id, id);
