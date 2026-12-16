-- Multi-grouped grades must not keep the default group (named after the grade) while classes exist.
DELETE FROM "group" gr
USING grade g
WHERE gr.grade_id = g.id
  AND g.multi_grouped = TRUE
  AND gr.name = g.name
  AND EXISTS (SELECT 1 FROM "group" other WHERE other.grade_id = g.id AND other.name <> g.name)
  AND NOT EXISTS (SELECT 1 FROM learner l WHERE l.group_id = gr.id);

-- Grades that are not multi-grouped and have no groups get the default group named after the grade.
INSERT INTO "group" (grade_id, name, created_at, updated_at)
SELECT g.id, g.name, NOW(), NOW()
FROM grade g
WHERE g.multi_grouped = FALSE
  AND NOT EXISTS (SELECT 1 FROM "group" gr WHERE gr.grade_id = g.id);
