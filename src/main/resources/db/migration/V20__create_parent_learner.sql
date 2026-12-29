-- Links a parent's profile to one or more learners. Set by an admin; a parent sees only linked children.
CREATE TABLE parent_learner (
    id          BIGSERIAL PRIMARY KEY,
    profile_id  BIGINT NOT NULL,
    learner_id  BIGINT NOT NULL,
    created_at       TIMESTAMP(6) WITH TIME ZONE NOT NULL DEFAULT now(),
    created_by       VARCHAR(255),
    updated_at       TIMESTAMP(6) WITH TIME ZONE NOT NULL DEFAULT now(),
    last_modified_by VARCHAR(255),
    CONSTRAINT fk_parent_learner_profile FOREIGN KEY (profile_id) REFERENCES profile (id),
    CONSTRAINT fk_parent_learner_learner FOREIGN KEY (learner_id) REFERENCES learner (id),
    CONSTRAINT uk_parent_learner UNIQUE (profile_id, learner_id)
);

CREATE INDEX idx_parent_learner_profile ON parent_learner (profile_id);
