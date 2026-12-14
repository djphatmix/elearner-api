package ls.co.elearner.nextofkin.entity;

import ls.co.elearner.common.entity.AuditableEntity;

import jakarta.persistence.*;
import ls.co.elearner.learner.entity.Learner;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "next_of_kin", indexes = {
        @Index(name = "idx_next_of_kin_learner", columnList = "learner_id")
})
public class NextOfKin extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "learner_id", nullable = false)
    private Learner learner;

    @Column(name = "full_name", nullable = false, length = 160)
    private String fullName;

    @Enumerated(EnumType.STRING)
    @Column(name = "relationship", nullable = false, length = 20)
    private NextOfKinRelationship relationship;

    @Column(name = "contact_number", nullable = false, length = 40)
    private String contactNumber;

    @Column(name = "alternate_contact_number", length = 40)
    private String alternateContactNumber;

    @Column(name = "email_address", length = 120)
    private String emailAddress;

    @Column(name = "address", length = 255)
    private String address;

}
