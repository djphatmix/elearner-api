CREATE TABLE term (
    id          BIGSERIAL PRIMARY KEY,
    account_id  BIGINT NOT NULL,
    name        VARCHAR(80) NOT NULL,
    year        INTEGER NOT NULL,
    start_date  DATE NOT NULL,
    end_date    TIMESTAMP(6) NOT NULL,
    created_at  TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    updated_at  TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    created_by  VARCHAR(255),
    last_modified_by VARCHAR(255),
    CONSTRAINT ck_term_dates CHECK (end_date >= start_date),
    CONSTRAINT fk_term_account FOREIGN KEY (account_id) REFERENCES account (id)
);

CREATE INDEX idx_term_account_year_start ON term (account_id, year, start_date);
