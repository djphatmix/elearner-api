ALTER TABLE account
    ADD COLUMN updated_at TIMESTAMPTZ,
    ADD COLUMN created_by VARCHAR(255),
    ADD COLUMN last_modified_by VARCHAR(255);
UPDATE account SET updated_at = now() WHERE updated_at IS NULL;
ALTER TABLE account ALTER COLUMN updated_at SET NOT NULL;

ALTER TABLE profile
    ADD COLUMN updated_at TIMESTAMPTZ,
    ADD COLUMN created_by VARCHAR(255),
    ADD COLUMN last_modified_by VARCHAR(255);
UPDATE profile SET updated_at = now() WHERE updated_at IS NULL;
ALTER TABLE profile ALTER COLUMN updated_at SET NOT NULL;

ALTER TABLE medical_record
    ADD COLUMN created_at TIMESTAMPTZ,
    ADD COLUMN created_by VARCHAR(255),
    ADD COLUMN last_modified_by VARCHAR(255);
UPDATE medical_record SET created_at = now() WHERE created_at IS NULL;
ALTER TABLE medical_record ALTER COLUMN created_at SET NOT NULL;

ALTER TABLE academic_history
    ADD COLUMN created_at TIMESTAMPTZ,
    ADD COLUMN created_by VARCHAR(255),
    ADD COLUMN last_modified_by VARCHAR(255);
UPDATE academic_history SET created_at = now() WHERE created_at IS NULL;
ALTER TABLE academic_history ALTER COLUMN created_at SET NOT NULL;

ALTER TABLE teacher
    ADD COLUMN created_at TIMESTAMPTZ,
    ADD COLUMN updated_at TIMESTAMPTZ,
    ADD COLUMN created_by VARCHAR(255),
    ADD COLUMN last_modified_by VARCHAR(255);
UPDATE teacher SET created_at = now(), updated_at = now();
ALTER TABLE teacher ALTER COLUMN created_at SET NOT NULL;
ALTER TABLE teacher ALTER COLUMN updated_at SET NOT NULL;

ALTER TABLE next_of_kin
    ADD COLUMN created_at TIMESTAMPTZ,
    ADD COLUMN updated_at TIMESTAMPTZ,
    ADD COLUMN created_by VARCHAR(255),
    ADD COLUMN last_modified_by VARCHAR(255);
UPDATE next_of_kin SET created_at = now(), updated_at = now();
ALTER TABLE next_of_kin ALTER COLUMN created_at SET NOT NULL;
ALTER TABLE next_of_kin ALTER COLUMN updated_at SET NOT NULL;

ALTER TABLE learner
    ADD COLUMN created_at TIMESTAMPTZ,
    ADD COLUMN updated_at TIMESTAMPTZ,
    ADD COLUMN created_by VARCHAR(255),
    ADD COLUMN last_modified_by VARCHAR(255);
UPDATE learner SET created_at = now(), updated_at = now();
ALTER TABLE learner ALTER COLUMN created_at SET NOT NULL;
ALTER TABLE learner ALTER COLUMN updated_at SET NOT NULL;

ALTER TABLE event
    ADD COLUMN created_by VARCHAR(255),
    ADD COLUMN last_modified_by VARCHAR(255);

ALTER TABLE period
    ADD COLUMN created_by VARCHAR(255),
    ADD COLUMN last_modified_by VARCHAR(255);

ALTER TABLE grading_scale
    ADD COLUMN created_by VARCHAR(255),
    ADD COLUMN last_modified_by VARCHAR(255);

ALTER TABLE "group"
    ADD COLUMN created_by VARCHAR(255),
    ADD COLUMN last_modified_by VARCHAR(255);

ALTER TABLE grade
    ADD COLUMN last_modified_by VARCHAR(255);

ALTER TABLE term
    ADD COLUMN last_modified_by VARCHAR(255),
    ALTER COLUMN created_by DROP NOT NULL;
