ALTER TABLE profile
    ADD COLUMN password_expires_at TIMESTAMP(6) WITH TIME ZONE,
    ADD COLUMN must_change_password BOOLEAN NOT NULL DEFAULT FALSE;
