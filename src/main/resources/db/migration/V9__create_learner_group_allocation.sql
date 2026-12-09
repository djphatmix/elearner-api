CREATE TABLE learner_group_allocation (
    id                BIGSERIAL PRIMARY KEY,
    learner_id        BIGINT       NOT NULL REFERENCES learner (id) ON DELETE CASCADE,
    previous_group_id BIGINT REFERENCES "group" (id) ON DELETE SET NULL,
    new_group_id      BIGINT REFERENCES "group" (id) ON DELETE SET NULL,
    performed_by      VARCHAR(120),
    allocated_at      TIMESTAMP(6) WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_learner_group_allocation_learner_allocated_at
    ON learner_group_allocation (learner_id, allocated_at);
