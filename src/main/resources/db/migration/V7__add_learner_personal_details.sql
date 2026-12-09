-- Personal details shown on the learner Personal tab. Names are kept on the profile table.
-- Grade and class are added later.
ALTER TABLE learner
    ADD COLUMN gender           VARCHAR(10),
    ADD COLUMN date_of_birth    DATE,
    ADD COLUMN photo            TEXT,
    ADD CONSTRAINT ck_learner_gender CHECK (gender IN ('FEMALE', 'MALE', 'OTHER'));
