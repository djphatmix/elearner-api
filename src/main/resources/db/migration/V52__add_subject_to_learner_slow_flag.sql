DELETE FROM learner_slow_flag;

ALTER TABLE learner_slow_flag DROP CONSTRAINT uk_learner_slow_flag;

ALTER TABLE learner_slow_flag
    ADD COLUMN subject_id BIGINT NOT NULL REFERENCES subject (id) ON DELETE CASCADE;

ALTER TABLE learner_slow_flag
    ADD CONSTRAINT uk_learner_slow_flag UNIQUE (learner_id, teacher_id, subject_id);
