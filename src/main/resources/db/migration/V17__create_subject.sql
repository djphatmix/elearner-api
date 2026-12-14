CREATE TABLE subject (
    id                BIGSERIAL PRIMARY KEY,
    account_id        BIGINT       NOT NULL REFERENCES account (id) ON DELETE CASCADE,
    code              VARCHAR(20)  NOT NULL,
    name              VARCHAR(80)  NOT NULL,
    description       VARCHAR(500),
    assignment_weight NUMERIC(5, 1),
    test_weight       NUMERIC(5, 1),
    exam_weight       NUMERIC(5, 1),
    quiz_weight       NUMERIC(5, 1),
    created_by        VARCHAR(255),
    created_at        TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    updated_at        TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_subject_account_code UNIQUE (account_id, code)
);

CREATE TABLE subject_topic (
    id          BIGSERIAL PRIMARY KEY,
    subject_id  BIGINT       NOT NULL REFERENCES subject (id) ON DELETE CASCADE,
    name        VARCHAR(80)  NOT NULL,
    created_at  TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    updated_at  TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_subject_topic_subject_name UNIQUE (subject_id, name)
);

CREATE TABLE subject_eligible_grade (
    subject_id  BIGINT NOT NULL REFERENCES subject (id) ON DELETE CASCADE,
    grade_id    BIGINT NOT NULL REFERENCES grade (id) ON DELETE CASCADE,
    PRIMARY KEY (subject_id, grade_id)
);

CREATE INDEX idx_subject_eligible_grade_grade_id ON subject_eligible_grade (grade_id);
