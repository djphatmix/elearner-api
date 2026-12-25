package ls.co.elearner.learner.entity;

import jakarta.persistence.*;
import ls.co.elearner.subject.entity.Subject;
import ls.co.elearner.teacher.entity.Teacher;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "learner_slow_flag", uniqueConstraints = {
        @UniqueConstraint(name = "uk_learner_slow_flag", columnNames = {"learner_id", "teacher_id", "subject_id"})
})
public class LearnerSlowFlag {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "learner_id", nullable = false)
    private Learner learner;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "teacher_id", nullable = false)
    private Teacher teacher;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public LearnerSlowFlag(Learner learner, Teacher teacher, Subject subject) {
        this.learner = learner;
        this.teacher = teacher;
        this.subject = subject;
        this.createdAt = Instant.now();
    }
}
