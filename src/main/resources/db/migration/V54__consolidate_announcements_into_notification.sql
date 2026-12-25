ALTER TABLE notification
    ADD COLUMN group_id BIGINT,
    ADD COLUMN updated_at TIMESTAMPTZ,
    ADD CONSTRAINT fk_notification_group FOREIGN KEY (group_id) REFERENCES "group" (id) ON DELETE CASCADE;

CREATE INDEX idx_notification_reference ON notification (kind, scope, reference_id);
CREATE INDEX idx_notification_group ON notification (group_id);

CREATE SEQUENCE class_notice_seq START WITH 1 INCREMENT BY 1 MINVALUE 1;

SELECT setval('class_notice_seq', COALESCE((SELECT MAX(id) FROM announcement), 0) + 1, false);

INSERT INTO notification (recipient_profile_id, sender_profile_id, kind, scope, title, body, reference_id, group_id, created_at, updated_at)
SELECT DISTINCT t.profile_id, a.author_profile_id, 'NOTICE', 'CLASS', a.title, a.body, a.id, a.group_id, a.created_at, a.updated_at
FROM announcement a
JOIN timetable_entry te ON te.group_id = a.group_id AND te.teacher_id IS NOT NULL
JOIN teacher t ON t.id = te.teacher_id;

DROP TABLE announcement;
