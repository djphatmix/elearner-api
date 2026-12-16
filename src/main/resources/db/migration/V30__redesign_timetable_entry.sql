-- Decouples timetable_entry from teacher_class_assignment so a lesson can be scheduled with just a subject,
-- before a teacher is allocated to it. The teacher is now optional and set independently of the lesson.
ALTER TABLE timetable_entry
    ADD COLUMN group_id BIGINT,
    ADD COLUMN subject_id BIGINT,
    ADD COLUMN teacher_id BIGINT;

UPDATE timetable_entry te
SET group_id = tca.class_id,
    subject_id = tca.subject_id,
    teacher_id = tca.teacher_id
FROM teacher_class_assignment tca
WHERE tca.id = te.teacher_class_assignment_id;

ALTER TABLE timetable_entry
    ALTER COLUMN group_id SET NOT NULL,
    ALTER COLUMN subject_id SET NOT NULL,
    ADD CONSTRAINT fk_timetable_entry_group FOREIGN KEY (group_id) REFERENCES "group" (id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_timetable_entry_subject FOREIGN KEY (subject_id) REFERENCES subject (id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_timetable_entry_teacher FOREIGN KEY (teacher_id) REFERENCES teacher (id) ON DELETE SET NULL;

ALTER TABLE timetable_entry
    DROP CONSTRAINT uk_timetable_entry_slot,
    DROP COLUMN teacher_class_assignment_id,
    ADD CONSTRAINT uk_timetable_entry_slot UNIQUE (group_id, period_id, day_of_week);
