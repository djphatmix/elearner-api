-- Timetable entries are scoped to a calendar year. Existing rows are backfilled with the current year.
ALTER TABLE timetable_entry
    ADD COLUMN year INTEGER;

UPDATE timetable_entry
SET year = EXTRACT(YEAR FROM CURRENT_DATE)::INTEGER
WHERE year IS NULL;

ALTER TABLE timetable_entry
    ALTER COLUMN year SET NOT NULL,
    DROP CONSTRAINT uk_timetable_entry_slot,
    ADD CONSTRAINT uk_timetable_entry_slot UNIQUE (group_id, year, period_id, day_of_week);
