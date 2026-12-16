package ls.co.elearner.activity.entity;

import jakarta.persistence.*;
import ls.co.elearner.account.entity.Account;
import ls.co.elearner.common.entity.AuditableEntity;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@Entity
@Table(name = "activity")
public class Activity extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false)
    private Account account;

    @Column(name = "user_name", nullable = false, length = 120)
    private String userName;

    @Column(nullable = false)
    private String action;

    private String subject;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;
}
