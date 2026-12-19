CREATE TABLE notification (
    id                    BIGSERIAL PRIMARY KEY,
    recipient_profile_id  BIGINT        NOT NULL REFERENCES profile (id) ON DELETE CASCADE,
    sender_profile_id     BIGINT        REFERENCES profile (id) ON DELETE SET NULL,
    kind                  VARCHAR(20)   NOT NULL,
    scope                 VARCHAR(20)   NOT NULL,
    title                 VARCHAR(160)  NOT NULL,
    body                  TEXT          NOT NULL,
    reference_id          BIGINT,
    created_at            TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    read_at               TIMESTAMP(6) WITH TIME ZONE
);

CREATE INDEX idx_notification_recipient ON notification (recipient_profile_id, read_at, created_at);
