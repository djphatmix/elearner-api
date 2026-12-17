CREATE TABLE announcement (
    id                  BIGSERIAL PRIMARY KEY,
    group_id            BIGINT        NOT NULL REFERENCES "group" (id) ON DELETE CASCADE,
    author_profile_id   BIGINT        NOT NULL REFERENCES profile (id) ON DELETE CASCADE,
    title               VARCHAR(120)  NOT NULL,
    body                TEXT          NOT NULL,
    created_at          TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    updated_at          TIMESTAMP(6) WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_announcement_group ON announcement (group_id, created_at);
