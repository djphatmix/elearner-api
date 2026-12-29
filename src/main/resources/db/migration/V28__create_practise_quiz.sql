-- A learner's self-directed AI practice quiz: generated from the knowledge base, not published by a teacher,
-- and never recorded as an assessment mark.
CREATE TABLE practise_quiz (
    id              BIGSERIAL PRIMARY KEY,
    learner_id      BIGINT NOT NULL REFERENCES learner(id) ON DELETE CASCADE,
    group_id        BIGINT NOT NULL REFERENCES "group"(id) ON DELETE CASCADE,
    grade_id        BIGINT NOT NULL REFERENCES grade(id) ON DELETE CASCADE,
    subject_id      BIGINT NOT NULL REFERENCES subject(id) ON DELETE CASCADE,
    topics          JSONB NOT NULL,
    difficulty      VARCHAR(20) NOT NULL,
    question_count  INTEGER NOT NULL,
    started_at      TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    updated_at      TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    completed_at    TIMESTAMP(6) WITH TIME ZONE,
    current_index   INTEGER NOT NULL DEFAULT 0,
    answers         JSONB NOT NULL,
    durations_ms    JSONB NOT NULL,
    questions       JSONB NOT NULL,
    results_viewed_at TIMESTAMPTZ NULL
);

CREATE INDEX idx_practise_quiz_learner ON practise_quiz (learner_id, started_at);
