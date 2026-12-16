UPDATE grade g
SET multi_grouped = TRUE
WHERE EXISTS (
    SELECT 1
    FROM "group" gr
    WHERE gr.grade_id = g.id
      AND gr.name <> g.name
);
