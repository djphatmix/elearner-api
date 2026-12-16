CREATE TABLE timetable_entry (
    id                          BIGSERIAL PRIMARY KEY,
    teacher_class_assignment_id BIGINT NOT NULL REFERENCES teacher_class_assignment (id) ON DELETE CASCADE,
    period_id                   BIGINT NOT NULL REFERENCES period (id) ON DELETE CASCADE,
    day_of_week                 VARCHAR(16) NOT NULL,
    room                        VARCHAR(60),
    CONSTRAINT uk_timetable_entry_slot UNIQUE (teacher_class_assignment_id, period_id, day_of_week)
);
