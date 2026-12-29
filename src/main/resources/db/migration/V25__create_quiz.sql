-- Quizzes a teacher saves for a grade and subject, the classes they are published to, and learners' attempts.

CREATE TABLE quiz (
    id                BIGSERIAL PRIMARY KEY,
    grade_id          BIGINT         NOT NULL REFERENCES grade (id) ON DELETE CASCADE,
    subject_id        BIGINT         NOT NULL REFERENCES subject (id) ON DELETE CASCADE,
    topic             VARCHAR(80)    NOT NULL,
    questions         JSONB          NOT NULL,
    revision          INT            NOT NULL DEFAULT 0,
    allow_multiple_attempts BOOLEAN  NOT NULL DEFAULT FALSE,
    author_profile_id BIGINT         NOT NULL REFERENCES profile (id) ON DELETE CASCADE,
    created_at        TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    created_by        VARCHAR(255),
    updated_at        TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    last_modified_by  VARCHAR(255)
);

CREATE INDEX idx_quiz_grade_subject ON quiz (grade_id, subject_id);
CREATE INDEX idx_quiz_author ON quiz (author_profile_id);

CREATE TABLE quiz_publication (
    id                       BIGSERIAL PRIMARY KEY,
    quiz_id                  BIGINT NOT NULL UNIQUE REFERENCES quiz (id) ON DELETE CASCADE,
    published_by_profile_id BIGINT NOT NULL REFERENCES profile (id) ON DELETE CASCADE,
    published_at             TIMESTAMP(6) WITH TIME ZONE NOT NULL
);

CREATE TABLE quiz_publication_class (
    quiz_publication_id BIGINT NOT NULL REFERENCES quiz_publication (id) ON DELETE CASCADE,
    group_id            BIGINT NOT NULL REFERENCES "group" (id) ON DELETE CASCADE,
    PRIMARY KEY (quiz_publication_id, group_id)
);

CREATE TABLE quiz_attempt (
    id            BIGSERIAL PRIMARY KEY,
    quiz_id       BIGINT NOT NULL REFERENCES quiz (id) ON DELETE CASCADE,
    learner_id    BIGINT NOT NULL REFERENCES learner (id) ON DELETE CASCADE,
    group_id      BIGINT NOT NULL REFERENCES "group" (id) ON DELETE CASCADE,
    started_at    TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    updated_at    TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    completed_at  TIMESTAMP(6) WITH TIME ZONE,
    current_index INT    NOT NULL DEFAULT 0,
    answers       JSONB  NOT NULL,
    durations_ms  JSONB  NOT NULL,
    -- The attempt's own copy of the questions, taken at submission time if it has none, so editing a quiz
    -- later never changes the questions an attempt was scored against.
    questions     JSONB,
    revision      INT    NOT NULL DEFAULT 0
);

CREATE INDEX idx_quiz_attempt_quiz ON quiz_attempt (quiz_id);
CREATE INDEX idx_quiz_attempt_learner_quiz ON quiz_attempt (learner_id, quiz_id);

ALTER TABLE assessment
    ADD CONSTRAINT fk_assessment_quiz FOREIGN KEY (quiz_id) REFERENCES quiz (id) ON DELETE CASCADE;
