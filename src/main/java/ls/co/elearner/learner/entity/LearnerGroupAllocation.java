package ls.co.elearner.learner.entity;

import jakarta.persistence.*;
import ls.co.elearner.account.entity.Account;
import ls.co.elearner.grade.entity.Group;
import ls.co.elearner.learner.enums.AllocationMethod;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@Entity
@Table(name = "learner_group_allocation")
public class LearnerGroupAllocation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "learner_id", nullable = false)
    private Learner learner;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false)
    private Account account;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "previous_group_id")
    private Group previousGroup;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "new_group_id")
    private Group newGroup;

    @Enumerated(EnumType.STRING)
    @Column(name = "allocation_method", nullable = false, length = 20)
    private AllocationMethod allocationMethod;

    @Column(name = "performed_by", length = 120)
    private String performedBy;

    @Column(name = "allocated_at", nullable = false)
    private Instant allocatedAt;
}
