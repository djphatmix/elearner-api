CREATE TABLE term (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(50) NOT NULL,
    year        INTEGER NOT NULL,
    start_date  DATE NOT NULL,
    end_date    TIMESTAMP(6) NOT NULL,
    created_at  TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    updated_at  TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    CONSTRAINT ck_term_dates CHECK (end_date >= start_date)
);
