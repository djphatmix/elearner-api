package ls.co.elearner.quiz.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import ls.co.elearner.common.entity.AuditableEntity;
import ls.co.elearner.grade.entity.Grade;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.quiz.dto.QuizQuestionData;
import ls.co.elearner.subject.entity.Subject;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.ArrayList;
import java.util.List;

/**
 * A quiz a teacher saved for a grade (every class of it) and subject, on one topic. Any teacher who teaches
 * that subject in that grade can see it, edit its questions and publish it; only the teacher who saved it
 * (`author`) can delete it.
 */
@Getter
@Setter
@Entity
@Table(name = "quiz", indexes = {
        @Index(name = "idx_quiz_grade_subject", columnList = "grade_id, subject_id"),
        @Index(name = "idx_quiz_author", columnList = "author_profile_id")
})
public class Quiz extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "grade_id", nullable = false)
    private Grade grade;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @Column(nullable = false, length = 80)
    private String topic;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private List<QuizQuestionData> questions = new ArrayList<>();

    /** Goes up by one every time the questions are replaced, so attempts can tell which version they saw. */
    @Column(nullable = false)
    private int revision;

    /** When false, a learner gets one completed attempt. */
    @Column(name = "allow_multiple_attempts", nullable = false)
    private boolean allowMultipleAttempts;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_profile_id", nullable = false)
    private Profile author;
}
