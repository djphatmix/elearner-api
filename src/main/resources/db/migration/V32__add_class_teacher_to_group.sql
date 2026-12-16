ALTER TABLE "group"
    ADD COLUMN class_teacher_id BIGINT REFERENCES teacher (id) ON DELETE SET NULL;
