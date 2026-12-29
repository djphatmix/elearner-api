CREATE TABLE attendance_record (
    id                 BIGSERIAL PRIMARY KEY,
    timetable_entry_id BIGINT NOT NULL REFERENCES timetable_entry (id) ON DELETE CASCADE,
    learner_id         BIGINT NOT NULL REFERENCES learner (id) ON DELETE CASCADE,
    lesson_date        DATE NOT NULL,
    status             VARCHAR(16) NOT NULL,
    recorded_at        TIMESTAMPTZ,
    CONSTRAINT uk_attendance_record_lesson UNIQUE (timetable_entry_id, learner_id, lesson_date)
);
