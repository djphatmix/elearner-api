package ls.co.elearner.teacher.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import ls.co.elearner.common.entity.AuditableEntity;
import ls.co.elearner.learner.enums.Gender;
import ls.co.elearner.profile.entity.Profile;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Entity
@Table(name = "teacher", uniqueConstraints = {
        @UniqueConstraint(name = "uk_teacher_profile", columnNames = "profile_id")
})
public class Teacher extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false,
            cascade = {CascadeType.PERSIST, CascadeType.MERGE, CascadeType.REMOVE})
    @JoinColumn(name = "profile_id", nullable = false, unique = true)
    private Profile profile;

    @Column(length = 20)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private Gender gender;

    @Column
    private LocalDate dateOfBirth;

    @Column(length = 40)
    private String employeeNumber;

    @Column
    private LocalDate employmentDate;

    @Column(columnDefinition = "TEXT")
    private String address;

    @Column(columnDefinition = "TEXT")
    private String photo;

    @OneToMany(mappedBy = "teacher", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<TeacherQualification> qualifications = new ArrayList<>();

    @OneToMany(mappedBy = "teacher", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<TeacherSpeciality> specialities = new ArrayList<>();

    @OneToMany(mappedBy = "teacher", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<TeacherClassAssignment> classAssignments = new ArrayList<>();

}
