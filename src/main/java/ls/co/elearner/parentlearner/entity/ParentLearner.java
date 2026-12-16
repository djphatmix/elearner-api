package ls.co.elearner.parentlearner.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import ls.co.elearner.common.entity.AuditableEntity;
import ls.co.elearner.learner.entity.Learner;
import ls.co.elearner.profile.entity.Profile;

@Getter
@Setter
@Entity
@Table(name = "parent_learner", indexes = {
        @Index(name = "idx_parent_learner_profile", columnList = "profile_id")
})
public class ParentLearner extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "profile_id", nullable = false)
    private Profile profile;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "learner_id", nullable = false)
    private Learner learner;
}
