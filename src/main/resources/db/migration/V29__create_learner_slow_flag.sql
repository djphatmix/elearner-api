CREATE TABLE learner_slow_flag (
    id          BIGSERIAL PRIMARY KEY,
    learner_id  BIGINT        NOT NULL REFERENCES learner (id) ON DELETE CASCADE,
    teacher_id  BIGINT        NOT NULL REFERENCES teacher (id) ON DELETE CASCADE,
    subject_id  BIGINT        NOT NULL REFERENCES subject (id) ON DELETE CASCADE,
    created_at  TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_learner_slow_flag UNIQUE (learner_id, teacher_id, subject_id)
);

CREATE INDEX idx_learner_slow_flag_teacher ON learner_slow_flag (teacher_id);
