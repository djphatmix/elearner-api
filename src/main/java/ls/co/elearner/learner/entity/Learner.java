package ls.co.elearner.learner.entity;

import ls.co.elearner.common.entity.AuditableEntity;

import jakarta.persistence.*;
import ls.co.elearner.grade.entity.Group;
import ls.co.elearner.learner.enums.Gender;
import ls.co.elearner.profile.entity.Profile;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@Entity
@Table(name = "learner", uniqueConstraints = {
        @UniqueConstraint(name = "uk_learner_profile", columnNames = "profile_id")
})
public class Learner extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false,
            cascade = {CascadeType.PERSIST, CascadeType.MERGE, CascadeType.REMOVE})
    @JoinColumn(name = "profile_id", nullable = false, unique = true)
    private Profile profile;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private Gender gender;

    @Column
    private LocalDate dateOfBirth;

    @Column(name = "student_number", length = 13)
    private String studentNumber;

    @Column(columnDefinition = "TEXT")
    private String photo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "group_id")
    private Group group;

}
