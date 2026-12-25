DROP SEQUENCE IF EXISTS school_code_seq;

ALTER TABLE account DROP CONSTRAINT IF EXISTS ck_account_school_code_digits;
ALTER TABLE account DROP CONSTRAINT IF EXISTS ck_account_student_number_counter;

UPDATE account SET school_code = NULL, student_number_counter = 0;

ALTER TABLE account
    ALTER COLUMN school_code TYPE VARCHAR(10),
    ADD CONSTRAINT ck_account_school_code_format CHECK (school_code IS NULL OR school_code ~ '^[A-Z]{3}[0-9]*$'),
    ADD CONSTRAINT ck_account_student_number_counter CHECK (student_number_counter BETWEEN 0 AND 99);
