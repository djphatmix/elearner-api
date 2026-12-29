CREATE TABLE grading_scale (
    id             BIGSERIAL PRIMARY KEY,
    account_id     BIGINT NOT NULL REFERENCES account (id) ON DELETE CASCADE,
    letter         VARCHAR(3) NOT NULL,
    min_percent    INTEGER NOT NULL CHECK (min_percent BETWEEN 0 AND 100),
    created_at     TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    updated_at     TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    created_by     VARCHAR(255),
    last_modified_by VARCHAR(255),
    CONSTRAINT uq_grading_scale_account_letter UNIQUE (account_id, letter),
    CONSTRAINT uq_grading_scale_account_min_percent UNIQUE (account_id, min_percent)
);

CREATE INDEX idx_grading_scale_account ON grading_scale (account_id);
