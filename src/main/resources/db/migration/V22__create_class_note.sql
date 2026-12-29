CREATE TABLE class_note (
    id                  BIGSERIAL PRIMARY KEY,
    group_id            BIGINT        NOT NULL REFERENCES "group" (id) ON DELETE CASCADE,
    subject_id          BIGINT        NOT NULL REFERENCES subject (id) ON DELETE CASCADE,
    author_profile_id   BIGINT        NOT NULL REFERENCES profile (id) ON DELETE CASCADE,
    topic               VARCHAR(80),
    title               VARCHAR(120)  NOT NULL,
    body                TEXT          NOT NULL,
    attachment_kind     VARCHAR(10),
    attachment_url      TEXT,
    attachment_name     VARCHAR(255),
    attachment_type     VARCHAR(100),
    attachment_size     BIGINT,
    attachment_data     TEXT,
    attachment_key      TEXT,
    index_status        VARCHAR(10),
    index_message       VARCHAR(500),
    index_started_at    TIMESTAMP(6) WITH TIME ZONE,
    created_at          TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    updated_at          TIMESTAMP(6) WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_class_note_group_subject ON class_note (group_id, subject_id);
