ALTER TABLE assessment
    ADD COLUMN description TEXT,
    ADD COLUMN assigned_date DATE,
    ADD COLUMN category VARCHAR(20);

UPDATE assessment SET assigned_date = due_date WHERE assigned_date IS NULL;

ALTER TABLE assessment
    ALTER COLUMN assigned_date SET NOT NULL;
