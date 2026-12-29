CREATE TABLE period (
    id          BIGSERIAL PRIMARY KEY,
    account_id  BIGINT NOT NULL,
    name        VARCHAR(50) NOT NULL,
    period_type VARCHAR(20) NOT NULL,
    start_time  TIME(6) NOT NULL,
    end_time    TIME(6) NOT NULL,
    created_at  TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    updated_at  TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    created_by  VARCHAR(255),
    last_modified_by VARCHAR(255),
    CONSTRAINT fk_period_account FOREIGN KEY (account_id) REFERENCES account (id),
    CONSTRAINT ck_period_type CHECK (period_type IN ('LESSON', 'BREAK', 'LUNCH')),
    CONSTRAINT ck_period_times CHECK (end_time > start_time)
);

CREATE INDEX idx_period_account_start ON period (account_id, start_time);
