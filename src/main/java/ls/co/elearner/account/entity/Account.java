package ls.co.elearner.account.entity;

import jakarta.persistence.*;
import ls.co.elearner.account.enums.AccountStatus;
import ls.co.elearner.account.enums.AccountType;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@Entity
@Table(name = "account")
public class Account {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(length = 50)
    private String registrationNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AccountType accountType;

    @Column(length = 120)
    private String emailAddress;

    @Column(length = 40)
    private String contactNumber;

    @Column(length = 255)
    private String website;

    @Column(length = 255)
    private String address;

    @Column(length = 80)
    private String city;

    @Column(length = 80)
    private String province;

    @Column(length = 20)
    private String postalCode;

    @Column(length = 120)
    private String principal;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AccountStatus accountStatus;

    @Column(nullable = false)
    private Instant createdAt;

    @Column
    private Instant lastLogin;

    // Intentionally no @OneToMany collection of profiles here: with 300+ profiles per account, a mapped
    // collection is an easy source of accidental full-table lazy loads (e.g. via getProfiles(), equals/toString,
    // or serialization). Always query ProfileRepository directly with pagination/role/status filters instead.
}
