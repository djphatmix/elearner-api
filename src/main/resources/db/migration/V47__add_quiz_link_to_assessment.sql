ALTER TABLE assessment ADD COLUMN quiz_id BIGINT NULL;

ALTER TABLE assessment
    ADD CONSTRAINT fk_assessment_quiz FOREIGN KEY (quiz_id) REFERENCES quiz (id) ON DELETE CASCADE;

CREATE INDEX idx_assessment_quiz_group ON assessment (quiz_id, group_id);
