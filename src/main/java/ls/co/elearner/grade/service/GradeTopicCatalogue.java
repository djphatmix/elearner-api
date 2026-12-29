package ls.co.elearner.grade.service;

import ls.co.elearner.grade.entity.Grade;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;

@Component
public class GradeTopicCatalogue {

    private final JdbcTemplate jdbcTemplate;

    public GradeTopicCatalogue(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // Creates missing subjects for the level, marks them eligible for the grade, and copies the level's topics.
    public void apply(Grade grade) {
        Integer level = grade.getGradeLevel();
        if (level == null) {
            return;
        }
        Long accountId = grade.getAccount().getId();
        Long gradeId = grade.getId();
        OffsetDateTime now = OffsetDateTime.now();

        jdbcTemplate.update("""
                INSERT INTO subject (account_id, code, name, created_at, updated_at)
                SELECT DISTINCT ON (t.subject_code) ?, t.subject_code, t.subject_name, ?, ?
                FROM subject_topic_template t
                WHERE t.grade_level = ?
                ORDER BY t.subject_code, t.subject_name
                ON CONFLICT (account_id, code) DO NOTHING
                """, accountId, now, now, level);

        jdbcTemplate.update("""
                INSERT INTO subject_eligible_grade (subject_id, grade_id)
                SELECT s.id, ?
                FROM subject s
                WHERE s.account_id = ?
                  AND s.code IN (SELECT DISTINCT t.subject_code FROM subject_topic_template t WHERE t.grade_level = ?)
                ON CONFLICT (subject_id, grade_id) DO NOTHING
                """, gradeId, accountId, level);

        jdbcTemplate.update("""
                INSERT INTO subject_topic (subject_id, grade_id, name, created_at, updated_at)
                SELECT s.id, ?, t.name, ?, ?
                FROM subject_topic_template t
                JOIN subject s ON s.account_id = ? AND s.code = t.subject_code
                WHERE t.grade_level = ?
                ON CONFLICT DO NOTHING
                """, gradeId, now, now, accountId, level);
    }
}
