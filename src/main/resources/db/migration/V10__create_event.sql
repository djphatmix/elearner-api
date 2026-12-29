CREATE TABLE event (
    id          BIGSERIAL PRIMARY KEY,
    account_id  BIGINT NOT NULL,
    title       VARCHAR(120) NOT NULL,
    category    VARCHAR(30) NOT NULL,
    start_date  DATE NOT NULL,
    end_date    DATE NOT NULL,
    description VARCHAR(1000),
    created_at  TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    updated_at  TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    created_by  VARCHAR(255),
    last_modified_by VARCHAR(255),
    CONSTRAINT fk_event_account FOREIGN KEY (account_id) REFERENCES account (id),
    CONSTRAINT ck_event_dates CHECK (end_date >= start_date)
);

CREATE INDEX idx_event_account_start ON event (account_id, start_date);
