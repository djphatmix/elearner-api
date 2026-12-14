package ls.co.elearner.subject.entity;

import jakarta.persistence.*;
import ls.co.elearner.common.entity.AuditableEntity;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "subject_topic", uniqueConstraints = @UniqueConstraint(name = "uk_subject_topic_subject_name", columnNames = {"subject_id", "name"}))
public class SubjectTopic extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @Column(nullable = false, length = 80)
    private String name;

}
