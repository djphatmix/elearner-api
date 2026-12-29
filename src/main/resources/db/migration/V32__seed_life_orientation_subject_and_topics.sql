INSERT INTO subject_topic_template (subject_code, subject_name, grade_level, name)
SELECT 'LO', 'Life Orientation', CAST(substring(t.grade_name FROM 7) AS SMALLINT), t.topic_name
FROM (VALUES
    ('Grade 2', 'External body parts and hygiene'),
    ('Grade 2', 'Infectious diseases and HIV prevention'),
    ('Grade 2', 'Home and water safety'),
    ('Grade 2', 'Human rights and relating to others'),
    ('Grade 2', 'Indigenous games'),
    ('Grade 3', 'Road safety'),
    ('Grade 3', 'Care of the external body'),
    ('Grade 3', 'Diarrhoea and typhoid prevention'),
    ('Grade 3', 'Human rights and relating to others'),
    ('Grade 3', 'Indigenous games'),
    ('Grade 4', 'Puberty and sexual health'),
    ('Grade 4', 'Sexual abuse and personal safety'),
    ('Grade 4', 'Immune system and HIV/AIDS'),
    ('Grade 4', 'Infectious diseases'),
    ('Grade 4', 'Health, safety and warning signs of injury'),
    ('Grade 5', 'Non-infectious and infectious diseases'),
    ('Grade 5', 'Deficiency diseases'),
    ('Grade 5', 'Puberty and sexual health'),
    ('Grade 5', 'Personal hygiene and self-esteem'),
    ('Grade 5', 'Emergencies, fainting and accident prevention'),
    ('Grade 5', 'Substance abuse and risky behaviour'),
    ('Grade 5', 'Human rights, abuse and trafficking'),
    ('Grade 5', 'Culture, religion and national identity'),
    ('Grade 5', 'Local and national governance'),
    ('Grade 5', 'Careers and migration')
) AS t (grade_name, topic_name)
ON CONFLICT (subject_code, grade_level, name) DO NOTHING;
