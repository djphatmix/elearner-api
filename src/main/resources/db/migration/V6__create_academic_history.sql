-- A learner's previous school details and last known academic average, captured when the learner transferred
-- in from another school. Kept as a single overwritten snapshot (not an append-only history). All business
-- fields are optional, since not every learner comes from a previous school.
CREATE TABLE academic_history (
    id                              BIGSERIAL PRIMARY KEY,
    learner_id                      BIGINT        NOT NULL,
    previous_school_name            VARCHAR(120),
    previous_school_address         VARCHAR(300),
    previous_school_contact_number  VARCHAR(40),
    last_grade_attended             VARCHAR(60),
    academic_average                DOUBLE PRECISION,
    created_at                      TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    updated_at                      TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    created_by                      VARCHAR(255),
    last_modified_by                VARCHAR(255),
    CONSTRAINT uk_academic_history_learner UNIQUE (learner_id),
    CONSTRAINT fk_academic_history_learner FOREIGN KEY (learner_id) REFERENCES learner (id)
);
