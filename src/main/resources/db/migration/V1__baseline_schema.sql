-- Baseline schema for the account/profile domain, matching the schema that Hibernate's
-- `ddl-auto: update` had previously generated from the JPA entities. From this point on,
-- schema changes must be made via new versioned migrations instead of ddl-auto.

CREATE TABLE account (
    id                   BIGSERIAL PRIMARY KEY,
    name                 VARCHAR(120) NOT NULL,
    registration_number  VARCHAR(50),
    account_type         VARCHAR(20)  NOT NULL CHECK (account_type IN ('PRE_SCHOOL', 'PRIMARY', 'SECONDARY', 'HIGH_SCHOOL', 'COMBINED', 'OTHER')),
    email_address        VARCHAR(120),
    contact_number       VARCHAR(40),
    website              VARCHAR(255),
    address              VARCHAR(255),
    city                 VARCHAR(80),
    province             VARCHAR(80),
    postal_code          VARCHAR(20),
    account_status       VARCHAR(20)  NOT NULL CHECK (account_status IN ('ACTIVE', 'SUSPENDED', 'PENDING', 'INACTIVE')),
    created_at           TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    updated_at           TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    created_by           VARCHAR(255),
    last_modified_by     VARCHAR(255),
    last_login           TIMESTAMP(6) WITH TIME ZONE,
    school_code          VARCHAR(10),
    student_number_counter INTEGER NOT NULL DEFAULT 0,
    CONSTRAINT uk_account_school_code UNIQUE (school_code),
    CONSTRAINT ck_account_school_code_format CHECK (school_code IS NULL OR school_code ~ '^[A-Z]{1,3}[0-9]*$'),
    CONSTRAINT ck_account_student_number_counter CHECK (student_number_counter BETWEEN 0 AND 99)
);

CREATE TABLE profile (
    id             BIGSERIAL PRIMARY KEY,
    account_id     BIGINT,
    first_name     VARCHAR(80)  NOT NULL,
    last_name      VARCHAR(80)  NOT NULL,
    contact_number VARCHAR(40),
    email_address  VARCHAR(120) NOT NULL,
    password       VARCHAR(100),
    role           VARCHAR(20)  NOT NULL CHECK (role IN ('SUPER_ADMIN', 'ADMIN', 'TEACHER', 'PARENT', 'LEARNER')),
    status         VARCHAR(20)  NOT NULL CHECK (status IN ('ACTIVE', 'SUSPENDED', 'PENDING', 'INACTIVE')),
    created_at     TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    last_login     TIMESTAMP(6) WITH TIME ZONE,
    date_of_birth  DATE,
    password_expires_at TIMESTAMP(6) WITH TIME ZONE,
    must_change_password BOOLEAN NOT NULL DEFAULT FALSE,
    identification_type VARCHAR(20),
    identification_number VARCHAR(40),
    updated_at     TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    created_by     VARCHAR(255),
    last_modified_by VARCHAR(255),
    CONSTRAINT uk_profile_email_address UNIQUE (email_address),
    -- SUPER_ADMIN belongs to no account; every other role must belong to exactly one account.
    CONSTRAINT ck_profile_account_for_role CHECK ((role = 'SUPER_ADMIN') = (account_id IS NULL)),
    CONSTRAINT fk_profile_account FOREIGN KEY (account_id) REFERENCES account (id)
);

-- Supports paginated/filtered lookups of an account's profiles (300+ rows/account) without full scans.
CREATE INDEX idx_profile_account_role ON profile (account_id, role);
CREATE INDEX idx_profile_account_status ON profile (account_id, status);

-- Identification numbers are unique per school, not globally.
CREATE UNIQUE INDEX uq_profile_account_identification_number
    ON profile (account_id, identification_number)
    WHERE identification_number IS NOT NULL;
