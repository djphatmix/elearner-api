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
import ls.co.elearner.grade.entity.Group;
import ls.co.elearner.learner.entity.Learner;
import ls.co.elearner.quiz.dto.QuizQuestionData;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * A learner's attempt at a published quiz: their progress or, once submitted, their answers and the
 * questions exactly as they were attempted (a snapshot, so a later edit to the quiz never changes an
 * attempt already made).
 */
@Getter
@Setter
@Entity
@Table(name = "quiz_attempt", indexes = {
        @Index(name = "idx_quiz_attempt_quiz", columnList = "quiz_id"),
        @Index(name = "idx_quiz_attempt_learner_quiz", columnList = "learner_id, quiz_id")
})
public class QuizAttempt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "quiz_id", nullable = false)
    private Quiz quiz;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "learner_id", nullable = false)
    private Learner learner;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "group_id", nullable = false)
    private Group group;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "current_index", nullable = false)
    private int currentIndex;

    /** One entry per question; -1 (or absent) where the learner has not answered yet. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private List<Integer> answers = new ArrayList<>();

    /** Milliseconds spent on each question so far; only ever grows per question, even across resubmits. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "durations_ms", nullable = false, columnDefinition = "jsonb")
    private List<Long> durationsMs = new ArrayList<>();

    /** The quiz's questions as they were when this attempt was submitted; null while still in progress. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private List<QuizQuestionData> questions;

    /** The quiz's `revision` this attempt was made against. */
    @Column(nullable = false)
    private int revision;
}
