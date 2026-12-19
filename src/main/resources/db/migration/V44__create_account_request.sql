CREATE TABLE account_request (
    id                      BIGSERIAL PRIMARY KEY,
    account_id              BIGINT        NOT NULL REFERENCES account (id) ON DELETE CASCADE,
    kind                    VARCHAR(20)   NOT NULL,
    status                  VARCHAR(20)   NOT NULL,
    requester_name          VARCHAR(160)  NOT NULL,
    requester_login         VARCHAR(255)  NOT NULL,
    role                    VARCHAR(20),
    target_profile_id       BIGINT        REFERENCES profile (id) ON DELETE CASCADE,
    learner_id              BIGINT        REFERENCES learner (id) ON DELETE CASCADE,
    requested_at            TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    resolved_at             TIMESTAMP(6) WITH TIME ZONE,
    rejection_reason        VARCHAR(500)
);

CREATE INDEX idx_account_request_account_status ON account_request (account_id, status, requested_at);
