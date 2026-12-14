ALTER TABLE subject
    ADD COLUMN last_modified_by VARCHAR(255);

ALTER TABLE subject_topic
    ADD COLUMN created_by VARCHAR(255),
    ADD COLUMN last_modified_by VARCHAR(255);
