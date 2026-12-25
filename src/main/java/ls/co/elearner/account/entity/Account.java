package ls.co.elearner.account.entity;

import ls.co.elearner.common.entity.AuditableEntity;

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
public class Account extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(length = 50)
    private String registrationNumber;

    @Column(name = "school_code", length = 10)
    private String schoolCode;

    @Column(name = "student_number_counter", nullable = false)
    private int studentNumberCounter;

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

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AccountStatus accountStatus;

    @Column
    private Instant lastLogin;

    // Intentionally no @OneToMany collection of profiles here: with 300+ profiles per account, a mapped
    // collection is an easy source of accidental full-table lazy loads (e.g. via getProfiles(), equals/toString,
    // or serialization). Always query ProfileRepository directly with pagination/role/status filters instead.
}
