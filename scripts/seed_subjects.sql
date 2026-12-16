-- Seeds subjects for every account. Safe to re-run: existing (account_id, code) rows are skipped.
-- Not a Flyway migration; run manually against the local database.

INSERT INTO subject (account_id, code, name, created_by, created_at, updated_at)
SELECT a.id, v.code, v.name, 'System', NOW(), NOW()
FROM account a
CROSS JOIN (VALUES
    ('ENG',  'English'),
    ('SS',   'Social Studies'),
    ('LO',   'Life Orientation'),
    ('SCI',  'Science'),
    ('SESO', 'Sesotho')
) AS v (code, name)
ON CONFLICT (account_id, code) DO NOTHING;
