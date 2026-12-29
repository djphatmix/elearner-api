CREATE TABLE assessment (
    id          BIGSERIAL PRIMARY KEY,
    account_id  BIGINT       NOT NULL,
    group_id    BIGINT       NOT NULL REFERENCES "group" (id) ON DELETE CASCADE,
    subject_id  BIGINT       NOT NULL REFERENCES subject (id) ON DELETE CASCADE,
    kind        VARCHAR(20)  NOT NULL,
    category    VARCHAR(20),
    title       VARCHAR(500) NOT NULL,
    description TEXT,
    max_score   NUMERIC(10, 2) NOT NULL,
    assigned_date DATE       NOT NULL,
    due_date    DATE         NOT NULL,
    quiz_id     BIGINT,
    created_at  TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    created_by  VARCHAR(120),
    updated_at  TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    last_modified_by VARCHAR(120)
);

CREATE INDEX idx_assessment_account_group_subject
    ON assessment (account_id, group_id, subject_id, due_date);

CREATE INDEX idx_assessment_quiz_group ON assessment (quiz_id, group_id);

CREATE TABLE assessment_mark (
    id            BIGSERIAL PRIMARY KEY,
    assessment_id BIGINT        NOT NULL REFERENCES assessment (id) ON DELETE CASCADE,
    learner_id    BIGINT        NOT NULL REFERENCES learner (id) ON DELETE CASCADE,
    score         NUMERIC(10, 2) NOT NULL,
    created_at    TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    created_by    VARCHAR(120),
    updated_at    TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    last_modified_by VARCHAR(120),
    CONSTRAINT uq_assessment_mark_assessment_learner UNIQUE (assessment_id, learner_id)
);

CREATE INDEX idx_assessment_mark_learner ON assessment_mark (learner_id);
