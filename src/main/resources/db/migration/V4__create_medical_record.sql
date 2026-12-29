-- A learner's current medical record, kept as a single overwritten snapshot (not an append-only history).
-- No reference to profile/account is stored here; the learner is reached via learner_id and the school via learner -> profile -> account.
CREATE TABLE medical_record (
    id                      BIGSERIAL PRIMARY KEY,
    learner_id              BIGINT        NOT NULL,
    blood_type              VARCHAR(20),
    allergies               VARCHAR(1000),
    conditions              VARCHAR(1000),
    medications             VARCHAR(1000),
    notes                   VARCHAR(2000),
    doctor_name             VARCHAR(120),
    doctor_contact_number   VARCHAR(40),
    medical_aid_scheme      VARCHAR(120),
    medical_aid_number      VARCHAR(60),
    created_at              TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    updated_at              TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    created_by              VARCHAR(255),
    last_modified_by        VARCHAR(255),
    CONSTRAINT uk_medical_record_learner UNIQUE (learner_id),
    CONSTRAINT fk_medical_record_learner FOREIGN KEY (learner_id) REFERENCES learner (id)
);
