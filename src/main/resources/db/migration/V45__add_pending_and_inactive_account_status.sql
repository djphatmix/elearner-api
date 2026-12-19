ALTER TABLE account DROP CONSTRAINT IF EXISTS account_account_status_check;
ALTER TABLE account ADD CONSTRAINT account_account_status_check
    CHECK (account_status IN ('ACTIVE', 'SUSPENDED', 'PENDING', 'INACTIVE'));

ALTER TABLE profile DROP CONSTRAINT IF EXISTS profile_status_check;
ALTER TABLE profile ADD CONSTRAINT profile_status_check
    CHECK (status IN ('ACTIVE', 'SUSPENDED', 'PENDING', 'INACTIVE'));
