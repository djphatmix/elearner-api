ALTER TABLE parent_learner
    ADD COLUMN created_at       TIMESTAMP(6) WITH TIME ZONE NOT NULL DEFAULT now(),
    ADD COLUMN created_by       VARCHAR(255),
    ADD COLUMN updated_at       TIMESTAMP(6) WITH TIME ZONE NOT NULL DEFAULT now(),
    ADD COLUMN last_modified_by VARCHAR(255);
