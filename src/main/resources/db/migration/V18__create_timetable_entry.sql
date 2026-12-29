-- A lesson is scheduled with a group and subject; the teacher is optional and assigned independently.
-- Entries are scoped to a calendar year.
CREATE TABLE timetable_entry (
    id          BIGSERIAL PRIMARY KEY,
    group_id    BIGINT NOT NULL REFERENCES "group" (id) ON DELETE CASCADE,
    subject_id  BIGINT NOT NULL REFERENCES subject (id) ON DELETE CASCADE,
    teacher_id  BIGINT REFERENCES teacher (id) ON DELETE SET NULL,
    period_id   BIGINT NOT NULL REFERENCES period (id) ON DELETE CASCADE,
    day_of_week VARCHAR(16) NOT NULL,
    room        VARCHAR(60),
    year        INTEGER NOT NULL,
    CONSTRAINT uk_timetable_entry_slot UNIQUE (group_id, year, period_id, day_of_week)
);
