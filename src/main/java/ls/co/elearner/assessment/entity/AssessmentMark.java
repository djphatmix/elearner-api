package ls.co.elearner.assessment.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import ls.co.elearner.common.entity.AuditableEntity;
import ls.co.elearner.learner.entity.Learner;

import java.math.BigDecimal;

@Getter
@Setter
@Entity
@Table(name = "assessment_mark",
        uniqueConstraints = @UniqueConstraint(name = "uq_assessment_mark_assessment_learner",
                columnNames = {"assessment_id", "learner_id"}))
public class AssessmentMark extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assessment_id", nullable = false)
    private Assessment assessment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "learner_id", nullable = false)
    private Learner learner;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal score;
}
