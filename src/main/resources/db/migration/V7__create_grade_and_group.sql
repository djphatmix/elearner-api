CREATE TABLE grade (
    id          BIGSERIAL PRIMARY KEY,
    account_id  BIGINT       NOT NULL REFERENCES account (id) ON DELETE CASCADE,
    name        VARCHAR(80)  NOT NULL,
    created_at  TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    updated_at  TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    created_by       VARCHAR(255),
    last_modified_by VARCHAR(255),
    multi_grouped    BOOLEAN      NOT NULL DEFAULT FALSE,
    grade_level      INTEGER CHECK (grade_level BETWEEN 1 AND 7),
    CONSTRAINT uk_grade_account_name UNIQUE (account_id, name)
);

CREATE INDEX idx_grade_account_level ON grade (account_id, grade_level);

CREATE TABLE "group" (
    id          BIGSERIAL PRIMARY KEY,
    grade_id    BIGINT       NOT NULL REFERENCES grade (id) ON DELETE CASCADE,
    name        VARCHAR(80)  NOT NULL,
    created_at  TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    updated_at  TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    class_teacher_id BIGINT REFERENCES teacher (id) ON DELETE SET NULL,
    created_by       VARCHAR(255),
    last_modified_by VARCHAR(255),
    CONSTRAINT uk_group_grade_name UNIQUE (grade_id, name)
);

ALTER TABLE learner
    ADD COLUMN group_id BIGINT REFERENCES "group" (id) ON DELETE SET NULL;

CREATE INDEX idx_learner_group_id ON learner (group_id);
