CREATE TABLE grade (
    id          BIGSERIAL PRIMARY KEY,
    account_id  BIGINT       NOT NULL REFERENCES account (id) ON DELETE CASCADE,
    name        VARCHAR(80)  NOT NULL,
    created_at  TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    updated_at  TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_grade_account_name UNIQUE (account_id, name)
);

CREATE TABLE "group" (
    id          BIGSERIAL PRIMARY KEY,
    grade_id    BIGINT       NOT NULL REFERENCES grade (id) ON DELETE CASCADE,
    name        VARCHAR(80)  NOT NULL,
    created_at  TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    updated_at  TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_group_grade_name UNIQUE (grade_id, name)
);

ALTER TABLE learner
    ADD COLUMN group_id BIGINT REFERENCES "group" (id) ON DELETE SET NULL;

CREATE INDEX idx_learner_group_id ON learner (group_id);
