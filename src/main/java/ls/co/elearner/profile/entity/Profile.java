package ls.co.elearner.profile.entity;

import jakarta.persistence.*;
import ls.co.elearner.account.entity.Account;
import ls.co.elearner.account.enums.AccountStatus;
import ls.co.elearner.profile.enums.Role;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/** A person who signs in. The email address is the login, stored in lower case. */
@Getter
@Setter
@Entity
@Table(name = "profile", indexes = {
        @Index(name = "idx_profile_account_role", columnList = "account_id, role"),
        @Index(name = "idx_profile_account_status", columnList = "account_id, status")
})
public class Profile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false)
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
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AccountStatus status;

    @Column(nullable = false)
    private Instant createdAt;

    @Column
    private Instant lastLogin;
}
