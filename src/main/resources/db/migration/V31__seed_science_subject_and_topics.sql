INSERT INTO subject_topic_template (subject_code, subject_name, grade_level, name)
SELECT 'SCI', 'Science', CAST(substring(t.grade_name FROM 7) AS SMALLINT), t.topic_name
FROM (VALUES
    ('Grade 2', 'Soil types and water pollution'),
    ('Grade 2', 'Weather conditions'),
    ('Grade 2', 'Living and non-living things'),
    ('Grade 2', 'Protecting living and non-living things'),
    ('Grade 2', 'Animals and their care'),
    ('Grade 3', 'Living and non-living things'),
    ('Grade 3', 'Parts of a plant'),
    ('Grade 3', 'Air pollution and soil erosion'),
    ('Grade 3', 'Recycling and sustainable use of resources'),
    ('Grade 3', 'Crop and livestock diseases'),
    ('Grade 4', 'Sense organs'),
    ('Grade 4', 'Physical features and soil erosion'),
    ('Grade 4', 'Noise pollution and natural hazards'),
    ('Grade 4', 'Plants, animals, seeds and flowers'),
    ('Grade 4', 'Solids, liquids and gases'),
    ('Grade 4', 'Properties of water and air'),
    ('Grade 4', 'Food groups and food hygiene'),
    ('Grade 4', 'Measuring instruments and environmental mini-project'),
    ('Grade 5', 'Measurement of temperature, mass and rainfall'),
    ('Grade 5', 'Sources and effects of heat'),
    ('Grade 5', 'Oxygen and burning'),
    ('Grade 5', 'Food nutrients and their sources'),
    ('Grade 5', 'Properties of water'),
    ('Grade 5', 'Parts of a leaf, flower and stem'),
    ('Grade 5', 'The skeletal system and the tooth, eye and ear'),
    ('Grade 5', 'Insects and segmented animals'),
    ('Grade 5', 'Endangered species and their conservation'),
    ('Grade 5', 'Climate and animal protection'),
    ('Grade 5', 'Preserving animals and plants')
) AS t (grade_name, topic_name)
ON CONFLICT (subject_code, grade_level, name) DO NOTHING;
