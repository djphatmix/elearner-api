CREATE TABLE academic_feedback (
    id                  BIGSERIAL PRIMARY KEY,
    learner_id          BIGINT        NOT NULL REFERENCES learner (id) ON DELETE CASCADE,
    author_profile_id   BIGINT        NOT NULL REFERENCES profile (id) ON DELETE CASCADE,
    category            VARCHAR(20)   NOT NULL,
    comment             VARCHAR(1000) NOT NULL,
    created_at          TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    updated_at          TIMESTAMP(6) WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_academic_feedback_learner ON academic_feedback (learner_id, created_at);
