ALTER TABLE account DROP CONSTRAINT IF EXISTS account_account_type_check;

ALTER TABLE account ADD CONSTRAINT account_account_type_check
    CHECK (account_type IN ('PRE_SCHOOL', 'PRIMARY', 'SECONDARY', 'HIGH_SCHOOL', 'COMBINED', 'OTHER'));
