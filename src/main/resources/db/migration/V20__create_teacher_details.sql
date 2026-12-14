-- Personal details shown on the teacher Personal tab. Names stay on the profile table.
ALTER TABLE teacher
    ADD COLUMN title            VARCHAR(20),
    ADD COLUMN gender           VARCHAR(10),
    ADD COLUMN date_of_birth    DATE,
    ADD COLUMN employment_date  DATE,
    ADD COLUMN address          TEXT,
    ADD COLUMN photo            TEXT,
    ADD CONSTRAINT ck_teacher_gender CHECK (gender IN ('FEMALE', 'MALE', 'OTHER'));

CREATE TABLE teacher_qualification (
    id              BIGSERIAL PRIMARY KEY,
    teacher_id      BIGINT       NOT NULL REFERENCES teacher (id) ON DELETE CASCADE,
    qualification   VARCHAR(150) NOT NULL,
    institution     VARCHAR(150),
    field_of_study  VARCHAR(150),
    year_completed  VARCHAR(4)
);

CREATE INDEX ix_teacher_qualification_teacher ON teacher_qualification (teacher_id);

CREATE TABLE teacher_speciality (
    id          BIGSERIAL PRIMARY KEY,
    teacher_id  BIGINT NOT NULL REFERENCES teacher (id) ON DELETE CASCADE,
    subject_id  BIGINT NOT NULL REFERENCES subject (id) ON DELETE CASCADE,
    CONSTRAINT uk_teacher_speciality UNIQUE (teacher_id, subject_id)
);

CREATE TABLE teacher_speciality_grade (
    speciality_id  BIGINT NOT NULL REFERENCES teacher_speciality (id) ON DELETE CASCADE,
    grade_id       BIGINT NOT NULL REFERENCES grade (id) ON DELETE CASCADE,
    PRIMARY KEY (speciality_id, grade_id)
);

CREATE TABLE teacher_class_assignment (
    id          BIGSERIAL PRIMARY KEY,
    teacher_id  BIGINT NOT NULL REFERENCES teacher (id) ON DELETE CASCADE,
    class_id    BIGINT NOT NULL REFERENCES "group" (id) ON DELETE CASCADE,
    subject_id  BIGINT NOT NULL REFERENCES subject (id) ON DELETE CASCADE,
    CONSTRAINT uk_teacher_class_assignment UNIQUE (class_id, subject_id)
);

CREATE INDEX ix_teacher_class_assignment_teacher ON teacher_class_assignment (teacher_id);
