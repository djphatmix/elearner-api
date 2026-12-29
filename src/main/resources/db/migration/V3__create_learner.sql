-- Learner-specific details, kept out of the profile table. Each row belongs to exactly one profile whose role is LEARNER.
-- The school is reached through profile.account_id, so no account reference is stored here.
CREATE TABLE learner (
    id              BIGSERIAL PRIMARY KEY,
    profile_id      BIGINT      NOT NULL,
    gender          VARCHAR(10),
    date_of_birth   DATE,
    photo           TEXT,
    student_number  VARCHAR(13),
    created_at      TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    updated_at      TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    created_by      VARCHAR(255),
    last_modified_by VARCHAR(255),
    CONSTRAINT uk_learner_student_number UNIQUE (student_number),
    CONSTRAINT ck_learner_gender CHECK (gender IN ('FEMALE', 'MALE', 'OTHER')),
    CONSTRAINT uk_learner_profile UNIQUE (profile_id),
    CONSTRAINT fk_learner_profile FOREIGN KEY (profile_id) REFERENCES profile (id)
);
