ALTER TABLE subject_topic
    ADD COLUMN grade_id BIGINT REFERENCES grade (id) ON DELETE CASCADE;

ALTER TABLE subject_topic
    DROP CONSTRAINT uk_subject_topic_subject_name;

CREATE UNIQUE INDEX uk_subject_topic_subject_grade_name
    ON subject_topic (subject_id, COALESCE(grade_id, 0), name);

CREATE INDEX idx_subject_topic_grade_id ON subject_topic (grade_id);

INSERT INTO subject (account_id, code, name, created_at, updated_at)
SELECT a.id, 'MATH', 'Mathematics', NOW(), NOW()
FROM account a
WHERE NOT EXISTS (
    SELECT 1 FROM subject s
    WHERE s.account_id = a.id AND s.name = 'Mathematics'
);

INSERT INTO subject_eligible_grade (subject_id, grade_id)
SELECT s.id, g.id
FROM subject s
JOIN grade g ON g.account_id = s.account_id
WHERE s.name = 'Mathematics'
  AND g.name IN ('Grade 1', 'Grade 2', 'Grade 3', 'Grade 4', 'Grade 5', 'Grade 6', 'Grade 7')
ON CONFLICT (subject_id, grade_id) DO NOTHING;

INSERT INTO subject_topic (subject_id, grade_id, name, created_at, updated_at)
SELECT s.id, g.id, t.topic_name, NOW(), NOW()
FROM subject s
JOIN grade g ON g.account_id = s.account_id
JOIN (VALUES
    ('Grade 1', 'Counting and number recognition up to 100'),
    ('Grade 1', 'Addition and subtraction within 20'),
    ('Grade 1', 'Place value (tens and units)'),
    ('Grade 1', 'Measurement (length, mass, capacity, time)'),
    ('Grade 1', 'Money (coins and notes)'),
    ('Grade 1', 'Geometry: 2D shapes and 3D objects'),
    ('Grade 1', 'Patterns and sequences'),
    ('Grade 1', 'Data handling'),
    ('Grade 2', 'Whole numbers up to 1000'),
    ('Grade 2', 'Addition and subtraction'),
    ('Grade 2', 'Multiplication and division (equal groups)'),
    ('Grade 2', 'Common fractions (halves, quarters)'),
    ('Grade 2', 'Money'),
    ('Grade 2', 'Measurement (length, mass, capacity, time)'),
    ('Grade 2', 'Geometry: 2D shapes and 3D objects'),
    ('Grade 2', 'Patterns, functions and algebra'),
    ('Grade 2', 'Data handling'),
    ('Grade 3', 'Whole numbers up to 10 000'),
    ('Grade 3', 'Addition and subtraction'),
    ('Grade 3', 'Multiplication and division'),
    ('Grade 3', 'Common fractions'),
    ('Grade 3', 'Decimal fractions (tenths)'),
    ('Grade 3', 'Money'),
    ('Grade 3', 'Measurement (length, mass, capacity, time)'),
    ('Grade 3', 'Geometry: 2D shapes and 3D objects'),
    ('Grade 3', 'Patterns, functions and algebra'),
    ('Grade 3', 'Data handling'),
    ('Grade 4', 'Whole numbers and place value'),
    ('Grade 4', 'Addition and subtraction'),
    ('Grade 4', 'Multiplication and division'),
    ('Grade 4', 'Common fractions'),
    ('Grade 4', 'Decimal fractions (tenths and hundredths)'),
    ('Grade 4', 'Money'),
    ('Grade 4', 'Measurement (length, mass, capacity, time)'),
    ('Grade 4', 'Geometry: 2D shapes and 3D objects'),
    ('Grade 4', 'Patterns, functions and algebra'),
    ('Grade 4', 'Data handling'),
    ('Grade 5', 'Whole numbers up to 1 000 000'),
    ('Grade 5', 'Addition and subtraction'),
    ('Grade 5', 'Multiplication and division'),
    ('Grade 5', 'Common fractions'),
    ('Grade 5', 'Decimal fractions'),
    ('Grade 5', 'Money'),
    ('Grade 5', 'Measurement (length, mass, capacity, time)'),
    ('Grade 5', 'Geometry: 2D shapes and 3D objects'),
    ('Grade 5', 'Patterns, functions and algebra'),
    ('Grade 5', 'Data handling'),
    ('Grade 6', 'Whole numbers and place value'),
    ('Grade 6', 'Addition, subtraction, multiplication and division'),
    ('Grade 6', 'Common fractions'),
    ('Grade 6', 'Decimal fractions'),
    ('Grade 6', 'Percentages'),
    ('Grade 6', 'Measurement (area, perimeter, volume, time)'),
    ('Grade 6', 'Geometry: 2D shapes and 3D objects'),
    ('Grade 6', 'Patterns, functions and algebra'),
    ('Grade 6', 'Data handling'),
    ('Grade 6', 'Probability'),
    ('Grade 7', 'Integers'),
    ('Grade 7', 'Common fractions and decimal fractions'),
    ('Grade 7', 'Percentages, ratio and rate'),
    ('Grade 7', 'Algebraic expressions and equations'),
    ('Grade 7', 'Number patterns and functions'),
    ('Grade 7', 'Geometry of 2D shapes and 3D objects'),
    ('Grade 7', 'Transformations and symmetry'),
    ('Grade 7', 'Measurement (area, perimeter, volume, time)'),
    ('Grade 7', 'Data handling'),
    ('Grade 7', 'Probability')
) AS t (grade_name, topic_name) ON t.grade_name = g.name
WHERE s.name = 'Mathematics';
