package ls.co.elearner.profile.entity;

import ls.co.elearner.common.entity.AuditableEntity;

import jakarta.persistence.*;
import ls.co.elearner.account.entity.Account;
import ls.co.elearner.account.enums.AccountStatus;
import ls.co.elearner.profile.enums.IdentificationType;
import ls.co.elearner.profile.enums.Role;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;

@Getter
@Setter
@Entity
@Table(name = "profile", indexes = {
        @Index(name = "idx_profile_account_role", columnList = "account_id, role"),
        @Index(name = "idx_profile_account_status", columnList = "account_id, status")
})
public class Profile extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "account_id")
    private Account account;

    @Column(nullable = false, length = 80)
    private String firstName;

    @Column(nullable = false, length = 80)
    private String lastName;

    @Column(length = 40)
    private String contactNumber;

    @Column(nullable = false, unique = true, length = 120)
    private String emailAddress;

    @Column(length = 100)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AccountStatus status;

    @Column
    private Instant lastLogin;

    @Column
    private Instant passwordExpiresAt;

    @Column(nullable = false)
    private boolean mustChangePassword;

    @Column
    private LocalDate dateOfBirth;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private IdentificationType identificationType;

    @Column(length = 40)
    private String identificationNumber;
}
