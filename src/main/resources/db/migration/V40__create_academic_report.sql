CREATE TABLE academic_report (
    id                  BIGSERIAL PRIMARY KEY,
    learner_id          BIGINT        NOT NULL REFERENCES learner (id) ON DELETE CASCADE,
    subject_id          BIGINT        NOT NULL REFERENCES subject (id) ON DELETE CASCADE,
    author_profile_id   BIGINT        NOT NULL REFERENCES profile (id) ON DELETE CASCADE,
    report_type         VARCHAR(30)   NOT NULL,
    content             TEXT          NOT NULL,
    created_at          TIMESTAMP(6) WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_academic_report_learner ON academic_report (learner_id, created_at);
