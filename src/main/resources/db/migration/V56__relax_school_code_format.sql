ALTER TABLE account DROP CONSTRAINT IF EXISTS ck_account_school_code_format;

ALTER TABLE account
    ADD CONSTRAINT ck_account_school_code_format CHECK (school_code IS NULL OR school_code ~ '^[A-Z]{1,3}[0-9]*$');
