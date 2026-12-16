-- Audit trail of admin changes, shown as "Recent activity" on the admin dashboard.
CREATE TABLE activity (
    id          BIGSERIAL PRIMARY KEY,
    account_id  BIGINT NOT NULL,
    user_name   VARCHAR(120) NOT NULL,
    action      VARCHAR(255) NOT NULL,
    subject     VARCHAR(255),
    occurred_at TIMESTAMPTZ NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL,
    created_by  VARCHAR(255),
    updated_at  TIMESTAMPTZ NOT NULL,
    last_modified_by VARCHAR(255),
    CONSTRAINT fk_activity_account FOREIGN KEY (account_id) REFERENCES account (id)
);

CREATE INDEX idx_activity_account_occurred ON activity (account_id, occurred_at DESC);
