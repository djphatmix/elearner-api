CREATE TABLE learner_group_allocation (
    id                BIGSERIAL PRIMARY KEY,
    learner_id        BIGINT       NOT NULL REFERENCES learner (id) ON DELETE CASCADE,
    account_id        BIGINT       NOT NULL REFERENCES account (id) ON DELETE CASCADE,
    previous_group_id BIGINT REFERENCES "group" (id) ON DELETE SET NULL,
    new_group_id      BIGINT REFERENCES "group" (id) ON DELETE SET NULL,
    allocation_method VARCHAR(20)  NOT NULL,
    performed_by      VARCHAR(120),
    allocated_at      TIMESTAMP(6) WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_learner_group_allocation_learner_allocated_at
    ON learner_group_allocation (learner_id, allocated_at);

CREATE INDEX idx_learner_group_allocation_account_allocated_at
    ON learner_group_allocation (account_id, allocated_at);
