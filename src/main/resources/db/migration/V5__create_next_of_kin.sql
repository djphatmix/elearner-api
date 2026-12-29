-- A learner's next of kin contacts. A learner can have multiple contacts (father, mother, guardian,
-- relative, etc.) with no ranking/primary flag. No reference to profile/account is stored here;
-- the learner is reached via learner_id and the school via learner -> profile -> account.
CREATE TABLE next_of_kin (
    id                          BIGSERIAL PRIMARY KEY,
    learner_id                  BIGINT       NOT NULL,
    full_name                   VARCHAR(160) NOT NULL,
    relationship                VARCHAR(20)  NOT NULL,
    contact_number              VARCHAR(40)  NOT NULL,
    alternate_contact_number    VARCHAR(40),
    email_address               VARCHAR(120),
    address                     VARCHAR(255),
    created_at                  TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    updated_at                  TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    created_by                  VARCHAR(255),
    last_modified_by            VARCHAR(255),
    CONSTRAINT fk_next_of_kin_learner FOREIGN KEY (learner_id) REFERENCES learner (id)
);

CREATE INDEX idx_next_of_kin_learner ON next_of_kin (learner_id);
