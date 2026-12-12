-- Learner-specific details, kept out of the profile table. Each row belongs to exactly one profile whose role is LEARNER.
-- The school is reached through profile.account_id, so no account reference is stored here.
CREATE TABLE learner (
    id              BIGSERIAL PRIMARY KEY,
    profile_id      BIGINT      NOT NULL,
    CONSTRAINT uk_learner_profile UNIQUE (profile_id),
    CONSTRAINT fk_learner_profile FOREIGN KEY (profile_id) REFERENCES profile (id)
);
