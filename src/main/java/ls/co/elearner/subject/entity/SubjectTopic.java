package ls.co.elearner.subject.entity;

import jakarta.persistence.*;
import ls.co.elearner.common.entity.AuditableEntity;
import ls.co.elearner.grade.entity.Grade;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "subject_topic")
public class SubjectTopic extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "grade_id")
    private Grade grade;

    @Column(nullable = false, length = 80)
    private String name;

}
