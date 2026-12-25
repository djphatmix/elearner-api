CREATE SEQUENCE school_code_seq START WITH 1 INCREMENT BY 1 MINVALUE 1 MAXVALUE 99999;

ALTER TABLE account
    ADD COLUMN school_code VARCHAR(5),
    ADD COLUMN student_number_counter INTEGER NOT NULL DEFAULT 0,
    ADD CONSTRAINT uk_account_school_code UNIQUE (school_code),
    ADD CONSTRAINT ck_account_school_code_digits CHECK (school_code IS NULL OR school_code ~ '^[0-9]{5}$'),
    ADD CONSTRAINT ck_account_student_number_counter CHECK (student_number_counter BETWEEN 0 AND 9999);

ALTER TABLE learner
    ADD COLUMN student_number VARCHAR(13),
    ADD CONSTRAINT uk_learner_student_number UNIQUE (student_number);
