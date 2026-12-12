-- Baseline schema for the account/profile domain, matching the schema that Hibernate's
-- `ddl-auto: update` had previously generated from the JPA entities. From this point on,
-- schema changes must be made via new versioned migrations instead of ddl-auto.

CREATE TABLE account (
    id                   BIGSERIAL PRIMARY KEY,
    name                 VARCHAR(120) NOT NULL,
    registration_number  VARCHAR(50),
    account_type         VARCHAR(20)  NOT NULL CHECK (account_type IN ('PRIMARY', 'SECONDARY', 'COMBINED', 'OTHER')),
    email_address        VARCHAR(120),
    contact_number       VARCHAR(40),
    website              VARCHAR(255),
    address              VARCHAR(255),
    city                 VARCHAR(80),
    province             VARCHAR(80),
    postal_code          VARCHAR(20),
    principal            VARCHAR(120),
    account_status       VARCHAR(20)  NOT NULL CHECK (account_status IN ('ACTIVE', 'SUSPENDED')),
    created_at           TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    last_login           TIMESTAMP(6) WITH TIME ZONE
);

CREATE TABLE profile (
    id             BIGSERIAL PRIMARY KEY,
    account_id     BIGINT,
    first_name     VARCHAR(80)  NOT NULL,
    last_name      VARCHAR(80)  NOT NULL,
    contact_number VARCHAR(40),
    email_address  VARCHAR(120) NOT NULL,
    password_hash  VARCHAR(100),
    role           VARCHAR(20)  NOT NULL CHECK (role IN ('SUPER_ADMIN', 'ADMIN', 'TEACHER', 'PARENT', 'LEARNER')),
    status         VARCHAR(20)  NOT NULL CHECK (status IN ('ACTIVE', 'SUSPENDED')),
    created_at     TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    last_login     TIMESTAMP(6) WITH TIME ZONE,
    CONSTRAINT uk_profile_email_address UNIQUE (email_address),
    -- SUPER_ADMIN belongs to no account; every other role must belong to exactly one account.
    CONSTRAINT ck_profile_account_for_role CHECK ((role = 'SUPER_ADMIN') = (account_id IS NULL)),
    CONSTRAINT fk_profile_account FOREIGN KEY (account_id) REFERENCES account (id)
);

-- Supports paginated/filtered lookups of an account's profiles (300+ rows/account) without full scans.
CREATE INDEX idx_profile_account_role ON profile (account_id, role);
CREATE INDEX idx_profile_account_status ON profile (account_id, status);
